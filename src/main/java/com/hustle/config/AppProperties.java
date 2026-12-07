package com.hustle.config;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class AppProperties {
  private String jwtSecret;
  private long jwtHours = 12;
  private String publicUrl = "https://www.hustleispractical.com";
  private boolean exposeVerificationLink = true;
  private String companyName = "Hustle Is Practical";
  private String companyCity = "Windhoek";
  private String supportEmail = "info@hustleispractical.com";
  private String notifyEmail = "mafuroeugen07@gmail.com";
  private String mailFrom = "Hustle Is Practical <hello@notifications.hustleispractical.com>";
  private String adminEmail = "joel@wayaspot.com";
  private String adminPassword = "Admin@123";
  private String adminName = "Joel";
  private List<String> corsOrigins = new ArrayList<>();
  private Minio minio = new Minio();
  private Sms sms = new Sms();

  public String getJwtSecret() { return jwtSecret; }
  public void setJwtSecret(String jwtSecret) { this.jwtSecret = jwtSecret; }
  public long getJwtHours() { return jwtHours; }
  public void setJwtHours(long jwtHours) { this.jwtHours = jwtHours; }
  public String getPublicUrl() { return publicUrl; }
  public void setPublicUrl(String publicUrl) { this.publicUrl = publicUrl; }
  public boolean isExposeVerificationLink() { return exposeVerificationLink; }
  public void setExposeVerificationLink(boolean exposeVerificationLink) { this.exposeVerificationLink = exposeVerificationLink; }
  public String getCompanyName() { return companyName; }
  public void setCompanyName(String companyName) { this.companyName = companyName; }
  public String getCompanyCity() { return companyCity; }
  public void setCompanyCity(String companyCity) { this.companyCity = companyCity; }
  public String getSupportEmail() { return supportEmail; }
  public void setSupportEmail(String supportEmail) { this.supportEmail = supportEmail; }
  public String getNotifyEmail() { return notifyEmail; }
  public void setNotifyEmail(String notifyEmail) { this.notifyEmail = notifyEmail; }
  public String getMailFrom() { return mailFrom; }
  public void setMailFrom(String mailFrom) { this.mailFrom = mailFrom; }
  public String getAdminEmail() { return adminEmail; }
  public void setAdminEmail(String adminEmail) { this.adminEmail = adminEmail; }
  public String getAdminPassword() { return adminPassword; }
  public void setAdminPassword(String adminPassword) { this.adminPassword = adminPassword; }
  public String getAdminName() { return adminName; }
  public void setAdminName(String adminName) { this.adminName = adminName; }
  public List<String> getCorsOrigins() { return corsOrigins; }
  public void setCorsOrigins(List<String> corsOrigins) { this.corsOrigins = corsOrigins; }
  public Minio getMinio() { return minio; }
  public void setMinio(Minio minio) { this.minio = minio; }
  public Sms getSms() { return sms; }
  public void setSms(Sms sms) { this.sms = sms; }

  public static class Minio {
    private String endpoint = "http://my-first-project-minio-4c653c-179-67-233-188.sslip.io";
    private String publicEndpoint = "http://my-first-project-minio-4c653c-179-67-233-188.sslip.io";
    private String accessKey = "ioHFUD5UFjvDah1tkVKL";
    private String secretKey = "1soiO7ruhNohapByDcD734YgBhkYDBLYavG7EwTD";
    private String bucket = "hustle";

    public String getEndpoint() { return endpoint; }
    public void setEndpoint(String endpoint) { this.endpoint = endpoint; }
    public String getPublicEndpoint() { return publicEndpoint; }
    public void setPublicEndpoint(String publicEndpoint) { this.publicEndpoint = publicEndpoint; }
    public String getAccessKey() { return accessKey; }
    public void setAccessKey(String accessKey) { this.accessKey = accessKey; }
    public String getSecretKey() { return secretKey; }
    public void setSecretKey(String secretKey) { this.secretKey = secretKey; }
    public String getBucket() { return bucket; }
    public void setBucket(String bucket) { this.bucket = bucket; }
  }

  public static class Sms {
    private String baseUrl = "https://rest.smsportal.com";
    private String clientId = "11a767be-47db-4889-b866-01e2986e1bf2";
    private String apiSecret = "b54b116a-5699-4cad-8928-ee5eb2a26904";
    private String senderId = "Hustle";
    private boolean testMode = true;
    private String campaign = "Hustle Signals";

    public boolean configured() {
      return clientId != null && !clientId.isBlank() && apiSecret != null && !apiSecret.isBlank();
    }

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public String getClientId() { return clientId; }
    public void setClientId(String clientId) { this.clientId = clientId; }
    public String getApiSecret() { return apiSecret; }
    public void setApiSecret(String apiSecret) { this.apiSecret = apiSecret; }
    public String getSenderId() { return senderId; }
    public void setSenderId(String senderId) { this.senderId = senderId; }
    public boolean isTestMode() { return testMode; }
    public void setTestMode(boolean testMode) { this.testMode = testMode; }
    public String getCampaign() { return campaign; }
    public void setCampaign(String campaign) { this.campaign = campaign; }
  }
}
