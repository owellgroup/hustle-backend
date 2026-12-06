package com.hustle.security;

import com.hustle.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class CurrentUser {
  private CurrentUser() {}

  public static AppPrincipal require() {
    Authentication auth = SecurityContextHolder.getContext().getAuthentication();
    if (auth == null || !(auth.getPrincipal() instanceof AppPrincipal principal)) {
      throw new ApiException(HttpStatus.UNAUTHORIZED, "Sign in required");
    }
    return principal;
  }
}
