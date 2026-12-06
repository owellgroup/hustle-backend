package com.hustle.config;

import com.hustle.model.DeskSetting;
import com.hustle.model.Role;
import com.hustle.model.UserAccount;
import com.hustle.repository.DeskSettingRepository;
import com.hustle.repository.UserAccountRepository;
import com.hustle.util.PhoneNumbers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(100)
public class DataSeeder implements ApplicationRunner {
  private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
  private final UserAccountRepository users;
  private final DeskSettingRepository settings;
  private final PasswordEncoder passwords;
  private final AppProperties props;

  public DataSeeder(UserAccountRepository users, DeskSettingRepository settings, PasswordEncoder passwords, AppProperties props) {
    this.users = users;
    this.settings = settings;
    this.passwords = passwords;
    this.props = props;
  }

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    if (props.getJwtSecret() != null && props.getJwtSecret().contains("dev-only")) {
      log.warn("JWT secret is still the development default. Set JWT_SECRET before this desk is public.");
    }
    if (settings.findById(1L).isEmpty()) {
      DeskSetting desk = new DeskSetting();
      desk.setId(1L);
      desk.setCompanyName(props.getCompanyName());
      desk.setCity(props.getCompanyCity());
      desk.setSupportEmail(props.getSupportEmail());
      desk.setSupportPhone("+264 81 894 2229");
      settings.save(desk);
    }
    String email = props.getAdminEmail().trim().toLowerCase();
    UserAccount admin = users.findByEmailIgnoreCase(email)
        .or(() -> users.findByEmailIgnoreCase("admin@hustle.na"))
        .orElseGet(UserAccount::new);
    String name = props.getAdminName() == null || props.getAdminName().isBlank() ? "Joel" : props.getAdminName().trim();
    int space = name.indexOf(' ');
    admin.setFirstName(space > 0 ? name.substring(0, space) : name);
    admin.setLastName(space > 0 ? name.substring(space + 1).trim() : "Admin");
    admin.setEmail(email);
    if (admin.getPhone() == null || admin.getPhone().isBlank()) {
      admin.setPhone(PhoneNumbers.toMsisdn("0810000000"));
    }
    if (admin.getPasswordHash() == null || !passwords.matches(props.getAdminPassword(), admin.getPasswordHash())) {
      admin.setPasswordHash(passwords.encode(props.getAdminPassword()));
    }
    admin.setRole(Role.SUPER_ADMIN);
    admin.setEmailVerified(true);
    users.save(admin);
    log.info("Admin account ready for {}", admin.getEmail());
    if (!props.getSms().configured()) {
      log.info("SMSPortal credentials are not set. Signals can be posted, and SMS will start once SMS_CLIENT_ID and SMS_API_SECRET are set.");
    } else if (props.getSms().isTestMode()) {
      log.info("SMSPortal is in test mode. Messages are accepted by the API and are not delivered to phones.");
    }
  }
}
