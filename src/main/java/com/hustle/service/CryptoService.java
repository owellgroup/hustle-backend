package com.hustle.service;

import com.hustle.exception.ApiException;
import com.hustle.model.CryptoRequest;
import com.hustle.model.RequestSource;
import com.hustle.model.RequestStatus;
import com.hustle.model.UserAccount;
import com.hustle.repository.CryptoRequestRepository;
import com.hustle.util.PhoneNumbers;
import com.hustle.web.dto.ApiDtos.CryptoResult;
import com.hustle.web.dto.ApiDtos.CryptoView;
import com.hustle.web.dto.ApiDtos.CryptoWrite;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CryptoService {
  private final CryptoRequestRepository requests;
  private final MailService mail;

  public CryptoService(CryptoRequestRepository requests, MailService mail) {
    this.requests = requests;
    this.mail = mail;
  }

  @Transactional
  public CryptoResult submit(UserAccount user, CryptoWrite write, RequestSource source) {
    CryptoRequest request = new CryptoRequest();
    request.setUser(user);
    request.setFullName(write.fullName().trim());
    request.setEmail(write.email().trim().toLowerCase());
    request.setPhone(PhoneNumbers.toMsisdn(write.phone()));
    request.setRequestType(write.requestType());
    request.setFromAsset(write.fromAsset().trim().toUpperCase());
    request.setToAsset(write.toAsset().trim().toUpperCase());
    request.setAmount(write.amount().trim());
    request.setNote(write.note() == null ? "" : write.note().trim());
    request.setSource(source);
    request.setStatus(RequestStatus.NEW);
    requests.save(request);
    boolean mailed = mail.sendCryptoToDesk(request);
    request.setEmailDelivered(mailed);
    String message = mailed
        ? "Request received. The desk has it in the admin panel and by email."
        : "Request received in the admin panel. The desk email could not be sent.";
    return new CryptoResult(toView(request), mailed, message);
  }

  @Transactional(readOnly = true)
  public List<CryptoView> mine(UserAccount user) {
    return requests.findByUser_IdOrderByCreatedAtDesc(user.getId()).stream().map(this::toView).toList();
  }

  @Transactional(readOnly = true)
  public List<CryptoView> all() {
    return requests.findTop300ByOrderByCreatedAtDesc().stream().map(this::toView).toList();
  }

  @Transactional
  public CryptoView updateStatus(UUID id, RequestStatus status) {
    CryptoRequest request = requests.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Request not found"));
    request.setStatus(status);
    return toView(request);
  }

  private CryptoView toView(CryptoRequest request) {
    return new CryptoView(
        request.getId(), request.getFullName(), request.getEmail(), request.getPhone(),
        request.getRequestType().name(), request.getFromAsset(), request.getToAsset(), request.getAmount(),
        request.getNote(), request.getStatus().name(), request.getSource(), request.isEmailDelivered(), request.getCreatedAt());
  }
}
