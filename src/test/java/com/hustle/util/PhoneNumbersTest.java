package com.hustle.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.hustle.exception.ApiException;
import org.junit.jupiter.api.Test;

class PhoneNumbersTest {
  @Test
  void namibianLocalBecomesCountryCode() {
    assertEquals("264812345678", PhoneNumbers.toMsisdn("081 234 5678"));
  }

  @Test
  void internationalFormIsKept() {
    assertEquals("264812345678", PhoneNumbers.toMsisdn("+264 81 234 5678"));
  }

  @Test
  void shortNumberIsRejected() {
    assertThrows(ApiException.class, () -> PhoneNumbers.toMsisdn("12345"));
  }
}
