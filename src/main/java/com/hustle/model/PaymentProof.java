package com.hustle.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payment_proofs")
public class PaymentProof {
  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "user_id")
  private UserAccount user;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private ProofPurpose purpose;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "course_id")
  private Course course;

  @Column(nullable = false)
  private String objectKey;

  @Column(nullable = false, length = 240)
  private String fileName;

  @Column(nullable = false, length = 120)
  private String contentType;

  @Column(length = 1000)
  private String note;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private ProofStatus status = ProofStatus.PENDING;

  @Column(length = 1000)
  private String reviewNote;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "reviewed_by")
  private UserAccount reviewedBy;

  private Instant reviewedAt;
  private Instant accessUntil;
  private Instant createdAt;

  @PrePersist
  void onCreate() {
    if (createdAt == null) createdAt = Instant.now();
  }

  public UUID getId() { return id; }
  public UserAccount getUser() { return user; }
  public void setUser(UserAccount user) { this.user = user; }
  public ProofPurpose getPurpose() { return purpose; }
  public void setPurpose(ProofPurpose purpose) { this.purpose = purpose; }
  public Course getCourse() { return course; }
  public void setCourse(Course course) { this.course = course; }
  public String getObjectKey() { return objectKey; }
  public void setObjectKey(String objectKey) { this.objectKey = objectKey; }
  public String getFileName() { return fileName; }
  public void setFileName(String fileName) { this.fileName = fileName; }
  public String getContentType() { return contentType; }
  public void setContentType(String contentType) { this.contentType = contentType; }
  public String getNote() { return note; }
  public void setNote(String note) { this.note = note; }
  public ProofStatus getStatus() { return status; }
  public void setStatus(ProofStatus status) { this.status = status; }
  public String getReviewNote() { return reviewNote; }
  public void setReviewNote(String reviewNote) { this.reviewNote = reviewNote; }
  public UserAccount getReviewedBy() { return reviewedBy; }
  public void setReviewedBy(UserAccount reviewedBy) { this.reviewedBy = reviewedBy; }
  public Instant getReviewedAt() { return reviewedAt; }
  public void setReviewedAt(Instant reviewedAt) { this.reviewedAt = reviewedAt; }
  public Instant getAccessUntil() { return accessUntil; }
  public void setAccessUntil(Instant accessUntil) { this.accessUntil = accessUntil; }
  public Instant getCreatedAt() { return createdAt; }
}
