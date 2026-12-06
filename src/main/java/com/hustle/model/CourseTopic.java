package com.hustle.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "course_topics")
public class CourseTopic {
  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "course_id")
  private Course course;

  @Column(nullable = false, length = 180)
  private String title;

  @Column(nullable = false, length = 8000)
  private String body;

  @Column(nullable = false)
  private int position;

  @Column(length = 300)
  private String imageKey;

  @Column(length = 80)
  private String imageContentType;

  public UUID getId() { return id; }
  public Course getCourse() { return course; }
  public void setCourse(Course course) { this.course = course; }
  public String getTitle() { return title; }
  public void setTitle(String title) { this.title = title; }
  public String getBody() { return body; }
  public void setBody(String body) { this.body = body; }
  public int getPosition() { return position; }
  public void setPosition(int position) { this.position = position; }
  public String getImageKey() { return imageKey; }
  public void setImageKey(String imageKey) { this.imageKey = imageKey; }
  public String getImageContentType() { return imageContentType; }
  public void setImageContentType(String imageContentType) { this.imageContentType = imageContentType; }
}
