package com.hustle.web;

import com.hustle.service.AuthService;
import com.hustle.web.dto.ApiDtos.AuthResponse;
import com.hustle.web.dto.ApiDtos.LoginWrite;
import com.hustle.web.dto.ApiDtos.MessageResult;
import com.hustle.web.dto.ApiDtos.RegisterResult;
import com.hustle.web.dto.ApiDtos.RegisterWrite;
import com.hustle.web.dto.ApiDtos.ResendWrite;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthController {
  private final AuthService auth;

  public AuthController(AuthService auth) {
    this.auth = auth;
  }

  @PostMapping("/api/auth/register")
  public RegisterResult register(@Valid @RequestBody RegisterWrite write) {
    return auth.register(write);
  }

  @PostMapping("/api/auth/login")
  public AuthResponse login(@Valid @RequestBody LoginWrite write) {
    return auth.login(write);
  }

  @GetMapping("/api/auth/verify")
  public MessageResult verify(@RequestParam String token) {
    return auth.verify(token);
  }

  @PostMapping("/api/auth/resend")
  public MessageResult resend(@Valid @RequestBody ResendWrite write) {
    return auth.resend(write.email());
  }
}
