package com.foodexpress.user;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** Compte utilisateur : identifiants + profil metier. `subject` est l'identifiant stable porte par le claim `sub` du JWT. */
@Entity
@Table(name = "user_profiles")
public class UserProfile {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY) public Long id;
  @Column(unique = true, nullable = false) public String subject = UUID.randomUUID().toString();
  @Column(unique = true, nullable = false) public String email;
  @JsonIgnore @Column(nullable = false) public String passwordHash;
  @Enumerated(EnumType.STRING) @Column(nullable = false) public Role role;
  public String firstName;
  public String lastName;
  public String phone;
  public Instant createdAt = Instant.now();
}
