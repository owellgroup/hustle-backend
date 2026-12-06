package com.hustle.web.dto;

import com.hustle.model.CryptoType;
import com.hustle.model.ProofStatus;
import com.hustle.model.RequestSource;
import com.hustle.model.RequestStatus;
import com.hustle.model.SignalSide;
import com.hustle.model.SmsAudience;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class ApiDtos {
  private ApiDtos() {}

  public record AdminWrite(
      @NotBlank @Size(max = 80) String firstName,
      @NotBlank @Size(max = 80) String lastName,
      @NotBlank @Email @Size(max = 180) String email,
      @NotBlank @Size(max = 30) String phone,
      @NotBlank @Size(min = 8, max = 80) String password) {}

  public record RegisterWrite(
      @NotBlank @Size(max = 80) String firstName,
      @NotBlank @Size(max = 80) String lastName,
      @NotBlank @Email @Size(max = 180) String email,
      @NotBlank @Size(max = 30) String phone,
      @NotBlank @Size(min = 8, max = 80) String password) {}

  public record LoginWrite(
      @NotBlank @Email String email,
      @NotBlank String password) {}

  public record ResendWrite(@NotBlank @Email String email) {}

  public record PasswordWrite(
      @NotBlank String currentPassword,
      @NotBlank @Size(min = 8, max = 80) String newPassword) {}

  public record ProfileWrite(
      @NotBlank @Size(max = 80) String firstName,
      @NotBlank @Size(max = 80) String lastName,
      @NotBlank @Size(max = 30) String phone) {}

  public record UserView(UUID id, String firstName, String lastName, String email, String phone, String role, boolean emailVerified, Instant createdAt) {}

  public record AuthResponse(String token, UserView user) {}

  public record RegisterResult(String message, boolean emailSent, String verificationUrl) {}

  public record MessageResult(String message) {}

  public record TopicWrite(
      UUID id,
      @NotBlank @Size(max = 180) String title,
      @NotBlank @Size(max = 8000) String body,
      Integer position) {}

  public record CourseWrite(
      @NotBlank @Size(max = 160) String title,
      @NotBlank @Size(max = 320) String summary,
      @NotBlank @Size(max = 6000) String description,
      @Size(max = 8000) String details,
      boolean free,
      BigDecimal priceNad,
      boolean published,
      List<TopicWrite> topics) {}

  public record TopicView(UUID id, String title, String body, int position, boolean hasImage, boolean completed) {}

  public record CourseView(
      UUID id,
      String title,
      String summary,
      String description,
      String details,
      boolean free,
      BigDecimal priceNad,
      boolean published,
      boolean hasCover,
      boolean hasMedia,
      String mediaKind,
      String access,
      List<TopicView> topics,
      Instant createdAt,
      int progressPercent) {}

  public record ProgressWrite(boolean completed) {}

  public record MediaLink(String url, String kind, String contentType) {}

  public record DecisionWrite(
      @NotNull ProofStatus status,
      @Size(max = 1000) String reviewNote,
      LocalDate accessUntil) {}

  public record ProofView(
      UUID id,
      UUID userId,
      String userName,
      String userEmail,
      String purpose,
      UUID courseId,
      String courseTitle,
      String fileName,
      String contentType,
      String note,
      String status,
      String reviewNote,
      Instant createdAt,
      Instant reviewedAt,
      Instant accessUntil) {}

  public record SignalWrite(
      @NotBlank @Size(max = 20) String pair,
      @NotNull SignalSide side,
      @NotBlank @Size(max = 40) String entryPrice,
      @NotBlank @Size(max = 40) String stopLoss,
      @NotBlank @Size(max = 40) String takeProfit,
      @NotBlank @Size(max = 20) String timeframe,
      @Size(max = 240) String note,
      boolean sendSms,
      Boolean testMode) {}

  public record SignalView(
      UUID id,
      String pair,
      String side,
      String entryPrice,
      String stopLoss,
      String takeProfit,
      String timeframe,
      String note,
      boolean smsSent,
      Instant createdAt) {}

  public record SignalPostResult(SignalView signal, String smsNote, int sent, int failed) {}

  public record SignalAccessView(boolean active, String status, Instant until, BigDecimal priceNad, int accessDays, String instructions) {}

  public record SmsWrite(
      @NotBlank @Size(max = 640) String message,
      @NotNull SmsAudience audience,
      @Size(max = 30) String phone,
      Boolean testMode) {}

  public record SmsResult(String message, int sent, int failed, boolean testMode) {}

  public record SmsLogView(UUID id, String phone, String userEmail, String body, String state, Long providerEventId, String detail, Instant createdAt) {}

  public record BalanceView(boolean configured, boolean testMode, String balance, String detail) {}

  public record CryptoWrite(
      @NotBlank @Size(max = 160) String fullName,
      @NotBlank @Email @Size(max = 180) String email,
      @NotBlank @Size(max = 30) String phone,
      @NotNull CryptoType requestType,
      @NotBlank @Size(max = 40) String fromAsset,
      @NotBlank @Size(max = 40) String toAsset,
      @NotBlank @Size(max = 60) String amount,
      @Size(max = 2000) String note) {}

  public record CryptoView(
      UUID id,
      String fullName,
      String email,
      String phone,
      String requestType,
      String fromAsset,
      String toAsset,
      String amount,
      String note,
      String status,
      RequestSource source,
      boolean emailDelivered,
      Instant createdAt) {}

  public record CryptoStatusWrite(@NotNull RequestStatus status) {}

  public record CryptoResult(CryptoView request, boolean emailDelivered, String message) {}

  public record DeskView(
      String companyName,
      String city,
      String supportEmail,
      String supportPhone,
      BigDecimal signalPriceNad,
      int signalAccessDays,
      String coursePaymentInstructions,
      String signalPaymentInstructions) {}

  public record DeskWrite(
      @NotBlank @Size(max = 80) String companyName,
      @NotBlank @Size(max = 80) String city,
      @NotBlank @Email @Size(max = 180) String supportEmail,
      @NotBlank @Size(max = 40) String supportPhone,
      @NotNull BigDecimal signalPriceNad,
      int signalAccessDays,
      @NotBlank @Size(max = 4000) String coursePaymentInstructions,
      @NotBlank @Size(max = 4000) String signalPaymentInstructions) {}

  public record DashboardView(
      long users,
      long pendingProofs,
      long activeSignalMembers,
      long openCrypto,
      long courses,
      long signals,
      boolean smsConfigured,
      boolean smsTestMode) {}

  public record CopyWrite(
      @NotNull UUID userId,
      @NotBlank @Size(max = 40) String platform,
      @NotBlank @Size(max = 40) String accountNumber,
      @NotBlank @Size(max = 80) String loginPassword,
      @Size(max = 80) String server,
      @Size(max = 500) String note) {}

  public record CopyView(
      UUID id,
      UUID userId,
      String clientName,
      String email,
      String platform,
      String accountNumber,
      String loginPassword,
      String server,
      String note,
      Instant createdAt) {}
}
