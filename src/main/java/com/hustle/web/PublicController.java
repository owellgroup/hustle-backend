package com.hustle.web;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hustle.exception.ApiException;
import com.hustle.model.Course;
import com.hustle.model.RequestSource;
import com.hustle.service.CourseService;
import com.hustle.service.CryptoService;
import com.hustle.service.DeskService;
import com.hustle.service.StorageService;
import com.hustle.web.dto.ApiDtos.CourseView;
import com.hustle.web.dto.ApiDtos.CryptoResult;
import com.hustle.web.dto.ApiDtos.CryptoWrite;
import com.hustle.web.dto.ApiDtos.DeskView;
import jakarta.validation.Valid;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

@RestController
public class PublicController {
  private final DeskService desk;
  private final CourseService courses;
  private final CryptoService crypto;
  private final StorageService storage;
  private final ObjectMapper json;
  private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
  private List<Map<String, Object>> calendarCache;
  private Instant calendarAt;

  public PublicController(DeskService desk, CourseService courses, CryptoService crypto, StorageService storage, ObjectMapper json) {
    this.desk = desk;
    this.courses = courses;
    this.crypto = crypto;
    this.storage = storage;
    this.json = json;
  }

  @GetMapping("/api/public/calendar")
  public synchronized List<Map<String, Object>> calendar() {
    if (calendarCache != null && calendarAt != null && calendarAt.plus(Duration.ofMinutes(10)).isAfter(Instant.now())) {
      return calendarCache;
    }
    try {
      HttpRequest request = HttpRequest.newBuilder(URI.create("https://nfs.faireconomy.media/ff_calendar_thisweek.json"))
          .timeout(Duration.ofSeconds(12))
          .header("Accept", "application/json")
          .header("User-Agent", "HustleIsPractical/1.0")
          .GET()
          .build();
      HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
      if (response.statusCode() == 429) {
        throw new ApiException(HttpStatus.BAD_GATEWAY, "The calendar is busy. Refresh in a minute.");
      }
      if (response.statusCode() != 200) {
        throw new ApiException(HttpStatus.BAD_GATEWAY, "The calendar feed did not load.");
      }
      calendarCache = json.readValue(response.body(), new TypeReference<>() {});
      calendarAt = Instant.now();
      return calendarCache;
    } catch (ApiException ex) {
      throw ex;
    } catch (Exception ex) {
      throw new ApiException(HttpStatus.BAD_GATEWAY, "The calendar feed did not load.");
    }
  }

  @GetMapping("/")
  public Map<String, String> root() {
    return Map.of("name", "Hustle Is Practical", "status", "ok");
  }

  @GetMapping("/api/public/health")
  public Map<String, String> health() {
    return Map.of("status", "ok");
  }

  @GetMapping("/api/public/desk")
  public DeskView desk() {
    return desk.view();
  }

  @GetMapping("/api/public/courses")
  public List<CourseView> courses() {
    return courses.published(null);
  }

  @GetMapping("/api/public/courses/{id}")
  public CourseView course(@PathVariable UUID id) {
    return courses.publishedOne(id, null);
  }

  @GetMapping("/api/public/courses/{courseId}/topics/{topicId}/image")
  public StreamingResponseBody topicImage(@PathVariable UUID courseId, @PathVariable UUID topicId, jakarta.servlet.http.HttpServletResponse response) {
    var topic = courses.requireTopicImage(courseId, topicId, true);
    response.setContentType(topic.getImageContentType());
    response.setHeader("Cache-Control", "public, max-age=300");
    return output -> {
      try (var input = storage.get(topic.getImageKey())) {
        input.transferTo(output);
      }
    };
  }

  @GetMapping("/api/public/courses/{id}/cover")
  public StreamingResponseBody cover(@PathVariable UUID id, jakarta.servlet.http.HttpServletResponse response) {
    Course course = courses.requirePublishedCover(id);
    response.setContentType(course.getCoverContentType());
    response.setHeader("Cache-Control", "public, max-age=300");
    return output -> {
      try (var input = storage.get(course.getCoverKey())) {
        input.transferTo(output);
      }
    };
  }

  @PostMapping("/api/public/crypto")
  public CryptoResult crypto(@Valid @RequestBody CryptoWrite write) {
    return crypto.submit(null, write, RequestSource.WEBSITE);
  }
}
