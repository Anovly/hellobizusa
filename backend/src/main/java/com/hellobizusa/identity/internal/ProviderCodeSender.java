package com.hellobizusa.identity.internal;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

/**
 * Sends verification codes:
 *  - email through SMTP (spring.mail.*, e.g. Resend, SendGrid, Amazon SES, Mailpit locally)
 *  - SMS through the Twilio Messaging API (TWILIO_* settings)
 * When a channel is not configured the code is written to the log, but ONLY if
 * hellobiz.security.log-codes=true (local development). Never enable that in production.
 */
@Component
class ProviderCodeSender implements CodeSender {
    private static final Logger log = LoggerFactory.getLogger(ProviderCodeSender.class);

    private final ObjectProvider<JavaMailSender> mail;
    private final String mailHost, from, twilioSid, twilioToken, twilioFrom;
    private final boolean logCodes;
    private final RestClient http = RestClient.create();

    ProviderCodeSender(ObjectProvider<JavaMailSender> mail,
                       @Value("${spring.mail.host:}") String mailHost,
                       @Value("${hellobiz.notifications.from:HelloBizUSA <no-reply@hellobizusa.com>}") String from,
                       @Value("${hellobiz.sms.twilio-account-sid:}") String twilioSid,
                       @Value("${hellobiz.sms.twilio-auth-token:}") String twilioToken,
                       @Value("${hellobiz.sms.from:}") String twilioFrom,
                       @Value("${hellobiz.security.log-codes:false}") boolean logCodes) {
        this.mail = mail;
        this.mailHost = mailHost;
        this.from = from;
        this.twilioSid = twilioSid;
        this.twilioToken = twilioToken;
        this.twilioFrom = twilioFrom;
        this.logCodes = logCodes;
    }

    @Override
    public void sendEmailCode(String email, String code) {
        JavaMailSender sender = mail.getIfAvailable();
        if (mailHost.isBlank() || sender == null) { notConfigured("email", email, code); return; }
        SimpleMailMessage m = new SimpleMailMessage();
        m.setFrom(from);
        m.setTo(email);
        m.setSubject("Your HelloBizUSA code: " + code);
        m.setText("Your HelloBizUSA verification code is " + code + ".\n\nIt expires in 10 minutes. "
            + "If you didn't ask for it, you can ignore this email.");
        sender.send(m);
    }

    @Override
    public void sendSmsCode(String phone, String code) {
        if (twilioSid.isBlank() || twilioToken.isBlank() || twilioFrom.isBlank()) { notConfigured("SMS", phone, code); return; }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("To", e164(phone));
        form.add(twilioFrom.startsWith("MG") ? "MessagingServiceSid" : "From", twilioFrom);
        form.add("Body", "HelloBizUSA code: " + code + " (expires in 10 min). Don't share it with anyone.");
        String auth = Base64.getEncoder().encodeToString((twilioSid + ":" + twilioToken).getBytes(StandardCharsets.UTF_8));
        http.post().uri("https://api.twilio.com/2010-04-01/Accounts/{sid}/Messages.json", twilioSid)
            .header("Authorization", "Basic " + auth)
            .contentType(MediaType.APPLICATION_FORM_URLENCODED)
            .body(form)
            .retrieve()
            .toBodilessEntity();
    }

    /** US numbers: (602) 555-0100 -> +16025550100. Numbers that already start with + are kept. */
    static String e164(String phone) {
        String digits = phone.replaceAll("[^0-9]", "");
        if (phone.trim().startsWith("+")) return "+" + digits;
        if (digits.length() == 10) return "+1" + digits;
        if (digits.length() == 11 && digits.startsWith("1")) return "+" + digits;
        return "+" + digits;
    }

    private void notConfigured(String channel, String to, String code) {
        if (logCodes) log.warn("[DEV] {} verification code for {}: {}", channel, to, code);
        else log.error("{} sending is not configured: a verification code for {} could not be delivered", channel, to);
    }
}
