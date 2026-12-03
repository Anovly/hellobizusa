package com.hellobizusa.notifications.internal;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/**
 * Sends plain-text emails through SMTP (spring.mail.*). Works with any provider that offers
 * SMTP (Resend, Postmark, SendGrid, Google Workspace...). If SMTP is not configured,
 * emails are written to the log instead, so development works without an email account.
 */
@Component
class EmailSender {
    private static final Logger log = LoggerFactory.getLogger(EmailSender.class);

    private final ObjectProvider<JavaMailSender> mail;
    private final String from;
    private final String mailHost;

    EmailSender(ObjectProvider<JavaMailSender> mail,
                @Value("${hellobiz.notifications.from:HelloBizUSA <no-reply@hellobizusa.com>}") String from,
                @Value("${spring.mail.host:}") String mailHost) {
        this.mail = mail;
        this.from = from;
        this.mailHost = mailHost;
    }

    void send(String to, String subject, String body) {
        if (to == null || to.isBlank()) return;
        JavaMailSender sender = mail.getIfAvailable();
        if (sender == null || mailHost.isBlank()) {
            log.info("[EMAIL not configured] to={} subject={}\n{}", to, subject, body);
            return;
        }
        SimpleMailMessage m = new SimpleMailMessage();
        m.setFrom(from);
        m.setTo(to.split("\\s*,\\s*"));
        m.setSubject(subject);
        m.setText(body + "\n\n— HelloBizUSA\nhttps://hellobizusa.com");
        try {
            sender.send(m);
        } catch (RuntimeException e) {
            log.error("Email to {} failed: {}", to, e.getMessage());
            throw e; // Spring Modulith keeps the event and retries on restart
        }
    }
}
