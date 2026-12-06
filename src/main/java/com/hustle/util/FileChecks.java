package com.hustle.util;

import com.hustle.exception.ApiException;
import com.hustle.model.MediaKind;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;

public final class FileChecks {
  private static final Set<String> IMAGES = Set.of("image/jpeg", "image/png", "image/webp");
  private static final Set<String> PROOFS = Set.of("image/jpeg", "image/png", "image/webp", "application/pdf");
  private static final Set<String> VIDEOS = Set.of("video/mp4", "video/webm");

  private FileChecks() {}

  public static String proof(MultipartFile file) {
    return checked(file, PROOFS, 15L * 1024 * 1024, "Upload a photo or PDF under 15 MB");
  }

  public static String cover(MultipartFile file) {
    return checked(file, IMAGES, 8L * 1024 * 1024, "Upload a JPG, PNG, or WebP cover under 8 MB");
  }

  public static Stored lesson(MultipartFile file) {
    if (file == null || file.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Choose a picture or a video");
    }
    String type = normalize(file.getContentType());
    boolean image = IMAGES.contains(type);
    boolean video = VIDEOS.contains(type);
    if (!image && !video) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Lesson media must be a JPG, PNG, WebP, MP4, or WebM");
    }
    long limit = image ? 8L * 1024 * 1024 : 200L * 1024 * 1024;
    if (file.getSize() > limit) {
      throw new ApiException(HttpStatus.BAD_REQUEST, image ? "That picture is over 8 MB" : "That video is over 200 MB");
    }
    sniff(file, type);
    return new Stored(type, image ? MediaKind.IMAGE : MediaKind.VIDEO, safeName(file.getOriginalFilename()));
  }

  public record Stored(String contentType, MediaKind kind, String fileName) {}

  private static String checked(MultipartFile file, Set<String> allowed, long limit, String message) {
    if (file == null || file.isEmpty()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, message);
    }
    String type = normalize(file.getContentType());
    if (!allowed.contains(type) || file.getSize() > limit) {
      throw new ApiException(HttpStatus.BAD_REQUEST, message);
    }
    sniff(file, type);
    return type;
  }

  private static void sniff(MultipartFile file, String type) {
    byte[] head = new byte[16];
    int read;
    try (InputStream in = file.getInputStream()) {
      read = in.read(head);
    } catch (IOException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Could not read that file");
    }
    if (read < 4) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "That file looks empty");
    }
    boolean ok = switch (type) {
      case "image/jpeg" -> (head[0] & 0xFF) == 0xFF && (head[1] & 0xFF) == 0xD8;
      case "image/png" -> (head[0] & 0xFF) == 0x89 && head[1] == 0x50;
      case "image/webp" -> read >= 12 && head[0] == 'R' && head[1] == 'I' && head[2] == 'F' && head[3] == 'F';
      case "application/pdf" -> head[0] == '%' && head[1] == 'P' && head[2] == 'D' && head[3] == 'F';
      case "video/mp4" -> read >= 8 && head[4] == 'f' && head[5] == 't' && head[6] == 'y' && head[7] == 'p';
      case "video/webm" -> head[0] == 0x1A && (head[1] & 0xFF) == 0x45;
      default -> false;
    };
    if (!ok) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "The file contents do not match its type");
    }
  }

  public static String safeName(String original) {
    String name = original == null ? "file" : original.replaceAll("[^A-Za-z0-9._-]", "_");
    if (name.isBlank()) name = "file";
    return name.length() > 180 ? name.substring(name.length() - 180) : name;
  }

  private static String normalize(String contentType) {
    if (contentType == null) return "";
    String type = contentType.toLowerCase(Locale.ROOT).split(";")[0].trim();
    return "image/jpg".equals(type) ? "image/jpeg" : type;
  }
}
