package com.hustle.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "courses")
public class Course {
  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(nullable = false, length = 160)
  private String title;

  @Column(nullable = false, length = 320)
  private String summary;

  @Column(nullable = false, length = 6000)
  private String description;

  @Column(length = 8000)
  private String details;

  @Column(nullable = false)
  private boolean free;

  @Column(precision = 12, scale = 2)
  private BigDecimal priceNad;

  @Column(nullable = false)
  private boolean published;

  private String coverKey;
  private String coverContentType;
  private String mediaKey;
  private String mediaContentType;
  private String mediaFileName;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private MediaKind mediaKind = MediaKind.NONE;

  @ManyToOne
  @JoinColumn(name = "created_by")
  private UserAccount createdBy;

  private Instant createdAt;

  @OneToMany(mappedBy = "course", cascade = CascadeType.ALL, orphanRemoval = true)
  @OrderBy("position ASC")
  private List<CourseTopic> topics = new ArrayList<>();

  @PrePersist
  void onCreate() {
    if (createdAt == null) createdAt = Instant.now();
  }

  public void replaceTopics(List<CourseTopic> next) {
    topics.clear();
    for (CourseTopic topic : next) {
      topic.setCourse(this);
      topics.add(topic);
    }
  }

  public UUID getId() { return id; }
  public String getTitle() { return title; }
  public void setTitle(String title) { this.title = title; }
  public String getSummary() { return summary; }
  public void setSummary(String summary) { this.summary = summary; }
  public String getDescription() { return description; }
  public void setDescription(String description) { this.description = description; }
  public String getDetails() { return details; }
  public void setDetails(String details) { this.details = details; }
  public boolean isFree() { return free; }
  public void setFree(boolean free) { this.free = free; }
  public BigDecimal getPriceNad() { return priceNad; }
  public void setPriceNad(BigDecimal priceNad) { this.priceNad = priceNad; }
  public boolean isPublished() { return published; }
  public void setPublished(boolean published) { this.published = published; }
  public String getCoverKey() { return coverKey; }
  public void setCoverKey(String coverKey) { this.coverKey = coverKey; }
  public String getCoverContentType() { return coverContentType; }
  public void setCoverContentType(String coverContentType) { this.coverContentType = coverContentType; }
  public String getMediaKey() { return mediaKey; }
  public void setMediaKey(String mediaKey) { this.mediaKey = mediaKey; }
  public String getMediaContentType() { return mediaContentType; }
  public void setMediaContentType(String mediaContentType) { this.mediaContentType = mediaContentType; }
  public String getMediaFileName() { return mediaFileName; }
  public void setMediaFileName(String mediaFileName) { this.mediaFileName = mediaFileName; }
  public MediaKind getMediaKind() { return mediaKind; }
  public void setMediaKind(MediaKind mediaKind) { this.mediaKind = mediaKind; }
  public UserAccount getCreatedBy() { return createdBy; }
  public void setCreatedBy(UserAccount createdBy) { this.createdBy = createdBy; }
  public Instant getCreatedAt() { return createdAt; }
  public List<CourseTopic> getTopics() { return topics; }
}
