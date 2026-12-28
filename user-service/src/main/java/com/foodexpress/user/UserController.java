package com.foodexpress.user;

import com.foodexpress.user.config.AuthUtil;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/users")
public class UserController {
  private final UserProfileRepository profiles;
  private final AddressRepository addresses;
  private final AccountService accounts;

  public UserController(UserProfileRepository profiles, AddressRepository addresses, AccountService accounts) {
    this.profiles = profiles;
    this.addresses = addresses;
    this.accounts = accounts;
  }

  public record ProfileRequest(@NotBlank String firstName, @NotBlank String lastName, String phone) {}
  public record AddressRequest(@NotBlank String street, @NotBlank String city, @NotBlank String postalCode, boolean defaultAddress) {}

  private UserProfile mine(JwtAuthenticationToken auth) {
    return profiles.findBySubject(AuthUtil.sub(auth))
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profil introuvable"));
  }

  public record AdminCreateRequest(@NotBlank String email, @NotBlank @Size(min = 8, max = 72) String password,
                                   @NotBlank String firstName, @NotBlank String lastName, String phone, @NotNull Role role) {}

  /** Creation d'un compte avec un role donne (RESTAURANT, DELIVERY, ADMIN...) : reserve a l'administrateur. */
  @PostMapping
  @PreAuthorize("hasRole('ADMIN')")
  @ResponseStatus(HttpStatus.CREATED)
  public UserProfile adminCreate(@Valid @RequestBody AdminCreateRequest r) {
    return accounts.create(r.email(), r.password(), r.firstName(), r.lastName(), r.phone(), r.role());
  }

  @GetMapping("/me")
  public UserProfile me(JwtAuthenticationToken auth) { return mine(auth); }

  @PutMapping("/me")
  public UserProfile update(@Valid @RequestBody ProfileRequest r, JwtAuthenticationToken auth) {
    UserProfile p = mine(auth);
    p.firstName = r.firstName();
    p.lastName = r.lastName();
    p.phone = r.phone();
    return profiles.save(p);
  }

  @GetMapping("/{id}")
  public UserProfile byId(@PathVariable Long id, JwtAuthenticationToken auth) {
    UserProfile p = profiles.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profil introuvable"));
    if (!AuthUtil.isAdmin(auth) && !p.subject.equals(AuthUtil.sub(auth)))
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Acces refuse");
    return p;
  }

  @GetMapping
  @PreAuthorize("hasRole('ADMIN')")
  public List<UserProfile> all() { return profiles.findAll(); }

  @GetMapping("/me/addresses")
  public List<Address> myAddresses(JwtAuthenticationToken auth) { return addresses.findByUserId(mine(auth).id); }

  @PostMapping("/me/addresses")
  @ResponseStatus(HttpStatus.CREATED)
  @Transactional
  public Address addAddress(@Valid @RequestBody AddressRequest r, JwtAuthenticationToken auth) {
    UserProfile p = mine(auth);
    if (r.defaultAddress()) {
      List<Address> existing = addresses.findByUserId(p.id);
      existing.forEach(a -> a.defaultAddress = false);
      addresses.saveAll(existing);
    }
    Address a = new Address();
    a.userId = p.id;
    a.street = r.street();
    a.city = r.city();
    a.postalCode = r.postalCode();
    a.defaultAddress = r.defaultAddress();
    return addresses.save(a);
  }
}
