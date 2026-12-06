package com.hustle.service;

import com.hustle.exception.ApiException;
import com.hustle.model.CopyAccount;
import com.hustle.model.UserAccount;
import com.hustle.repository.CopyAccountRepository;
import com.hustle.repository.UserAccountRepository;
import com.hustle.web.dto.ApiDtos.CopyView;
import com.hustle.web.dto.ApiDtos.CopyWrite;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CopyTradingService {
  private final CopyAccountRepository accounts;
  private final UserAccountRepository users;

  public CopyTradingService(CopyAccountRepository accounts, UserAccountRepository users) {
    this.accounts = accounts;
    this.users = users;
  }

  @Transactional(readOnly = true)
  public List<CopyView> forUser(UserAccount user) {
    return accounts.findByUserOrderByCreatedAtDesc(user).stream().map(this::view).toList();
  }

  @Transactional(readOnly = true)
  public List<CopyView> all() {
    return accounts.findAllByOrderByCreatedAtDesc().stream().map(this::view).toList();
  }

  @Transactional
  public CopyView create(CopyWrite write) {
    UserAccount user = users.findById(write.userId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "That client was not found"));
    CopyAccount row = new CopyAccount();
    row.setUser(user);
    row.setPlatform(write.platform().trim());
    row.setAccountNumber(write.accountNumber().trim());
    row.setLoginPassword(write.loginPassword().trim());
    row.setServer(blank(write.server()));
    row.setNote(blank(write.note()));
    return view(accounts.save(row));
  }

  @Transactional
  public void delete(UUID id) {
    if (!accounts.existsById(id)) {
      throw new ApiException(HttpStatus.NOT_FOUND, "That copy account was not found");
    }
    accounts.deleteById(id);
  }

  private CopyView view(CopyAccount row) {
    UserAccount user = row.getUser();
    return new CopyView(
        row.getId(),
        user.getId(),
        user.getFirstName() + " " + user.getLastName(),
        user.getEmail(),
        row.getPlatform(),
        row.getAccountNumber(),
        row.getLoginPassword(),
        row.getServer(),
        row.getNote(),
        row.getCreatedAt());
  }

  private String blank(String value) {
    if (value == null || value.isBlank()) return null;
    return value.trim();
  }
}
