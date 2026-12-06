package com.hustle.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.hustle.config.AppProperties;
import com.hustle.exception.ApiException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class SmsPortalClient {
  private final AppProperties.Sms sms;
  private final ObjectMapper mapper;
  private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
  private String token;
  private String schema = "Bearer";
  private Instant tokenUntil = Instant.EPOCH;

  public SmsPortalClient(AppProperties props, ObjectMapper mapper) {
    this.sms = props.getSms();
    this.mapper = mapper;
  }

  public boolean configured() {
    return sms.configured();
  }

  public boolean defaultTestMode() {
    return sms.isTestMode();
  }

  public String balance() {
    requireConfigured();
    HttpResponse<String> response = call("GET", "/v3/Balance", null);
    if (response.statusCode() >= 400) {
      throw new ApiException(HttpStatus.BAD_GATEWAY, "SMSPortal balance failed: " + clip(response.body()));
    }
    try {
      JsonNode node = mapper.readTree(response.body());
      if (node.hasNonNull("balance")) return node.get("balance").asText();
      if (node.hasNonNull("remainingBalance")) return node.get("remainingBalance").asText();
      return clip(response.body());
    } catch (Exception ex) {
      return clip(response.body());
    }
  }

  public SendOutcome send(List<Outbound> messages, boolean testMode, String campaign) {
    requireConfigured();
    if (messages.isEmpty()) {
      return new SendOutcome(true, null, "No recipients", Map.of());
    }
    if (messages.size() > 500) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "SMSPortal accepts at most 500 messages per request");
    }
    ObjectNode root = mapper.createObjectNode();
    ObjectNode options = root.putObject("sendOptions");
    String sender = sms.getSenderId() == null ? "" : sms.getSenderId().trim();
    if (!sender.isBlank()) {
      options.put("senderId", sender.length() > 11 ? sender.substring(0, 11) : sender);
    }
    options.put("campaignName", campaign == null || campaign.isBlank() ? sms.getCampaign() : campaign);
    options.put("testMode", testMode);
    options.put("checkOptOuts", true);
    options.put("allowContentTrimming", true);
    ArrayNode batch = root.putArray("messages");
    for (Outbound message : messages) {
      ObjectNode item = batch.addObject();
      item.put("content", message.content());
      item.put("destination", message.destination());
      if (message.customerId() != null) item.put("customerId", message.customerId());
    }
    HttpResponse<String> response = call("POST", "/v3/BulkMessages", root.toString());
    return parse(response);
  }

  private SendOutcome parse(HttpResponse<String> response) {
    String raw = response.body() == null ? "" : response.body();
    if (response.statusCode() == 401) {
      tokenUntil = Instant.EPOCH;
      throw new ApiException(HttpStatus.BAD_GATEWAY, "SMSPortal rejected the API credentials");
    }
    if (response.statusCode() >= 400) {
      return new SendOutcome(false, null, "HTTP " + response.statusCode() + " " + clip(raw), Map.of());
    }
    try {
      JsonNode root = mapper.readTree(raw);
      JsonNode errors = root.path("errors");
      if (errors.isArray() && !errors.isEmpty()) {
        return new SendOutcome(false, null, clip(errors.toString()), Map.of());
      }
      JsonNode send = root.path("sendResponse");
      Long eventId = send.path("eventId").isNumber() ? send.path("eventId").asLong() : null;
      Map<String, String> faults = new HashMap<>();
      for (JsonNode fault : send.path("errorReport").path("faults")) {
        String reason = fault.path("errorMessage").asText(fault.path("status").asText("Rejected"));
        putFault(faults, fault.path("rawDestination").asText(null), reason);
        putFault(faults, fault.path("scrubbedDestination").asText(null), reason);
      }
      String detail = "accepted " + send.path("messages").asInt(0) + ", parts " + send.path("parts").asInt(0);
      if (send.hasNonNull("cost")) detail += ", cost " + send.get("cost").asText();
      return new SendOutcome(true, eventId, detail, faults);
    } catch (Exception ex) {
      return new SendOutcome(true, null, clip(raw), Map.of());
    }
  }

  private void putFault(Map<String, String> faults, String destination, String reason) {
    if (destination != null && !destination.isBlank()) faults.put(destination, reason);
  }

  private HttpResponse<String> call(String method, String path, String body) {
    try {
      String current = token();
      String scheme = schema == null || schema.isBlank() ? "Bearer" : schema;
      String auth = scheme + " " + current;
      HttpRequest.Builder builder = HttpRequest.newBuilder()
          .uri(URI.create(trimBase() + path))
          .timeout(Duration.ofSeconds(30))
          .header("Authorization", auth)
          .header("Accept", "application/json");
      if ("POST".equals(method)) {
        builder.header("Content-Type", "application/json");
        builder.POST(HttpRequest.BodyPublishers.ofString(body == null ? "{}" : body));
      } else {
        builder.GET();
      }
      return http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
    } catch (ApiException ex) {
      throw ex;
    } catch (Exception ex) {
      throw new ApiException(HttpStatus.BAD_GATEWAY, "Could not reach SMSPortal");
    }
  }

  private synchronized String token() {
    if (token != null && Instant.now().isBefore(tokenUntil)) return token;
    String basic = Base64.getEncoder().encodeToString((sms.getClientId().trim() + ":" + sms.getApiSecret().trim()).getBytes());
    try {
      HttpRequest request = HttpRequest.newBuilder()
          .uri(URI.create(trimBase() + "/Authentication"))
          .timeout(Duration.ofSeconds(20))
          .header("Authorization", "Basic " + basic)
          .header("Accept", "application/json")
          .GET()
          .build();
      HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
      if (response.statusCode() == 401) {
        throw new ApiException(HttpStatus.BAD_GATEWAY, "SMSPortal credentials were rejected");
      }
      if (response.statusCode() >= 400) {
        throw new ApiException(HttpStatus.BAD_GATEWAY, "SMSPortal authentication failed");
      }
      JsonNode node = mapper.readTree(response.body());
      token = node.path("token").asText(null);
      if (token == null || token.isBlank()) {
        throw new ApiException(HttpStatus.BAD_GATEWAY, "SMSPortal did not return a token");
      }
      String returnedSchema = node.path("schema").asText("Bearer");
      schema = returnedSchema == null || returnedSchema.isBlank() ? "Bearer" : returnedSchema;
      int minutes = node.path("expiresInMinutes").asInt(24 * 60);
      tokenUntil = Instant.now().plusSeconds(Math.max(5, (minutes - 10L) * 60));
      return token;
    } catch (ApiException ex) {
      throw ex;
    } catch (Exception ex) {
      throw new ApiException(HttpStatus.BAD_GATEWAY, "Could not authenticate with SMSPortal");
    }
  }

  private void requireConfigured() {
    if (!sms.configured()) {
      throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Set SMS_CLIENT_ID and SMS_API_SECRET from the SMSPortal control panel");
    }
  }

  private String trimBase() {
    String base = sms.getBaseUrl() == null ? "https://rest.smsportal.com" : sms.getBaseUrl().trim();
    return base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
  }

  private String clip(String value) {
    if (value == null) return "";
    String flat = value.replaceAll("\\s+", " ").trim();
    return flat.length() > 400 ? flat.substring(0, 400) : flat;
  }

  public record Outbound(String destination, String content, String customerId) {}

  public record SendOutcome(boolean ok, Long eventId, String detail, Map<String, String> faultsByDestination) {}
}
