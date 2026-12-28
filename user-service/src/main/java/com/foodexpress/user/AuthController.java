package com.foodexpress.user;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/** Endpoints publics : inscription (toujours CLIENT) et connexion. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {
  private final AccountService accounts;
  private final JwtService jwt;

  public AuthController(AccountService accounts, JwtService jwt) {
    this.accounts = accounts;
    this.jwt = jwt;
  }

  public record RegisterRequest(@Email @NotBlank String email, @NotBlank @Size(min = 8, max = 72) String password,
                                @NotBlank String firstName, @NotBlank String lastName, String phone) {}
  public record LoginRequest(@NotBlank String email, @NotBlank String password) {}
  public record AuthResponse(String accessToken, String tokenType, long expiresIn, UserProfile user) {}

  private AuthResponse response(UserProfile u) {
    JwtService.Token t = jwt.issue(u);
    return new AuthResponse(t.accessToken(), "Bearer", t.expiresIn(), u);
  }

  @PostMapping("/register")
  @ResponseStatus(HttpStatus.CREATED)
  public AuthResponse register(@Valid @RequestBody RegisterRequest r) {
    return response(accounts.create(r.email(), r.password(), r.firstName(), r.lastName(), r.phone(), Role.CLIENT));
  }

  @PostMapping("/login")
  public AuthResponse login(@Valid @RequestBody LoginRequest r) {
    return response(accounts.authenticate(r.email(), r.password()));
  }
}
