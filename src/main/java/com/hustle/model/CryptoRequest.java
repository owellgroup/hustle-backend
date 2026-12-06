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
@Table(name = "crypto_requests")
public class CryptoRequest {
  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id")
  private UserAccount user;

  @Column(nullable = false, length = 160)
  private String fullName;

  @Column(nullable = false, length = 180)
  private String email;

  @Column(nullable = false, length = 20)
  private String phone;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private CryptoType requestType;

  @Column(nullable = false, length = 40)
  private String fromAsset;

  @Column(nullable = false, length = 40)
  private String toAsset;

  @Column(nullable = false, length = 60)
  private String amount;

  @Column(length = 2000)
  private String note;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private RequestStatus status = RequestStatus.NEW;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private RequestSource source;

  @Column(nullable = false)
  private boolean emailDelivered;

  private Instant createdAt;

  @PrePersist
  void onCreate() {
    if (createdAt == null) createdAt = Instant.now();
  }

  public UUID getId() { return id; }
  public UserAccount getUser() { return user; }
  public void setUser(UserAccount user) { this.user = user; }
  public String getFullName() { return fullName; }
  public void setFullName(String fullName) { this.fullName = fullName; }
  public String getEmail() { return email; }
  public void setEmail(String email) { this.email = email; }
  public String getPhone() { return phone; }
  public void setPhone(String phone) { this.phone = phone; }
  public CryptoType getRequestType() { return requestType; }
  public void setRequestType(CryptoType requestType) { this.requestType = requestType; }
  public String getFromAsset() { return fromAsset; }
  public void setFromAsset(String fromAsset) { this.fromAsset = fromAsset; }
  public String getToAsset() { return toAsset; }
  public void setToAsset(String toAsset) { this.toAsset = toAsset; }
  public String getAmount() { return amount; }
  public void setAmount(String amount) { this.amount = amount; }
  public String getNote() { return note; }
  public void setNote(String note) { this.note = note; }
  public RequestStatus getStatus() { return status; }
  public void setStatus(RequestStatus status) { this.status = status; }
  public RequestSource getSource() { return source; }
  public void setSource(RequestSource source) { this.source = source; }
  public boolean isEmailDelivered() { return emailDelivered; }
  public void setEmailDelivered(boolean emailDelivered) { this.emailDelivered = emailDelivered; }
  public Instant getCreatedAt() { return createdAt; }
}
