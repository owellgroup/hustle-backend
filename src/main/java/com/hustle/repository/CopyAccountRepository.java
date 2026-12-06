package com.hustle.repository;

import com.hustle.model.CopyAccount;
import com.hustle.model.UserAccount;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CopyAccountRepository extends JpaRepository<CopyAccount, UUID> {
  List<CopyAccount> findByUserOrderByCreatedAtDesc(UserAccount user);
  List<CopyAccount> findAllByOrderByCreatedAtDesc();
}
