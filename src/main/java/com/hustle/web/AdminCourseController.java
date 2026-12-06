package com.hustle.web;

import com.hustle.model.Course;
import com.hustle.security.CurrentUser;
import com.hustle.service.AuthService;
import com.hustle.service.CourseService;
import com.hustle.service.StorageService;
import com.hustle.web.dto.ApiDtos.CourseView;
import com.hustle.web.dto.ApiDtos.CourseWrite;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

@RestController
public class AdminCourseController {
  private final CourseService courses;
  private final AuthService auth;
  private final StorageService storage;

  public AdminCourseController(CourseService courses, AuthService auth, StorageService storage) {
    this.courses = courses;
    this.auth = auth;
    this.storage = storage;
  }

  @GetMapping("/api/admin/courses")
  public List<CourseView> list() {
    return courses.all();
  }

  @GetMapping("/api/admin/courses/{id}")
  public CourseView one(@PathVariable UUID id) {
    return courses.adminOne(id);
  }

  @PostMapping("/api/admin/courses")
  public CourseView create(@Valid @RequestBody CourseWrite write) {
    return courses.create(auth.requireUser(CurrentUser.require().id()), write);
  }

  @PutMapping("/api/admin/courses/{id}")
  public CourseView update(@PathVariable UUID id, @Valid @RequestBody CourseWrite write) {
    return courses.update(id, write);
  }

  @DeleteMapping("/api/admin/courses/{id}")
  public void delete(@PathVariable UUID id) {
    courses.delete(id);
  }

  @PostMapping(value = "/api/admin/courses/{id}/cover", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public CourseView cover(@PathVariable UUID id, @RequestParam("file") MultipartFile file) {
    return courses.storeCover(id, file);
  }

  @PostMapping(value = "/api/admin/courses/{id}/topics/{topicId}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public CourseView topicImage(@PathVariable UUID id, @PathVariable UUID topicId, @RequestParam("file") MultipartFile file) {
    return courses.storeTopicImage(id, topicId, file);
  }

  @GetMapping("/api/admin/courses/{id}/topics/{topicId}/image")
  public StreamingResponseBody topicImageFile(@PathVariable UUID id, @PathVariable UUID topicId, jakarta.servlet.http.HttpServletResponse response) {
    var topic = courses.requireTopicImage(id, topicId, false);
    response.setContentType(topic.getImageContentType());
    return output -> {
      try (var input = storage.get(topic.getImageKey())) {
        input.transferTo(output);
      }
    };
  }

  @PostMapping(value = "/api/admin/courses/{id}/media", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public CourseView media(@PathVariable UUID id, @RequestParam("file") MultipartFile file) {
    return courses.storeMedia(id, file);
  }

  @GetMapping("/api/admin/courses/{id}/cover")
  public StreamingResponseBody coverFile(@PathVariable UUID id, jakarta.servlet.http.HttpServletResponse response) {
    Course course = courses.requireCover(id);
    response.setContentType(course.getCoverContentType());
    return output -> {
      try (var input = storage.get(course.getCoverKey())) {
        input.transferTo(output);
      }
    };
  }
}
