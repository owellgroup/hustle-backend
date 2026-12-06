package com.hustle.web;

import com.hustle.model.PaymentProof;
import com.hustle.model.ProofPurpose;
import com.hustle.model.RequestSource;
import com.hustle.model.UserAccount;
import com.hustle.security.CurrentUser;
import com.hustle.service.AuthService;
import com.hustle.service.CourseService;
import com.hustle.service.CryptoService;
import com.hustle.service.ProofService;
import com.hustle.service.SignalService;
import com.hustle.service.StorageService;
import com.hustle.web.dto.ApiDtos.CourseView;
import com.hustle.web.dto.ApiDtos.CryptoResult;
import com.hustle.web.dto.ApiDtos.CryptoView;
import com.hustle.web.dto.ApiDtos.CryptoWrite;
import com.hustle.web.dto.ApiDtos.MediaLink;
import com.hustle.web.dto.ApiDtos.MessageResult;
import com.hustle.web.dto.ApiDtos.PasswordWrite;
import com.hustle.web.dto.ApiDtos.ProfileWrite;
import com.hustle.web.dto.ApiDtos.ProgressWrite;
import com.hustle.web.dto.ApiDtos.ProofView;
import com.hustle.web.dto.ApiDtos.SignalAccessView;
import com.hustle.web.dto.ApiDtos.SignalView;
import com.hustle.web.dto.ApiDtos.UserView;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

@RestController
public class PortalController {
  private final AuthService auth;
  private final CourseService courses;
  private final ProofService proofs;
  private final SignalService signals;
  private final CryptoService crypto;
  private final StorageService storage;

  public PortalController(AuthService auth, CourseService courses, ProofService proofs, SignalService signals,
      CryptoService crypto, StorageService storage) {
    this.auth = auth;
    this.courses = courses;
    this.proofs = proofs;
    this.signals = signals;
    this.crypto = crypto;
    this.storage = storage;
  }

  @GetMapping("/api/me")
  public UserView me() {
    return auth.me(user());
  }

  @PatchMapping("/api/me")
  public UserView profile(@Valid @RequestBody ProfileWrite write) {
    return auth.updateProfile(user(), write);
  }

  @PostMapping("/api/me/password")
  public MessageResult password(@Valid @RequestBody PasswordWrite write) {
    return auth.changePassword(user(), write);
  }

  @GetMapping("/api/me/courses")
  public List<CourseView> courses() {
    return courses.published(user());
  }

  @GetMapping("/api/me/courses/{id}")
  public CourseView course(@PathVariable UUID id) {
    return courses.publishedOne(id, user());
  }

  @GetMapping("/api/me/courses/{id}/media-url")
  public MediaLink media(@PathVariable UUID id) {
    return courses.mediaLink(user(), id);
  }

  @PostMapping("/api/me/courses/{id}/topics/{topicId}/progress")
  public CourseView progress(@PathVariable UUID id, @PathVariable UUID topicId, @Valid @RequestBody ProgressWrite write) {
    return courses.setTopicDone(user(), id, topicId, write.completed());
  }

  @GetMapping("/api/me/signals/access")
  public SignalAccessView signalAccess() {
    return proofs.signalAccess(user());
  }

  @GetMapping("/api/me/signals")
  public List<SignalView> signals() {
    return signals.feedFor(user());
  }

  @GetMapping("/api/me/proofs")
  public List<ProofView> proofs() {
    return proofs.mine(user());
  }

  @PostMapping(value = "/api/me/proofs", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public ProofView submitProof(
      @RequestParam ProofPurpose purpose,
      @RequestParam(required = false) UUID courseId,
      @RequestParam(required = false) String note,
      @RequestParam("file") MultipartFile file) {
    return proofs.submit(user(), purpose, courseId, note, file);
  }

  @GetMapping("/api/me/proofs/{id}/file")
  public ResponseEntity<StreamingResponseBody> proofFile(@PathVariable UUID id) {
    PaymentProof proof = proofs.requireFile(id, user(), false);
    return FileResponses.inline(storage.get(proof.getObjectKey()), proof.getContentType(), proof.getFileName());
  }

  @PostMapping("/api/me/crypto")
  public CryptoResult crypto(@Valid @RequestBody CryptoWrite write) {
    return crypto.submit(user(), write, RequestSource.PORTAL);
  }

  @GetMapping("/api/me/crypto")
  public List<CryptoView> myCrypto() {
    return crypto.mine(user());
  }

  private UserAccount user() {
    return auth.requireUser(CurrentUser.require().id());
  }
}
