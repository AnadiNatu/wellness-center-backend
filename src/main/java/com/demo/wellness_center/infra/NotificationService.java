package com.demo.wellness_center.infra;

import com.twilio.Twilio;
import com.twilio.rest.api.v2010.account.Message;
import com.twilio.type.PhoneNumber;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {
    private static final int ATTEMPTS = 3;
    private final ObjectProvider<JavaMailSender> mailProvider;

    @Value("${spring.mail.username:}") private String from;
    @Value("${app.admin.email:}") private String adminEmail;
    @Value("${twilio.account-sid:}") private String sid;
    @Value("${twilio.auth-token:}") private String token;
    @Value("${twilio.phone-number:}") private String twilioNumber;
    @Value("${app.dev-mode:false}") private boolean devMode;
    @Value("${twilio.whatsapp-number:}") private String whatsappNumber;

    @PostConstruct
    void init() {
        if (!sid.isBlank() && !token.isBlank()) {
            Twilio.init(sid, token);
        }
    }

    @Async
    public void sendEmail(String to, String subject, String body) {
        deliverEmail(to, subject, body);
    }

    @Async
    public void sendSms(String to, String body) {
        deliverSms(to, body);
    }

    /** to = full number with country code, e.g. +919999999999 */
    @Async
    public void sendWhatsApp(String to, String body) {
        if (devMode) {
            log.info("[DEV WHATSAPP] to={} body={}", to, body);
            return;
        }
        if (sid.isBlank() || whatsappNumber.isBlank()) {
            log.warn("WhatsApp not configured; message to {} not sent", to);
            return;
        }
        retry("WhatsApp to " + to, () -> Message.creator(
                new PhoneNumber("whatsapp:" + to), new PhoneNumber("whatsapp:" + whatsappNumber), body).create());
    }

    // ================= email templates (customer) =================

    @Async
    public void welcome(String to, String name) {
        deliverEmail(to, "Welcome to our Wellness Center",
                "Hi " + name + ",\n\nThank you for registering. Verify your email with the code we sent you, "
                        + "then browse our services and book your first session.\n\nNamaste");
    }

    @Async
    public void bookingReceived(String to, String name, String ref, String details) {
        deliverEmail(to, "Booking request received - " + ref,
                "Hi " + name + ",\n\nWe received your booking request " + ref + " (" + details
                        + "). You will be notified once it is reviewed.");
    }

    @Async
    public void bookingApproved(String to, String name, String ref, String details, String meetingLink) {
        String link = (meetingLink == null || meetingLink.isBlank()) ? "" : "\nMeeting link: " + meetingLink;
        deliverEmail(to, "Booking approved - " + ref,
                "Hi " + name + ",\n\nYour booking " + ref + " is approved (" + details + ")." + link);
    }

    @Async
    public void bookingRejected(String to, String name, String ref, String reason) {
        deliverEmail(to, "Booking not approved - " + ref,
                "Hi " + name + ",\n\nUnfortunately your booking " + ref + " could not be approved."
                        + (reason == null || reason.isBlank() ? "" : "\nReason: " + reason));
    }

    @Async
    public void bookingCancelled(String to, String name, String ref) {
        deliverEmail(to, "Booking cancelled - " + ref,
                "Hi " + name + ",\n\nYour booking " + ref + " has been cancelled.");
    }

    @Async
    public void reminder(String to, String name, String ref, String details) {
        deliverEmail(to, "Reminder: upcoming session - " + ref,
                "Hi " + name + ",\n\nThis is a reminder for your session: " + details + ".");
    }

    @Async
    public void meetingLink(String to, String name, String ref, String link) {
        deliverEmail(to, "Meeting link for " + ref,
                "Hi " + name + ",\n\nYour meeting link for booking " + ref + ": " + link);
    }

    @Async
    public void contactAck(String to, String name) {
        deliverEmail(to, "We received your enquiry",
                "Hi " + name + ",\n\nThank you for contacting us. We will get back to you soon.");
    }

    // ================= email templates (admin) =================

    @Async
    public void adminBookingAlert(String ref, String customer, String details) {
        deliverEmail(adminEmail, "New booking request - " + ref,
                "Customer: " + customer + "\nBooking: " + ref + "\n" + details);
    }

    @Async
    public void adminContactAlert(String name, String email, String phone, String category,
                                  String subject, String message) {
        deliverEmail(adminEmail, "New enquiry: " + subject,
                "From: " + name + " <" + email + ">\nPhone: " + phone + "\nCategory: " + category
                        + "\n\n" + message);
    }

    @Async
    public void adminNotice(String subject, String body) {
        deliverEmail(adminEmail, subject, body);
    }

    // ================= SMS templates =================

    @Async
    public void smsBookingConfirmed(String to, String ref, String details) {
        deliverSms(to, "Booking " + ref + " confirmed: " + details);
    }

    @Async
    public void smsReminder(String to, String details) {
        deliverSms(to, "Reminder: " + details);
    }

    // ================= delivery (not @Async: runs inside the async caller) =================

    private void deliverEmail(String to, String subject, String body) {
        if (to == null || to.isBlank()) return;
        if (devMode) {
            log.info("[DEV EMAIL] to={} subject={} body={}", to, subject, body);
            return;
        }
        JavaMailSender sender = mailProvider.getIfAvailable();
        if (sender == null || from.isBlank()) {
            log.warn("Mail not configured; email to {} not sent", to);
            return;
        }
        retry("Email to " + to, () -> {
            SimpleMailMessage m = new SimpleMailMessage();
            m.setFrom(from);
            m.setTo(to);
            m.setSubject(subject);
            m.setText(body);
            sender.send(m);
        });
    }

    private void deliverSms(String to, String body) {
        if (to == null || to.isBlank()) return;
        if (devMode) {
            log.info("[DEV SMS] to={} body={}", to, body);
            return;
        }
        if (sid.isBlank() || twilioNumber.isBlank()) {
            log.warn("Twilio not configured; SMS to {} not sent", to);
            return;
        }
        retry("SMS to " + to, () -> Message.creator(new PhoneNumber(to), new PhoneNumber(twilioNumber), body).create());
    }

    private void retry(String what, Runnable action) {
        for (int i = 1; i <= ATTEMPTS; i++) {
            try {
                action.run();
                return;
            } catch (Exception e) {
                log.warn("{} failed (attempt {}/{}): {}", what, i, ATTEMPTS, e.getMessage());
                if (i < ATTEMPTS) {
                    try {
                        Thread.sleep(1000L * i);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        return;
                    }
                }
            }
        }
        log.error("{} permanently failed after {} attempts", what, ATTEMPTS);
    }

}