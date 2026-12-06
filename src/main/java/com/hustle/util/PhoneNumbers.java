package com.hustle.util;

import com.hustle.exception.ApiException;
import org.springframework.http.HttpStatus;

public final class PhoneNumbers {
  private PhoneNumbers() {}

  public static String toMsisdn(String raw) {
    if (raw == null || raw.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "A mobile number is required");
    }
    String digits = raw.replaceAll("[^0-9]", "");
    if (digits.startsWith("00")) {
      digits = digits.substring(2);
    }
    if (digits.startsWith("0") && digits.length() == 10) {
      digits = "264" + digits.substring(1);
    } else if (digits.length() == 9 && !digits.startsWith("264")) {
      digits = "264" + digits;
    }
    if (digits.length() < 10 || digits.length() > 15) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Enter a valid mobile number, for example 081 000 0000");
    }
    return digits;
  }
}
