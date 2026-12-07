package com.hustle.service;

import com.hustle.config.AppProperties;
import com.hustle.model.CryptoRequest;
import com.hustle.model.PaymentProof;
import org.springframework.beans.factory.annotation.Value;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
public class MailService {
  private static final Logger log = LoggerFactory.getLogger(MailService.class);
  private final JavaMailSender mailSender;
  private final AppProperties props;
  private final String mailPassword;

  public MailService(JavaMailSender mailSender, AppProperties props, @Value("${MAIL_PASSWORD:}") String mailPassword) {
    this.mailSender = mailSender;
    this.props = props;
    this.mailPassword = mailPassword == null ? "" : mailPassword.trim();
  }

  public boolean sendVerification(String to, String name, String link) {
    String html = frame(
        "Confirm your email",
        "<p style=\"margin:0 0 16px;\">" + esc(name) + ",</p>"
            + "<p style=\"margin:0 0 22px;\">Confirm this address so you can open the " + esc(props.getCompanyName()) + " portal. The link is good for 24 hours.</p>"
            + button("Confirm email", link)
            + "<p style=\"margin:22px 0 0;font-size:13px;line-height:1.5;color:#5c6b80;\">If the button does not work, paste this into your browser:<br>"
            + "<a href=\"" + esc(link) + "\" style=\"color:#0d4f8b;\">" + esc(link) + "</a></p>");
    String subject = props.getCompanyName() + " — confirm your email";
    boolean sent = send(to, subject, html);
    notifyDesk(subject, html, to);
    return sent;
  }

  public boolean sendProofDecision(String to, String name, PaymentProof proof, boolean approved) {
    String what = proof.getPurpose().name().equals("SIGNAL") ? "signal subscription" : "course";
    String title = proof.getCourse() == null ? "Forex signals" : proof.getCourse().getTitle();
    String lead = approved
        ? "Your receipt for " + title + " is approved. Open the portal to continue."
        : "Your receipt for " + title + " was not approved.";
    String extra = proof.getReviewNote() == null || proof.getReviewNote().isBlank()
        ? ""
        : "<p style=\"margin:0 0 16px;\"><strong>Note from the desk.</strong> " + esc(proof.getReviewNote()) + "</p>";
    String html = frame(
        approved ? "Receipt approved" : "Receipt not approved",
        "<p style=\"margin:0 0 16px;\">" + esc(name) + ",</p>"
            + "<p style=\"margin:0 0 16px;\">" + esc(lead) + " This was a " + esc(what) + " receipt.</p>"
            + extra
            + button("Open the portal", props.getPublicUrl() + "/portal/"));
    return send(to, props.getCompanyName() + " — receipt " + (approved ? "approved" : "update"), html);
  }

  public boolean sendCryptoToDesk(CryptoRequest request) {
    String rows = row("Request type", request.getRequestType().name())
        + row("From", request.getFromAsset())
        + row("To", request.getToAsset())
        + row("Amount", request.getAmount())
        + row("Name", request.getFullName())
        + row("Email", request.getEmail())
        + row("Phone", request.getPhone())
        + row("Came from", request.getSource().name())
        + row("Note", request.getNote() == null ? "" : request.getNote());
    String html = frame(
        "Crypto exchange request",
        "<p style=\"margin:0 0 16px;\">A client sent an exchange request. It is also waiting in the admin desk.</p>"
            + "<table role=\"presentation\" width=\"100%\" cellspacing=\"0\" cellpadding=\"0\" style=\"border-collapse:collapse;\">"
            + rows + "</table>");
    return send(props.getNotifyEmail(), props.getCompanyName() + " — crypto " + request.getRequestType().name(), html);
  }

  public boolean sendProofToDesk(PaymentProof proof) {
    String title = proof.getCourse() == null ? "Forex signals" : proof.getCourse().getTitle();
    String rows = row("Client", proof.getUser().getFirstName() + " " + proof.getUser().getLastName())
        + row("Email", proof.getUser().getEmail())
        + row("Phone", proof.getUser().getPhone())
        + row("For", proof.getPurpose().name().equals("SIGNAL") ? "Forex signals" : title)
        + row("File", proof.getFileName())
        + row("Note", proof.getNote() == null ? "" : proof.getNote());
    String html = frame(
        "Receipt to review",
        "<p style=\"margin:0 0 16px;\">A client uploaded a receipt. It is waiting in the admin desk.</p>"
            + "<table role=\"presentation\" width=\"100%\" cellspacing=\"0\" cellpadding=\"0\" style=\"border-collapse:collapse;\">"
            + rows + "</table>");
    return send(props.getNotifyEmail(), props.getCompanyName() + " — receipt to review", html);
  }

  private void notifyDesk(String subject, String html, String alreadySentTo) {
    String desk = props.getNotifyEmail();
    if (desk == null || desk.isBlank() || desk.equalsIgnoreCase(alreadySentTo)) return;
    send(desk, subject, html);
  }

  private boolean send(String to, String subject, String html) {
    try {
      MimeMessage message = mailSender.createMimeMessage();
      MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
      helper.setFrom(InternetAddress.parse(props.getMailFrom())[0]);
      helper.setTo(to);
      helper.setSubject(subject);
      helper.setText(html, true);
      mailSender.send(message);
      return true;
    } catch (Exception ex) {
      if (mailPassword.isBlank()) {
        log.warn("Email to {} was not sent. MAIL_PASSWORD is empty in the env file.", to);
      } else {
        log.warn("Email to {} was not sent. Resend rejected the SMTP login for username resend.", to);
      }
      return false;
    }
  }

  private String frame(String heading, String body) {
    String city = esc(props.getCompanyCity());
    String company = esc(props.getCompanyName());
    return """
        <!doctype html>
        <html>
        <body style="margin:0;padding:0;background:#f4f7fb;">
          <table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="background:#f4f7fb;padding:28px 12px;">
            <tr><td align="center">
              <table role="presentation" width="560" cellspacing="0" cellpadding="0" style="max-width:560px;width:100%;background:#ffffff;border:1px solid #e3e7ef;">
                <tr><td style="height:8px;background:#0d4f8b;font-size:0;line-height:0;">&nbsp;</td></tr>
                <tr><td style="padding:28px 32px 8px;font-family:Georgia,'Times New Roman',serif;font-size:28px;color:#172033;">{{company}}</td></tr>
                <tr><td style="padding:0 32px 8px;font-family:Georgia,'Times New Roman',serif;font-size:26px;line-height:1.2;color:#172033;">{{heading}}</td></tr>
                <tr><td style="padding:8px 32px 32px;font-family:Arial,Helvetica,sans-serif;font-size:15px;line-height:1.55;color:#172033;">{{body}}</td></tr>
                <tr><td style="padding:16px 32px 22px;border-top:1px solid #e3e7ef;font-family:Arial,Helvetica,sans-serif;font-size:12px;line-height:1.5;color:#5c6b80;">{{company}} · {{city}}<br>This desk does not promise trading results.</td></tr>
              </table>
            </td></tr>
          </table>
        </body>
        </html>
        """
        .replace("{{company}}", company)
        .replace("{{heading}}", esc(heading))
        .replace("{{body}}", body)
        .replace("{{city}}", city);
  }

  private String button(String label, String href) {
    return "<table role=\"presentation\" cellspacing=\"0\" cellpadding=\"0\"><tr><td style=\"background:#0d4f8b;\">"
        + "<a href=\"" + esc(href) + "\" style=\"display:inline-block;padding:12px 18px;color:#ffffff;text-decoration:none;font-family:Arial,Helvetica,sans-serif;font-size:14px;\">"
        + esc(label) + "</a></td></tr></table>";
  }

  private String row(String label, String value) {
    return "<tr><td style=\"padding:8px 0;border-bottom:1px solid #e3e7ef;font-family:Arial,Helvetica,sans-serif;font-size:13px;color:#5c6b80;width:120px;\">"
        + esc(label) + "</td><td style=\"padding:8px 0;border-bottom:1px solid #e3e7ef;font-family:Arial,Helvetica,sans-serif;font-size:14px;color:#172033;\">"
        + esc(value) + "</td></tr>";
  }

  private static String esc(String value) {
    if (value == null) return "";
    return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
  }
}
