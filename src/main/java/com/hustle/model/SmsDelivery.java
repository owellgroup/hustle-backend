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
@Table(name = "sms_deliveries")
public class SmsDelivery {
  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "signal_id")
  private ForexSignal signal;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "user_id")
  private UserAccount user;

  @Column(nullable = false, length = 20)
  private String phone;

  @Column(nullable = false, length = 1000)
  private String body;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private SmsState state;

  private Long providerEventId;

  @Column(length = 2000)
  private String providerDetail;

  private Instant createdAt;

  @PrePersist
  void onCreate() {
    if (createdAt == null) createdAt = Instant.now();
  }

  public UUID getId() { return id; }
  public ForexSignal getSignal() { return signal; }
  public void setSignal(ForexSignal signal) { this.signal = signal; }
  public UserAccount getUser() { return user; }
  public void setUser(UserAccount user) { this.user = user; }
  public String getPhone() { return phone; }
  public void setPhone(String phone) { this.phone = phone; }
  public String getBody() { return body; }
  public void setBody(String body) { this.body = body; }
  public SmsState getState() { return state; }
  public void setState(SmsState state) { this.state = state; }
  public Long getProviderEventId() { return providerEventId; }
  public void setProviderEventId(Long providerEventId) { this.providerEventId = providerEventId; }
  public String getProviderDetail() { return providerDetail; }
  public void setProviderDetail(String providerDetail) { this.providerDetail = providerDetail; }
  public Instant getCreatedAt() { return createdAt; }
}
