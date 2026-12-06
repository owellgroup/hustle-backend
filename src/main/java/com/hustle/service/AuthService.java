package com.hustle.service;

import com.hustle.config.AppProperties;
import com.hustle.exception.ApiException;
import com.hustle.model.Role;
import com.hustle.model.UserAccount;
import com.hustle.repository.UserAccountRepository;
import com.hustle.security.JwtService;
import com.hustle.util.PhoneNumbers;
import com.hustle.web.dto.ApiDtos.AdminWrite;
import com.hustle.web.dto.ApiDtos.AuthResponse;
import com.hustle.web.dto.ApiDtos.LoginWrite;
import com.hustle.web.dto.ApiDtos.MessageResult;
import com.hustle.web.dto.ApiDtos.PasswordWrite;
import com.hustle.web.dto.ApiDtos.ProfileWrite;
import com.hustle.web.dto.ApiDtos.RegisterResult;
import com.hustle.web.dto.ApiDtos.RegisterWrite;
import com.hustle.web.dto.ApiDtos.UserView;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
  private final UserAccountRepository users;
  private final PasswordEncoder passwords;
  private final JwtService jwt;
  private final MailService mail;
  private final AppProperties props;
  private final SecureRandom random = new SecureRandom();

  public AuthService(UserAccountRepository users, PasswordEncoder passwords, JwtService jwt, MailService mail, AppProperties props) {
    this.users = users;
    this.passwords = passwords;
    this.jwt = jwt;
    this.mail = mail;
    this.props = props;
  }

  @Transactional
  public RegisterResult register(RegisterWrite write) {
    String email = write.email().trim().toLowerCase();
    if (users.existsByEmailIgnoreCase(email)) {
      throw new ApiException(HttpStatus.CONFLICT, "That email is already registered");
    }
    UserAccount user = new UserAccount();
    user.setFirstName(write.firstName().trim());
    user.setLastName(write.lastName().trim());
    user.setEmail(email);
    user.setPhone(PhoneNumbers.toMsisdn(write.phone()));
    user.setPasswordHash(passwords.encode(write.password()));
    user.setRole(Role.USER);
    user.setEmailVerified(false);
    stampVerification(user);
    users.save(user);
    boolean sent = mail.sendVerification(user.getEmail(), user.getFirstName(), link(user));
    String message = sent
        ? "Account created. Open the email, confirm your address, then sign in."
        : "Account created, but the confirmation email could not be sent.";
    return new RegisterResult(message, sent, null);
  }

  @Transactional
  public UserView createAdmin(AdminWrite write) {
    String email = write.email().trim().toLowerCase();
    if (users.existsByEmailIgnoreCase(email)) {
      throw new ApiException(HttpStatus.CONFLICT, "That email is already registered");
    }
    UserAccount user = new UserAccount();
    user.setFirstName(write.firstName().trim());
    user.setLastName(write.lastName().trim());
    user.setEmail(email);
    user.setPhone(PhoneNumbers.toMsisdn(write.phone()));
    user.setPasswordHash(passwords.encode(write.password()));
    user.setRole(Role.ADMIN);
    user.setEmailVerified(true);
    users.save(user);
    return toView(user);
  }

  @Transactional
  public MessageResult verify(String token) {
    if (token == null || token.isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "The verification link is missing a token");
    }
    UserAccount user = users.findByVerificationToken(token.trim())
        .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "This link is invalid or has already been used"));
    if (user.isEmailVerified()) {
      return new MessageResult("Email confirmed. You can sign in.");
    }
    if (user.getVerificationExpiresAt() != null && user.getVerificationExpiresAt().isBefore(Instant.now())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "This link has expired. Request a new one.");
    }
    user.setEmailVerified(true);
    return new MessageResult("Email confirmed. You can sign in.");
  }

  @Transactional
  public MessageResult resend(String email) {
    users.findByEmailIgnoreCase(email.trim().toLowerCase()).ifPresent(user -> {
      if (!user.isEmailVerified()) {
        stampVerification(user);
        mail.sendVerification(user.getEmail(), user.getFirstName(), link(user));
      }
    });
    return new MessageResult("If that account is waiting for confirmation, a new email is on the way.");
  }

  @Transactional(readOnly = true)
  public AuthResponse login(LoginWrite write) {
    UserAccount user = users.findByEmailIgnoreCase(write.email().trim().toLowerCase())
        .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Email or password is wrong"));
    if (!passwords.matches(write.password(), user.getPasswordHash())) {
      throw new ApiException(HttpStatus.UNAUTHORIZED, "Email or password is wrong");
    }
    if (!user.isEmailVerified()) {
      throw new ApiException(HttpStatus.FORBIDDEN, "Confirm your email before signing in");
    }
    return new AuthResponse(jwt.issue(user), toView(user));
  }

  @Transactional(readOnly = true)
  public UserView me(UserAccount user) {
    return toView(user);
  }

  @Transactional
  public UserView updateProfile(UserAccount user, ProfileWrite write) {
    user.setFirstName(write.firstName().trim());
    user.setLastName(write.lastName().trim());
    user.setPhone(PhoneNumbers.toMsisdn(write.phone()));
    return toView(user);
  }

  @Transactional
  public MessageResult changePassword(UserAccount user, PasswordWrite write) {
    if (!passwords.matches(write.currentPassword(), user.getPasswordHash())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "The current password is wrong");
    }
    user.setPasswordHash(passwords.encode(write.newPassword()));
    return new MessageResult("Password updated");
  }

  @Transactional(readOnly = true)
  public UserAccount requireUser(java.util.UUID id) {
    return users.findById(id).orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "This account no longer exists"));
  }

  public UserView toView(UserAccount user) {
    return new UserView(
        user.getId(), user.getFirstName(), user.getLastName(), user.getEmail(), user.getPhone(),
        user.getRole().name(), user.isEmailVerified(), user.getCreatedAt());
  }

  private void stampVerification(UserAccount user) {
    byte[] bytes = new byte[32];
    random.nextBytes(bytes);
    user.setVerificationToken(HexFormat.of().formatHex(bytes));
    user.setVerificationExpiresAt(Instant.now().plus(24, ChronoUnit.HOURS));
  }

  private String link(UserAccount user) {
    String base = props.getPublicUrl().endsWith("/") ? props.getPublicUrl().substring(0, props.getPublicUrl().length() - 1) : props.getPublicUrl();
    return base + "/verify?token=" + user.getVerificationToken();
  }
}
