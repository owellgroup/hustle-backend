package com.hustle.web;

import com.hustle.security.CurrentUser;
import com.hustle.service.AuthService;
import com.hustle.service.CopyTradingService;
import com.hustle.web.dto.ApiDtos.CopyView;
import com.hustle.web.dto.ApiDtos.CopyWrite;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CopyTradingController {
  private final CopyTradingService copy;
  private final AuthService auth;

  public CopyTradingController(CopyTradingService copy, AuthService auth) {
    this.copy = copy;
    this.auth = auth;
  }

  @GetMapping("/api/me/copy-accounts")
  public List<CopyView> mine() {
    return copy.forUser(auth.requireUser(CurrentUser.require().id()));
  }

  @GetMapping("/api/admin/copy-accounts")
  public List<CopyView> all() {
    return copy.all();
  }

  @PostMapping("/api/admin/copy-accounts")
  public CopyView create(@Valid @RequestBody CopyWrite write) {
    return copy.create(write);
  }

  @DeleteMapping("/api/admin/copy-accounts/{id}")
  public void delete(@PathVariable UUID id) {
    copy.delete(id);
  }
}
