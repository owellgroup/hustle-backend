package com.hustle.service;

import com.hustle.config.AppProperties;
import com.hustle.exception.ApiException;
import com.hustle.model.ForexSignal;
import com.hustle.model.Role;
import com.hustle.model.SmsDelivery;
import com.hustle.model.SmsState;
import com.hustle.model.UserAccount;
import com.hustle.repository.ForexSignalRepository;
import com.hustle.repository.SmsDeliveryRepository;
import com.hustle.repository.UserAccountRepository;
import com.hustle.service.SmsPortalClient.Outbound;
import com.hustle.service.SmsPortalClient.SendOutcome;
import com.hustle.util.PhoneNumbers;
import com.hustle.web.dto.ApiDtos.SignalPostResult;
import com.hustle.web.dto.ApiDtos.SignalView;
import com.hustle.web.dto.ApiDtos.SignalWrite;
import com.hustle.web.dto.ApiDtos.SmsLogView;
import com.hustle.web.dto.ApiDtos.SmsResult;
import com.hustle.web.dto.ApiDtos.SmsWrite;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SignalService {
  private final ForexSignalRepository signals;
  private final SmsDeliveryRepository deliveries;
  private final UserAccountRepository users;
  private final ProofService proofs;
  private final SmsPortalClient sms;
  private final AppProperties props;

  public SignalService(ForexSignalRepository signals, SmsDeliveryRepository deliveries, UserAccountRepository users,
      ProofService proofs, SmsPortalClient sms, AppProperties props) {
    this.signals = signals;
    this.deliveries = deliveries;
    this.users = users;
    this.proofs = proofs;
    this.sms = sms;
    this.props = props;
  }

  @Transactional
  public SignalPostResult post(UserAccount author, SignalWrite write) {
    ForexSignal signal = build(author, write);
    signals.save(signal);
    if (!write.sendSms()) {
      return new SignalPostResult(toView(signal), "Saved on the portal. SMS was not sent.", 0, 0);
    }
    SmsResult result = dispatch(signal, text(signal), members(), write.testMode(), "Hustle Signal");
    signal.setSmsSent(result.sent() > 0);
    return new SignalPostResult(toView(signal), result.message(), result.sent(), result.failed());
  }

  @Transactional
  public SignalPostResult resend(UUID id, Boolean testMode) {
    ForexSignal signal = signals.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Signal not found"));
    SmsResult result = dispatch(signal, text(signal), members(), testMode, "Hustle Signal");
    if (result.sent() > 0) signal.setSmsSent(true);
    return new SignalPostResult(toView(signal), result.message(), result.sent(), result.failed());
  }

  @Transactional(readOnly = true)
  public List<SignalView> feedFor(UserAccount user) {
    if (!user.getRole().isStaff() && !proofs.signalAccess(user).active()) {
      throw new ApiException(HttpStatus.FORBIDDEN, "Signal access opens after your receipt is approved");
    }
    return signals.findTop200ByOrderByCreatedAtDesc().stream().map(this::toView).toList();
  }

  @Transactional(readOnly = true)
  public List<SignalView> all() {
    return signals.findTop200ByOrderByCreatedAtDesc().stream().map(this::toView).toList();
  }

  @Transactional
  public SmsResult broadcast(SmsWrite write) {
    List<Recipient> recipients = switch (write.audience()) {
      case SUBSCRIBERS -> members();
      case ALL_VERIFIED -> users.findByEmailVerifiedTrueAndRole(Role.USER).stream()
          .filter(user -> user.getPhone() != null && !user.getPhone().isBlank())
          .map(user -> new Recipient(user, user.getPhone()))
          .toList();
      case NUMBER -> {
        if (write.phone() == null || write.phone().isBlank()) {
          throw new ApiException(HttpStatus.BAD_REQUEST, "Enter the mobile number");
        }
        yield List.of(new Recipient(null, PhoneNumbers.toMsisdn(write.phone())));
      }
    };
    return dispatch(null, write.message().trim(), recipients, write.testMode(), "Hustle Desk");
  }

  @Transactional(readOnly = true)
  public List<SmsLogView> logs() {
    return deliveries.findTop100ByOrderByCreatedAtDesc().stream().map(row -> new SmsLogView(
        row.getId(),
        row.getPhone(),
        row.getUser() == null ? null : row.getUser().getEmail(),
        row.getBody(),
        row.getState().name(),
        row.getProviderEventId(),
        row.getProviderDetail(),
        row.getCreatedAt())).toList();
  }

  private SmsResult dispatch(ForexSignal signal, String body, List<Recipient> recipients, Boolean testMode, String campaign) {
    boolean test = testMode == null ? sms.defaultTestMode() : testMode;
    if (recipients.isEmpty()) {
      return new SmsResult("Nobody to message yet. Approved signal clients will appear here.", 0, 0, test);
    }
    if (!sms.configured()) {
      return new SmsResult("SMSPortal credentials are not set. The portal still has the update.", 0, recipients.size(), test);
    }
    int sent = 0;
    int failed = 0;
    String note = "Sent";
    for (int offset = 0; offset < recipients.size(); offset += 400) {
      List<Recipient> slice = recipients.subList(offset, Math.min(recipients.size(), offset + 400));
      List<Outbound> outbound = slice.stream()
          .map(recipient -> new Outbound(recipient.phone(), body, customerId(signal, recipient)))
          .toList();
      SendOutcome outcome;
      try {
        outcome = sms.send(outbound, test, campaign);
      } catch (ApiException ex) {
        failed += slice.size();
        note = ex.getMessage();
        slice.forEach(recipient -> log(signal, recipient, body, SmsState.FAILED, null, ex.getMessage()));
        continue;
      }
      note = outcome.detail();
      for (Recipient recipient : slice) {
        String fault = outcome.faultsByDestination().get(recipient.phone());
        boolean ok = outcome.ok() && fault == null;
        if (ok) sent++;
        else failed++;
        log(signal, recipient, body, !ok ? SmsState.FAILED : test ? SmsState.TEST : SmsState.SENT,
            outcome.eventId(), fault == null ? outcome.detail() : fault);
      }
    }
    String message = failed == 0
        ? (test ? "Test mode accepted " + sent + " message(s). Nothing was delivered to a phone." : "SMS queued for " + sent + " number(s).")
        : note + " Sent " + sent + ", failed " + failed + ".";
    return new SmsResult(message, sent, failed, test);
  }

  private void log(ForexSignal signal, Recipient recipient, String body, SmsState state, Long eventId, String detail) {
    SmsDelivery row = new SmsDelivery();
    row.setSignal(signal);
    row.setUser(recipient.user());
    row.setPhone(recipient.phone());
    row.setBody(body.length() > 1000 ? body.substring(0, 1000) : body);
    row.setState(state);
    row.setProviderEventId(eventId);
    row.setProviderDetail(detail == null ? "" : detail.length() > 2000 ? detail.substring(0, 2000) : detail);
    deliveries.save(row);
  }

  private List<Recipient> members() {
    return new ArrayList<>(proofs.activeSignalMembers().stream()
        .filter(user -> user.getPhone() != null && !user.getPhone().isBlank())
        .map(user -> new Recipient(user, user.getPhone()))
        .toList());
  }

  private ForexSignal build(UserAccount author, SignalWrite write) {
    ForexSignal signal = new ForexSignal();
    signal.setAuthor(author);
    signal.setPair(write.pair().trim().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]", ""));
    if (signal.getPair().length() < 6) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Enter a pair such as EURUSD");
    }
    signal.setSide(write.side());
    signal.setEntryPrice(write.entryPrice().trim());
    signal.setStopLoss(write.stopLoss().trim());
    signal.setTakeProfit(write.takeProfit().trim());
    signal.setTimeframe(write.timeframe().trim());
    signal.setNote(write.note() == null ? "" : write.note().trim());
    signal.setSmsSent(false);
    return signal;
  }

  private String text(ForexSignal signal) {
    String company = props.getCompanyName();
    StringBuilder builder = new StringBuilder();
    builder.append(company).append(" signal\n");
    builder.append(signal.getPair()).append(' ').append(signal.getSide()).append('\n');
    builder.append("Entry ").append(signal.getEntryPrice()).append('\n');
    builder.append("SL ").append(signal.getStopLoss()).append('\n');
    builder.append("TP ").append(signal.getTakeProfit()).append('\n');
    builder.append(signal.getTimeframe());
    if (signal.getNote() != null && !signal.getNote().isBlank()) {
      builder.append('\n').append(signal.getNote());
    }
    builder.append("\nNot a guarantee.");
    String value = builder.toString();
    return value.length() > 640 ? value.substring(0, 640) : value;
  }

  private String customerId(ForexSignal signal, Recipient recipient) {
    String id = (signal == null ? "desk" : signal.getId().toString()) + ":" + (recipient.user() == null ? recipient.phone() : recipient.user().getId());
    return id.length() > 100 ? id.substring(0, 100) : id;
  }

  private SignalView toView(ForexSignal signal) {
    return new SignalView(
        signal.getId(), signal.getPair(), signal.getSide().name(), signal.getEntryPrice(),
        signal.getStopLoss(), signal.getTakeProfit(), signal.getTimeframe(), signal.getNote(),
        signal.isSmsSent(), signal.getCreatedAt());
  }

  private record Recipient(UserAccount user, String phone) {}
}
