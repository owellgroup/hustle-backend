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
@Table(name = "forex_signals")
public class ForexSignal {
  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(nullable = false, length = 20)
  private String pair;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 10)
  private SignalSide side;

  @Column(nullable = false, length = 40)
  private String entryPrice;

  @Column(nullable = false, length = 40)
  private String stopLoss;

  @Column(nullable = false, length = 40)
  private String takeProfit;

  @Column(nullable = false, length = 20)
  private String timeframe;

  @Column(length = 500)
  private String note;

  @Column(nullable = false)
  private boolean smsSent;

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "author_id")
  private UserAccount author;

  private Instant createdAt;

  @PrePersist
  void onCreate() {
    if (createdAt == null) createdAt = Instant.now();
  }

  public UUID getId() { return id; }
  public String getPair() { return pair; }
  public void setPair(String pair) { this.pair = pair; }
  public SignalSide getSide() { return side; }
  public void setSide(SignalSide side) { this.side = side; }
  public String getEntryPrice() { return entryPrice; }
  public void setEntryPrice(String entryPrice) { this.entryPrice = entryPrice; }
  public String getStopLoss() { return stopLoss; }
  public void setStopLoss(String stopLoss) { this.stopLoss = stopLoss; }
  public String getTakeProfit() { return takeProfit; }
  public void setTakeProfit(String takeProfit) { this.takeProfit = takeProfit; }
  public String getTimeframe() { return timeframe; }
  public void setTimeframe(String timeframe) { this.timeframe = timeframe; }
  public String getNote() { return note; }
  public void setNote(String note) { this.note = note; }
  public boolean isSmsSent() { return smsSent; }
  public void setSmsSent(boolean smsSent) { this.smsSent = smsSent; }
  public UserAccount getAuthor() { return author; }
  public void setAuthor(UserAccount author) { this.author = author; }
  public Instant getCreatedAt() { return createdAt; }
}
