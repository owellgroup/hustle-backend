package com.hustle.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "desk_settings")
public class DeskSetting {
  @Id
  private Long id = 1L;

  @Column(nullable = false, length = 80)
  private String companyName = "Hustle Is Practical";

  @Column(nullable = false, length = 80)
  private String city = "Windhoek";

  @Column(nullable = false, length = 180)
  private String supportEmail = "info@hustleispractical.com";

  @Column(nullable = false, length = 40)
  private String supportPhone = "+264 81 894 2229";

  @Column(nullable = false, precision = 12, scale = 2)
  private BigDecimal signalPriceNad = new BigDecimal("250.00");

  @Column(nullable = false)
  private int signalAccessDays = 30;

  @Column(nullable = false, length = 4000)
  private String coursePaymentInstructions = "Pay the course fee and use your email as the reference. Upload the receipt in the portal. The desk checks it before the lesson opens.";

  @Column(nullable = false, length = 4000)
  private String signalPaymentInstructions = "Signal access is billed per period. Pay the amount shown, then upload a photo or PDF of the receipt. SMS starts after approval.";

  public Long getId() { return id; }
  public void setId(Long id) { this.id = id; }
  public String getCompanyName() { return companyName; }
  public void setCompanyName(String companyName) { this.companyName = companyName; }
  public String getCity() { return city; }
  public void setCity(String city) { this.city = city; }
  public String getSupportEmail() { return supportEmail; }
  public void setSupportEmail(String supportEmail) { this.supportEmail = supportEmail; }
  public String getSupportPhone() { return supportPhone; }
  public void setSupportPhone(String supportPhone) { this.supportPhone = supportPhone; }
  public BigDecimal getSignalPriceNad() { return signalPriceNad; }
  public void setSignalPriceNad(BigDecimal signalPriceNad) { this.signalPriceNad = signalPriceNad; }
  public int getSignalAccessDays() { return signalAccessDays; }
  public void setSignalAccessDays(int signalAccessDays) { this.signalAccessDays = signalAccessDays; }
  public String getCoursePaymentInstructions() { return coursePaymentInstructions; }
  public void setCoursePaymentInstructions(String coursePaymentInstructions) { this.coursePaymentInstructions = coursePaymentInstructions; }
  public String getSignalPaymentInstructions() { return signalPaymentInstructions; }
  public void setSignalPaymentInstructions(String signalPaymentInstructions) { this.signalPaymentInstructions = signalPaymentInstructions; }
}
