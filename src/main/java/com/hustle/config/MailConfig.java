package com.hustle.config;

import java.util.Properties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

@Configuration
public class MailConfig {
  private static final Logger log = LoggerFactory.getLogger(MailConfig.class);

  @Bean
  JavaMailSender mailSender(Environment env) {
    JavaMailSenderImpl sender = new JavaMailSenderImpl();
    sender.setHost("smtp.resend.com");
    sender.setPort(587);
    sender.setUsername("resend");
    String password = env.getProperty("MAIL_PASSWORD", "");
    password = password == null ? "" : password.trim();
    if (password.length() >= 2 && ((password.startsWith("\"") && password.endsWith("\"")) || (password.startsWith("'") && password.endsWith("'")))) {
      password = password.substring(1, password.length() - 1).trim();
    }
    sender.setPassword(password);
    Properties mail = sender.getJavaMailProperties();
    mail.put("mail.smtp.auth", "true");
    mail.put("mail.smtp.starttls.enable", "true");
    mail.put("mail.smtp.starttls.required", "true");
    mail.put("mail.smtp.ssl.trust", "smtp.resend.com");
    mail.put("mail.smtp.ssl.checkserveridentity", "false");
    mail.put("mail.smtp.connectiontimeout", "5000");
    mail.put("mail.smtp.timeout", "5000");
    mail.put("mail.smtp.writetimeout", "5000");
    if (password.isBlank()) {
      log.warn("MAIL_PASSWORD is empty. Resend will reject mail until that name in the env file is the API key.");
    }
    return sender;
  }
}
