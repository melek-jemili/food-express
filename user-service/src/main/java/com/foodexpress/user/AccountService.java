package com.foodexpress.user;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AccountService {
  private final UserProfileRepository repo;
  private final PasswordEncoder encoder = new BCryptPasswordEncoder();

  public AccountService(UserProfileRepository repo) { this.repo = repo; }

  public UserProfile create(String email, String password, String firstName, String lastName, String phone, Role role) {
    String mail = email.trim().toLowerCase();
    if (repo.findByEmail(mail).isPresent()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Email deja utilise");
    UserProfile u = new UserProfile();
    u.email = mail;
    u.passwordHash = encoder.encode(password);
    u.role = role;
    u.firstName = firstName;
    u.lastName = lastName;
    u.phone = phone;
    return repo.save(u);
  }

  /** Message volontairement identique pour email inconnu et mot de passe errone. */
  public UserProfile authenticate(String email, String password) {
    UserProfile u = repo.findByEmail(email.trim().toLowerCase()).orElse(null);
    if (u == null || !encoder.matches(password, u.passwordHash))
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email ou mot de passe incorrect");
    return u;
  }
}
