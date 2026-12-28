package com.foodexpress.user;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/** Comptes de demonstration (mot de passe : "password"), crees seulement si la table est vide et SEED_USERS=true. */
@Component
public class SeedData implements CommandLineRunner {
  private static final Logger log = LoggerFactory.getLogger(SeedData.class);
  private final AccountService accounts;
  private final UserProfileRepository repo;
  @Value("${app.seed-users:false}") boolean enabled;

  public SeedData(AccountService accounts, UserProfileRepository repo) {
    this.accounts = accounts;
    this.repo = repo;
  }

  @Override
  public void run(String... args) {
    if (!enabled || repo.count() > 0) return;
    accounts.create("client1@foodexpress.test", "password", "Clea", "Client", "", Role.CLIENT);
    accounts.create("resto1@foodexpress.test", "password", "Remi", "Resto", "", Role.RESTAURANT);
    accounts.create("livreur1@foodexpress.test", "password", "Leo", "Livreur", "", Role.DELIVERY);
    accounts.create("admin1@foodexpress.test", "password", "Ada", "Admin", "", Role.ADMIN);
    log.warn("Comptes de demonstration crees (SEED_USERS=true) : a desactiver hors developpement");
  }
}
