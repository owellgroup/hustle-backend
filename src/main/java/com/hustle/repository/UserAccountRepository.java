package com.hustle.repository;

import com.hustle.model.Role;
import com.hustle.model.UserAccount;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {
  Optional<UserAccount> findByEmailIgnoreCase(String email);
  Optional<UserAccount> findByVerificationToken(String token);
  boolean existsByEmailIgnoreCase(String email);
  List<UserAccount> findByEmailVerifiedTrueAndRole(Role role);
}
