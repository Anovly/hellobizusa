package com.hellobizusa.notifications.web;

import com.hellobizusa.notifications.internal.ContactMessageService;
import com.hellobizusa.shared.ClientInfo;
import com.hellobizusa.shared.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.UUID;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * The only public way to reach us (no email or phone is shown on the site).
 * Collects everything the team needs before calling or emailing back; goes to the admin
 * alerts and the internal team inbox (hellobiz.notifications.admin-emails). Every message is saved in Postgres
 * (notifications.contact_message) and managed under Admin > Messages.
 */
@RestController
class ContactController {
    private final ContactMessageService messages;
    private final RateLimiter limiter;

    ContactController(ContactMessageService messages, RateLimiter limiter) {
        this.messages = messages;
        this.limiter = limiter;
    }

    record ContactForm(@Pattern(regexp = "CONTACT|SCORE") String kind,
                       @Size(max = 60) String topic,
                       @NotBlank @Size(max = 120) String name,
                       @Size(max = 140) String business,
                       @Size(max = 80) String businessType,
                       @Size(max = 80) String city,
                       @Pattern(regexp = "^$|[A-Za-z]{2}", message = "Use the 2-letter state") String state,
                       @Size(max = 200) String businessWebsite,
                       @NotBlank @Email @Size(max = 200) String email,
                       @Pattern(regexp = "^$|[0-9()+\\-. ]{7,20}", message = "Enter a valid phone number") String phone,
                       @Pattern(regexp = "^$|EMAIL|CALL|TEXT") String preferredContact,
                       @Size(max = 80) String bestTime,
                       @Size(max = 40) String budget,
                       @Size(max = 40) String timeline,
                       @Size(max = 3000) String message,
                       UUID about,
                       @Size(max = 0) String website) {}   // honeypot: real people leave it empty

    @PostMapping("/api/contact")
    void contact(@Valid @RequestBody ContactForm f, HttpServletRequest http) {
        limiter.check("contact:" + ClientInfo.ip(http), 5, 3600);
        boolean score = "SCORE".equals(f.kind());
        boolean wantsPhone = "CALL".equals(f.preferredContact()) || "TEXT".equals(f.preferredContact());
        boolean noPhone = f.phone() == null || f.phone().isBlank();
        if (score && (noPhone || blank(f.business())))
            throw new IllegalArgumentException("Please add your business name and phone number.");
        if (wantsPhone && noPhone)
            throw new IllegalArgumentException("Please add a phone number so we can call or text you back.");

        messages.submit(score ? "SCORE" : "CONTACT", f.about(), new ContactMessageService.Fields(f.topic(), f.name(), f.business(),
            f.businessType(), f.city(), f.state(), f.businessWebsite(), f.email(), f.phone(), f.preferredContact(), f.bestTime(),
            f.budget(), f.timeline(), f.message()));
    }

    private static boolean blank(String s) { return s == null || s.isBlank(); }
}
