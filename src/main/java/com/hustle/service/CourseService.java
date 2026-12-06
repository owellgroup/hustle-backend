package com.hustle.service;

import com.hustle.exception.ApiException;
import com.hustle.model.Course;
import com.hustle.model.CourseTopic;
import com.hustle.model.MediaKind;
import com.hustle.model.ProofPurpose;
import com.hustle.model.ProofStatus;
import com.hustle.model.TopicProgress;
import com.hustle.model.UserAccount;
import com.hustle.repository.CourseRepository;
import com.hustle.repository.PaymentProofRepository;
import com.hustle.repository.TopicProgressRepository;
import com.hustle.util.FileChecks;
import com.hustle.web.dto.ApiDtos.CourseView;
import com.hustle.web.dto.ApiDtos.CourseWrite;
import com.hustle.web.dto.ApiDtos.MediaLink;
import com.hustle.web.dto.ApiDtos.TopicView;
import com.hustle.web.dto.ApiDtos.TopicWrite;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class CourseService {
  private final CourseRepository courses;
  private final PaymentProofRepository proofs;
  private final TopicProgressRepository progress;
  private final StorageService storage;

  public CourseService(CourseRepository courses, PaymentProofRepository proofs, TopicProgressRepository progress, StorageService storage) {
    this.courses = courses;
    this.proofs = proofs;
    this.progress = progress;
    this.storage = storage;
  }

  @Transactional(readOnly = true)
  public List<CourseView> published(UserAccount viewer) {
    Set<UUID> done = doneIds(viewer);
    return courses.findByPublishedTrueOrderByCreatedAtDesc().stream()
        .map(course -> toView(course, viewer, false, done))
        .toList();
  }

  @Transactional(readOnly = true)
  public List<CourseView> all() {
    return courses.findAll().stream()
        .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
        .map(course -> toView(course, null, true, Set.of()))
        .toList();
  }

  @Transactional(readOnly = true)
  public CourseView publishedOne(UUID id, UserAccount viewer) {
    Course course = require(id);
    if (!course.isPublished()) {
      throw new ApiException(HttpStatus.NOT_FOUND, "That course is not on the desk");
    }
    return toView(course, viewer, canAccess(viewer, course), doneIds(viewer));
  }

  @Transactional(readOnly = true)
  public CourseView adminOne(UUID id) {
    return toView(require(id), null, true, Set.of());
  }

  @Transactional
  public CourseView create(UserAccount author, CourseWrite write) {
    Course course = new Course();
    course.setCreatedBy(author);
    apply(course, write);
    courses.saveAndFlush(course);
    return toView(course, author, true, Set.of());
  }

  @Transactional
  public CourseView update(UUID id, CourseWrite write) {
    Course course = require(id);
    apply(course, write);
    courses.saveAndFlush(course);
    return toView(course, null, true, Set.of());
  }

  @Transactional
  public void delete(UUID id) {
    Course course = require(id);
    if (proofs.existsByCourse_Id(id)) {
      throw new ApiException(HttpStatus.CONFLICT, "This course has receipts on file. Unpublish it instead.");
    }
    courses.delete(course);
  }

  @Transactional
  public CourseView storeCover(UUID id, MultipartFile file) {
    Course course = require(id);
    String type = FileChecks.cover(file);
    String key = "courses/" + course.getId() + "/cover";
    storage.put(key, file, type);
    course.setCoverKey(key);
    course.setCoverContentType(type);
    return toView(course, null, true, Set.of());
  }

  @Transactional
  public CourseView storeTopicImage(UUID courseId, UUID topicId, MultipartFile file) {
    Course course = require(courseId);
    CourseTopic topic = topic(course, topicId);
    String type = FileChecks.cover(file);
    String key = "courses/" + course.getId() + "/topics/" + topic.getId();
    storage.put(key, file, type);
    topic.setImageKey(key);
    topic.setImageContentType(type);
    return toView(course, null, true, Set.of());
  }

  @Transactional
  public CourseView storeMedia(UUID id, MultipartFile file) {
    Course course = require(id);
    FileChecks.Stored stored = FileChecks.lesson(file);
    String key = "courses/" + course.getId() + "/lesson";
    storage.put(key, file, stored.contentType());
    course.setMediaKey(key);
    course.setMediaContentType(stored.contentType());
    course.setMediaFileName(stored.fileName());
    course.setMediaKind(stored.kind());
    return toView(course, null, true, Set.of());
  }

  @Transactional(readOnly = true)
  public Course requirePublishedCover(UUID id) {
    Course course = require(id);
    if (!course.isPublished() || course.getCoverKey() == null) {
      throw new ApiException(HttpStatus.NOT_FOUND, "No cover for that course");
    }
    return course;
  }

  @Transactional(readOnly = true)
  public Course requireCover(UUID id) {
    Course course = require(id);
    if (course.getCoverKey() == null) throw new ApiException(HttpStatus.NOT_FOUND, "No cover for that course");
    return course;
  }

  @Transactional(readOnly = true)
  public CourseTopic requireTopicImage(UUID courseId, UUID topicId, boolean publishedOnly) {
    Course course = require(courseId);
    if (publishedOnly && !course.isPublished()) {
      throw new ApiException(HttpStatus.NOT_FOUND, "That course is not on the desk");
    }
    CourseTopic topic = topic(course, topicId);
    if (topic.getImageKey() == null) {
      throw new ApiException(HttpStatus.NOT_FOUND, "That topic has no image");
    }
    return topic;
  }

  @Transactional(readOnly = true)
  public MediaLink mediaLink(UserAccount viewer, UUID id) {
    Course course = require(id);
    if (!canAccess(viewer, course)) {
      throw new ApiException(HttpStatus.FORBIDDEN, "This lesson opens after the desk approves your receipt");
    }
    if (course.getMediaKey() == null || course.getMediaKind() == MediaKind.NONE) {
      throw new ApiException(HttpStatus.NOT_FOUND, "This course has no video or picture yet");
    }
    return new MediaLink(storage.presign(course.getMediaKey()), course.getMediaKind().name(), course.getMediaContentType());
  }

  public boolean canAccess(UserAccount viewer, Course course) {
    if (viewer == null || !viewer.isEmailVerified()) return false;
    if (viewer.getRole().isStaff() || course.isFree()) return true;
    return proofs.existsByUser_IdAndCourse_IdAndPurposeAndStatus(viewer.getId(), course.getId(), ProofPurpose.COURSE, ProofStatus.APPROVED);
  }

  private void apply(Course course, CourseWrite write) {
    if (!write.free() && (write.priceNad() == null || write.priceNad().compareTo(BigDecimal.ZERO) <= 0)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "A paid course needs a price in Namibian dollars");
    }
    course.setTitle(write.title().trim());
    course.setSummary(write.summary().trim());
    course.setDescription(write.description().trim());
    course.setDetails(write.details() == null ? "" : write.details().trim());
    course.setFree(write.free());
    course.setPriceNad(write.free() ? null : write.priceNad());
    course.setPublished(write.published());
    syncTopics(course, write.topics() == null ? List.of() : write.topics());
  }

  private void syncTopics(Course course, List<TopicWrite> incoming) {
    Map<UUID, CourseTopic> existing = new LinkedHashMap<>();
    for (CourseTopic topic : course.getTopics()) {
      if (topic.getId() != null) existing.put(topic.getId(), topic);
    }
    List<CourseTopic> ordered = new ArrayList<>();
    int index = 1;
    for (TopicWrite topicWrite : incoming) {
      CourseTopic topic = topicWrite.id() == null ? null : existing.remove(topicWrite.id());
      if (topic == null) topic = new CourseTopic();
      topic.setTitle(topicWrite.title().trim());
      topic.setBody(topicWrite.body().trim());
      topic.setPosition(topicWrite.position() == null ? index : topicWrite.position());
      ordered.add(topic);
      index++;
    }
    course.getTopics().removeIf(topic -> topic.getId() != null && !ordered.contains(topic));
    for (CourseTopic topic : ordered) {
      if (!course.getTopics().contains(topic)) {
        topic.setCourse(course);
        course.getTopics().add(topic);
      }
    }
  }

  private CourseTopic topic(Course course, UUID topicId) {
    return course.getTopics().stream()
        .filter(item -> topicId.equals(item.getId()))
        .findFirst()
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Topic not found"));
  }

  private Course require(UUID id) {
    return courses.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Course not found"));
  }

  @Transactional
  public CourseView setTopicDone(UserAccount user, UUID courseId, UUID topicId, boolean completed) {
    Course course = require(courseId);
    if (!course.isPublished()) {
      throw new ApiException(HttpStatus.NOT_FOUND, "That course is not on the desk");
    }
    if (!canAccess(user, course)) {
      throw new ApiException(HttpStatus.FORBIDDEN, "Open the course before marking a topic finished");
    }
    CourseTopic item = topic(course, topicId);
    progress.findByUser_IdAndTopic_Id(user.getId(), item.getId()).ifPresentOrElse(existing -> {
      if (!completed) progress.delete(existing);
    }, () -> {
      if (!completed) return;
      TopicProgress row = new TopicProgress();
      row.setUser(user);
      row.setCourse(course);
      row.setTopic(item);
      progress.save(row);
    });
    return toView(course, user, true, doneIds(user));
  }

  private Set<UUID> doneIds(UserAccount viewer) {
    if (viewer == null) return Set.of();
    return progress.findTopicIdsByUserId(viewer.getId());
  }

  private CourseView toView(Course course, UserAccount viewer, boolean includeBodies, Set<UUID> done) {
    boolean bodies = includeBodies && (viewer == null || canAccess(viewer, course));
    String access = viewer == null && includeBodies ? "OPEN" : accessOf(course, viewer);
    List<TopicView> topics = course.getTopics().stream()
        .sorted(Comparator.comparingInt(CourseTopic::getPosition))
        .map(topic -> new TopicView(
            topic.getId(), topic.getTitle(), bodies ? topic.getBody() : null, topic.getPosition(),
            topic.getImageKey() != null, topic.getId() != null && done.contains(topic.getId())))
        .toList();
    int total = topics.size();
    int finished = (int) topics.stream().filter(TopicView::completed).count();
    int percent = total == 0 ? 0 : (int) Math.round(finished * 100.0 / total);
    return new CourseView(
        course.getId(), course.getTitle(), course.getSummary(), course.getDescription(), course.getDetails(),
        course.isFree(), course.getPriceNad(), course.isPublished(),
        course.getCoverKey() != null, course.getMediaKey() != null,
        course.getMediaKind().name(), access, topics, course.getCreatedAt(), percent);
  }

  private String accessOf(Course course, UserAccount viewer) {
    if (viewer == null) return "SIGNED_OUT";
    if (canAccess(viewer, course)) return "OPEN";
    if (proofs.existsByUser_IdAndCourse_IdAndPurposeAndStatus(viewer.getId(), course.getId(), ProofPurpose.COURSE, ProofStatus.PENDING)) {
      return "PENDING";
    }
    return "LOCKED";
  }
}
