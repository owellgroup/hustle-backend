package com.hustle.web;

import java.io.InputStream;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

public final class FileResponses {
  private FileResponses() {}

  public static ResponseEntity<StreamingResponseBody> inline(InputStream input, String contentType, String filename) {
    String safe = filename == null ? "file" : filename.replace("\"", "");
    StreamingResponseBody body = output -> {
      try (input) {
        input.transferTo(output);
      }
    };
    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + safe + "\"")
        .contentType(MediaType.parseMediaType(contentType))
        .body(body);
  }
}
