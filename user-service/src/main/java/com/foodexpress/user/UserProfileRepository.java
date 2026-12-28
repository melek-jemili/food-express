package com.foodexpress.user;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserProfileRepository extends JpaRepository<UserProfile, Long> {
  Optional<UserProfile> findBySubject(String subject);
  Optional<UserProfile> findByEmail(String email);
}
