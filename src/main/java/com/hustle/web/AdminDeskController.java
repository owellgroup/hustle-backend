package com.hustle.web;

import com.hustle.model.PaymentProof;
import com.hustle.model.ProofStatus;
import com.hustle.model.RequestStatus;
import com.hustle.security.CurrentUser;
import com.hustle.service.AuthService;
import com.hustle.service.CryptoService;
import com.hustle.service.DashboardService;
import com.hustle.service.DeskService;
import com.hustle.service.ProofService;
import com.hustle.service.SignalService;
import com.hustle.service.SmsPortalClient;
import com.hustle.service.StorageService;
import com.hustle.web.dto.ApiDtos.AdminWrite;
import com.hustle.web.dto.ApiDtos.BalanceView;
import com.hustle.web.dto.ApiDtos.CryptoStatusWrite;
import com.hustle.web.dto.ApiDtos.CryptoView;
import com.hustle.web.dto.ApiDtos.DashboardView;
import com.hustle.web.dto.ApiDtos.DecisionWrite;
import com.hustle.web.dto.ApiDtos.DeskView;
import com.hustle.web.dto.ApiDtos.DeskWrite;
import com.hustle.web.dto.ApiDtos.ProofView;
import com.hustle.web.dto.ApiDtos.SignalPostResult;
import com.hustle.web.dto.ApiDtos.SignalView;
import com.hustle.web.dto.ApiDtos.SignalWrite;
import com.hustle.web.dto.ApiDtos.SmsLogView;
import com.hustle.web.dto.ApiDtos.SmsResult;
import com.hustle.web.dto.ApiDtos.SmsWrite;
import com.hustle.web.dto.ApiDtos.UserView;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

@RestController
public class AdminDeskController {
  private final DashboardService dashboard;
  private final DeskService desk;
  private final ProofService proofs;
  private final SignalService signals;
  private final CryptoService crypto;
  private final AuthService auth;
  private final StorageService storage;
  private final SmsPortalClient sms;
  private final com.hustle.repository.UserAccountRepository users;

  public AdminDeskController(DashboardService dashboard, DeskService desk, ProofService proofs, SignalService signals,
      CryptoService crypto, AuthService auth, StorageService storage, SmsPortalClient sms,
      com.hustle.repository.UserAccountRepository users) {
    this.dashboard = dashboard;
    this.desk = desk;
    this.proofs = proofs;
    this.signals = signals;
    this.crypto = crypto;
    this.auth = auth;
    this.storage = storage;
    this.sms = sms;
    this.users = users;
  }

  @GetMapping("/api/admin/dashboard")
  public DashboardView dashboard() {
    return dashboard.snapshot();
  }

  @GetMapping("/api/admin/settings")
  public DeskView settings() {
    return desk.view();
  }

  @PutMapping("/api/admin/settings")
  public DeskView saveSettings(@Valid @RequestBody DeskWrite write) {
    return desk.update(write);
  }

  @GetMapping("/api/admin/users")
  public List<UserView> users() {
    return users.findAll(PageRequest.of(0, 300, Sort.by(Sort.Direction.DESC, "createdAt"))).stream()
        .map(auth::toView)
        .toList();
  }

  @PostMapping("/api/admin/staff")
  public UserView addAdmin(@Valid @RequestBody AdminWrite write) {
    return auth.createAdmin(write);
  }

  @GetMapping("/api/admin/proofs")
  public List<ProofView> proofs(@RequestParam(required = false) ProofStatus status) {
    return proofs.queue(status);
  }

  @PostMapping("/api/admin/proofs/{id}/decision")
  public ProofView decide(@PathVariable UUID id, @Valid @RequestBody DecisionWrite write) {
    return proofs.decide(auth.requireUser(CurrentUser.require().id()), id, write);
  }

  @GetMapping("/api/admin/proofs/{id}/file")
  public ResponseEntity<StreamingResponseBody> proofFile(@PathVariable UUID id) {
    PaymentProof proof = proofs.requireFile(id, auth.requireUser(CurrentUser.require().id()), true);
    return FileResponses.inline(storage.get(proof.getObjectKey()), proof.getContentType(), proof.getFileName());
  }

  @GetMapping("/api/admin/signals")
  public List<SignalView> signals() {
    return signals.all();
  }

  @PostMapping("/api/admin/signals")
  public SignalPostResult postSignal(@Valid @RequestBody SignalWrite write) {
    return signals.post(auth.requireUser(CurrentUser.require().id()), write);
  }

  @PostMapping("/api/admin/signals/{id}/resend")
  public SignalPostResult resend(@PathVariable UUID id, @RequestParam(required = false) Boolean testMode) {
    return signals.resend(id, testMode);
  }

  @PostMapping("/api/admin/sms")
  public SmsResult sms(@Valid @RequestBody SmsWrite write) {
    return signals.broadcast(write);
  }

  @GetMapping("/api/admin/sms")
  public List<SmsLogView> smsLog() {
    return signals.logs();
  }

  @GetMapping("/api/admin/sms/balance")
  public BalanceView balance() {
    if (!sms.configured()) {
      return new BalanceView(false, sms.defaultTestMode(), null, "Set SMS_CLIENT_ID and SMS_API_SECRET");
    }
    try {
      return new BalanceView(true, sms.defaultTestMode(), sms.balance(), null);
    } catch (RuntimeException ex) {
      return new BalanceView(true, sms.defaultTestMode(), null, ex.getMessage());
    }
  }

  @GetMapping("/api/admin/crypto")
  public List<CryptoView> crypto() {
    return crypto.all();
  }

  @PatchMapping("/api/admin/crypto/{id}")
  public CryptoView cryptoStatus(@PathVariable UUID id, @Valid @RequestBody CryptoStatusWrite write) {
    return crypto.updateStatus(id, write.status());
  }
}
