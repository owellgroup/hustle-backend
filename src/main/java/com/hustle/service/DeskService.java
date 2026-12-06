package com.hustle.service;

import com.hustle.exception.ApiException;
import com.hustle.model.DeskSetting;
import com.hustle.repository.DeskSettingRepository;
import com.hustle.web.dto.ApiDtos.DeskView;
import com.hustle.web.dto.ApiDtos.DeskWrite;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeskService {
  private final DeskSettingRepository settings;

  public DeskService(DeskSettingRepository settings) {
    this.settings = settings;
  }

  @Transactional(readOnly = true)
  public DeskSetting get() {
    return settings.findById(1L).orElseThrow(() -> new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Desk settings are missing"));
  }

  @Transactional(readOnly = true)
  public DeskView view() {
    return toView(get());
  }

  @Transactional
  public DeskView update(DeskWrite write) {
    if (write.signalAccessDays() < 1 || write.signalAccessDays() > 365) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Signal access must be between 1 and 365 days");
    }
    if (write.signalPriceNad().signum() < 0) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "The signal price cannot be negative");
    }
    DeskSetting desk = get();
    desk.setCompanyName(write.companyName().trim());
    desk.setCity(write.city().trim());
    desk.setSupportEmail(write.supportEmail().trim().toLowerCase());
    desk.setSupportPhone(write.supportPhone().trim());
    desk.setSignalPriceNad(write.signalPriceNad());
    desk.setSignalAccessDays(write.signalAccessDays());
    desk.setCoursePaymentInstructions(write.coursePaymentInstructions().trim());
    desk.setSignalPaymentInstructions(write.signalPaymentInstructions().trim());
    return toView(desk);
  }

  public DeskView toView(DeskSetting desk) {
    return new DeskView(
        desk.getCompanyName(),
        desk.getCity(),
        desk.getSupportEmail(),
        desk.getSupportPhone(),
        desk.getSignalPriceNad(),
        desk.getSignalAccessDays(),
        desk.getCoursePaymentInstructions(),
        desk.getSignalPaymentInstructions());
  }
}
