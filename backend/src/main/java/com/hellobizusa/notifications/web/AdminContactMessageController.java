package com.hellobizusa.notifications.web;

import com.hellobizusa.notifications.internal.ContactMessageService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

/** Admin > Messages: everything sent with the Contact form, stored in Postgres. */
@RestController
@RequestMapping("/api/admin/contact-messages")
class AdminContactMessageController {
    private final ContactMessageService messages;

    AdminContactMessageController(ContactMessageService messages) { this.messages = messages; }

    @GetMapping
    Page<ContactMessageService.MessageView> list(@RequestParam(required = false) String status, @RequestParam(required = false) String q,
                                                 @RequestParam(defaultValue = "0") int page) {
        return messages.adminList(status, q, page);
    }

    @GetMapping("/statuses")
    List<String> statuses() { return ContactMessageService.STATUSES; }

    @GetMapping("/new-count")
    Map<String, Long> newCount() { return Map.of("count", messages.newCount()); }

    @GetMapping("/{id}")
    ContactMessageService.MessageView get(@PathVariable UUID id) { return messages.adminGet(id); }

    record Update(@Size(max = 20) String status, @Size(max = 5000) String adminNotes, @Valid Details details) {}

    record Details(@Size(max = 80) String topic, @Size(max = 120) String name, @Size(max = 140) String business,
                   @Size(max = 80) String businessType, @Size(max = 80) String city,
                   @Pattern(regexp = "^$|[A-Za-z]{2}", message = "Use the 2-letter state") String state,
                   @Size(max = 200) String businessWebsite, @Email @Size(max = 200) String email,
                   @Pattern(regexp = "^$|[0-9()+\\-. ]{7,20}", message = "Enter a valid phone number") String phone,
                   @Pattern(regexp = "^$|EMAIL|CALL|TEXT") String preferredContact, @Size(max = 80) String bestTime,
                   @Size(max = 40) String budget, @Size(max = 40) String timeline, @Size(max = 3000) String message) {}

    @PutMapping("/{id}")
    ContactMessageService.MessageView update(@PathVariable UUID id, @Valid @RequestBody Update u) {
        Details d = u.details();
        return messages.adminUpdate(id, u.status(), u.adminNotes(), d == null ? null : new ContactMessageService.Fields(d.topic(), d.name(),
            d.business(), d.businessType(), d.city(), d.state(), d.businessWebsite(), d.email(), d.phone(), d.preferredContact(),
            d.bestTime(), d.budget(), d.timeline(), d.message()));
    }
}
