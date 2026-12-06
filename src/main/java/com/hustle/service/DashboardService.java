package com.hustle.service;

import com.hustle.model.ProofStatus;
import com.hustle.model.RequestStatus;
import com.hustle.repository.CourseRepository;
import com.hustle.repository.CryptoRequestRepository;
import com.hustle.repository.ForexSignalRepository;
import com.hustle.repository.PaymentProofRepository;
import com.hustle.repository.UserAccountRepository;
import com.hustle.web.dto.ApiDtos.DashboardView;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {
  private final UserAccountRepository users;
  private final PaymentProofRepository proofs;
  private final CryptoRequestRepository crypto;
  private final CourseRepository courses;
  private final ForexSignalRepository signals;
  private final SmsPortalClient sms;

  public DashboardService(UserAccountRepository users, PaymentProofRepository proofs, CryptoRequestRepository crypto,
      CourseRepository courses, ForexSignalRepository signals, SmsPortalClient sms) {
    this.users = users;
    this.proofs = proofs;
    this.crypto = crypto;
    this.courses = courses;
    this.signals = signals;
    this.sms = sms;
  }

  @Transactional(readOnly = true)
  public DashboardView snapshot() {
    return new DashboardView(
        users.count(),
        proofs.countByStatus(ProofStatus.PENDING),
        proofs.countActiveSignalMembers(Instant.now()),
        crypto.countByStatus(RequestStatus.NEW),
        courses.count(),
        signals.count(),
        sms.configured(),
        sms.defaultTestMode());
  }
}
