package com.hustle.service;

import com.hustle.exception.ApiException;
import com.hustle.model.Course;
import com.hustle.model.PaymentProof;
import com.hustle.model.ProofPurpose;
import com.hustle.model.ProofStatus;
import com.hustle.model.UserAccount;
import com.hustle.repository.CourseRepository;
import com.hustle.repository.PaymentProofRepository;
import com.hustle.util.FileChecks;
import com.hustle.web.dto.ApiDtos.DecisionWrite;
import com.hustle.web.dto.ApiDtos.ProofView;
import com.hustle.web.dto.ApiDtos.SignalAccessView;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ProofService {
  private final PaymentProofRepository proofs;
  private final CourseRepository courses;
  private final StorageService storage;
  private final MailService mail;
  private final DeskService desk;

  public ProofService(PaymentProofRepository proofs, CourseRepository courses, StorageService storage, MailService mail, DeskService desk) {
    this.proofs = proofs;
    this.courses = courses;
    this.storage = storage;
    this.mail = mail;
    this.desk = desk;
  }

  @Transactional
  public ProofView submit(UserAccount user, ProofPurpose purpose, UUID courseId, String note, MultipartFile file) {
    Course course = null;
    if (purpose == ProofPurpose.COURSE) {
      if (courseId == null) throw new ApiException(HttpStatus.BAD_REQUEST, "Choose the course this receipt is for");
      course = courses.findById(courseId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Course not found"));
      if (!course.isPublished()) throw new ApiException(HttpStatus.BAD_REQUEST, "That course is not open");
      if (course.isFree()) throw new ApiException(HttpStatus.BAD_REQUEST, "This course is free. No receipt is needed.");
      if (proofs.existsByUser_IdAndCourse_IdAndPurposeAndStatus(user.getId(), course.getId(), ProofPurpose.COURSE, ProofStatus.APPROVED)) {
        throw new ApiException(HttpStatus.CONFLICT, "You already have access to this course");
      }
    }
    String type = FileChecks.proof(file);
    PaymentProof proof = new PaymentProof();
    proof.setUser(user);
    proof.setPurpose(purpose);
    proof.setCourse(course);
    proof.setNote(note == null ? "" : note.trim());
    proof.setFileName(FileChecks.safeName(file.getOriginalFilename()));
    proof.setContentType(type);
    proof.setStatus(ProofStatus.PENDING);
    proofs.save(proof);
    String key = "proofs/" + user.getId() + "/" + proof.getId();
    storage.put(key, file, type);
    proof.setObjectKey(key);
    mail.sendProofToDesk(proof);
    return toView(proof);
  }

  @Transactional(readOnly = true)
  public List<ProofView> mine(UserAccount user) {
    return proofs.findByUser_IdOrderByCreatedAtDesc(user.getId()).stream().map(this::toView).toList();
  }

  @Transactional(readOnly = true)
  public List<ProofView> queue(ProofStatus status) {
    var page = PageRequest.of(0, 200);
    var rows = status == null
        ? proofs.findAllByOrderByCreatedAtDesc(page).getContent()
        : proofs.findByStatusOrderByCreatedAtDesc(status, page).getContent();
    return rows.stream().map(this::toView).toList();
  }

  @Transactional
  public ProofView decide(UserAccount reviewer, UUID id, DecisionWrite write) {
    if (write.status() != ProofStatus.APPROVED && write.status() != ProofStatus.REJECTED) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Choose approved or rejected");
    }
    PaymentProof proof = proofs.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Receipt not found"));
    proof.setStatus(write.status());
    proof.setReviewNote(write.reviewNote() == null ? "" : write.reviewNote().trim());
    proof.setReviewedBy(reviewer);
    proof.setReviewedAt(Instant.now());
    if (write.status() == ProofStatus.APPROVED && proof.getPurpose() == ProofPurpose.SIGNAL) {
      proof.setAccessUntil(resolveUntil(write.accessUntil()));
    } else {
      proof.setAccessUntil(null);
    }
    mail.sendProofDecision(proof.getUser().getEmail(), proof.getUser().getFirstName(), proof, write.status() == ProofStatus.APPROVED);
    return toView(proof);
  }

  @Transactional(readOnly = true)
  public PaymentProof requireFile(UUID id, UserAccount requester, boolean admin) {
    PaymentProof proof = proofs.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Receipt not found"));
    if (!admin && !proof.getUser().getId().equals(requester.getId())) {
      throw new ApiException(HttpStatus.FORBIDDEN, "That receipt belongs to another account");
    }
    return proof;
  }

  @Transactional(readOnly = true)
  public SignalAccessView signalAccess(UserAccount user) {
    var setting = desk.get();
    Instant now = Instant.now();
    List<PaymentProof> rows = proofs.findByUser_IdOrderByCreatedAtDesc(user.getId());
    boolean pending = false;
    boolean expired = false;
    boolean openEnded = false;
    Instant until = null;
    for (PaymentProof proof : rows) {
      if (proof.getPurpose() != ProofPurpose.SIGNAL) continue;
      if (proof.getStatus() == ProofStatus.PENDING) pending = true;
      if (proof.getStatus() != ProofStatus.APPROVED) continue;
      if (proof.getAccessUntil() == null || proof.getAccessUntil().isAfter(now)) {
        if (proof.getAccessUntil() == null) openEnded = true;
        else if (until == null || proof.getAccessUntil().isAfter(until)) until = proof.getAccessUntil();
      } else {
        expired = true;
      }
    }
    boolean active = openEnded || until != null;
    String status = active ? "ACTIVE" : pending ? "PENDING" : expired ? "EXPIRED" : "NONE";
    return new SignalAccessView(
        active, status, openEnded ? null : until,
        setting.getSignalPriceNad(), setting.getSignalAccessDays(), setting.getSignalPaymentInstructions());
  }

  private Instant resolveUntil(LocalDate requested) {
    if (requested != null) {
      return requested.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
    }
    int days = Math.max(1, desk.get().getSignalAccessDays());
    return Instant.now().plusSeconds(days * 86400L);
  }

  private ProofView toView(PaymentProof proof) {
    UserAccount user = proof.getUser();
    Course course = proof.getCourse();
    return new ProofView(
        proof.getId(),
        user.getId(),
        user.getFirstName() + " " + user.getLastName(),
        user.getEmail(),
        proof.getPurpose().name(),
        course == null ? null : course.getId(),
        course == null ? null : course.getTitle(),
        proof.getFileName(),
        proof.getContentType(),
        proof.getNote(),
        proof.getStatus().name(),
        proof.getReviewNote(),
        proof.getCreatedAt(),
        proof.getReviewedAt(),
        proof.getAccessUntil());
  }

  public List<UserAccount> activeSignalMembers() {
    return proofs.activeSignalMembers(Instant.now()).stream()
        .sorted(Comparator.comparing(UserAccount::getEmail))
        .toList();
  }
}
