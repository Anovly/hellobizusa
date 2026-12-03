package com.hellobizusa.webdev.web;

import com.hellobizusa.shared.ClientInfo;
import com.hellobizusa.shared.CurrentUser;
import com.hellobizusa.shared.RateLimiter;
import com.hellobizusa.webdev.internal.WebdevProperties;
import com.hellobizusa.webdev.internal.WebdevService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.*;

@RestController
class WebdevController {
    private final WebdevService webdev;
    private final RateLimiter limiter;

    WebdevController(WebdevService webdev, RateLimiter limiter) {
        this.webdev = webdev;
        this.limiter = limiter;
    }

    @GetMapping("/api/webdev/packages")
    List<WebdevProperties.WebPackage> packages() { return webdev.packages(); }

    record Form(@NotBlank String packageCode, @NotBlank String need, @NotBlank @Size(max = 140) String businessName,
                @NotBlank @Size(max = 120) String contactName, @NotBlank @Email String email,
                @Pattern(regexp = "^$|[0-9()+\\-. ]{7,20}", message = "Enter a valid phone number") String phone,
                @Size(max = 250) String currentWebsite,
                @Min(1) @Max(200) Integer pages, @Size(max = 3000) String notes,
                @Size(max = 80) String businessType, @Size(max = 80) String city,
                @Pattern(regexp = "^$|[A-Za-z]{2}", message = "Use the 2-letter state") String state,
                @Pattern(regexp = "^$|EMAIL|CALL|TEXT") String preferredContact, @Size(max = 40) String timeline,
                @Size(max = 0) String website) {}   // website = honeypot: real people leave it empty

    private static WebdevService.RequestForm toForm(Form f) {
        return new WebdevService.RequestForm(f.packageCode(), f.need(), f.businessName(), f.contactName(), f.email(), f.phone(),
            f.currentWebsite(), f.pages(), f.notes(), f.businessType(), f.city(), f.state(), f.preferredContact(), f.timeline());
    }

    @PostMapping("/api/webdev/requests")
    WebdevService.RequestView submit(@Valid @RequestBody Form f, HttpServletRequest http) {
        limiter.check("webdev:" + ClientInfo.ip(http), 5, 3600);
        return webdev.submit(CurrentUser.id().orElse(null), toForm(f));
    }

    // ---------------- admin: Website leads ----------------
    @GetMapping("/api/admin/website-requests")
    Page<WebdevService.RequestView> list(@RequestParam(required = false) String status, @RequestParam(required = false) String q,
                                         @RequestParam(defaultValue = "0") int page) {
        return webdev.adminList(status, q, page);
    }

    @GetMapping("/api/admin/website-requests/statuses")
    List<String> statuses() { return WebdevService.STATUSES; }

    @GetMapping("/api/admin/website-requests/new-count")
    Map<String, Long> newCount() { return Map.of("count", webdev.newCount()); }

    @GetMapping("/api/admin/website-requests/{id}")
    WebdevService.RequestView get(@PathVariable UUID id) { return webdev.adminGet(id); }

    record AdminUpdate(@Size(max = 30) String status, @Size(max = 5000) String adminNotes, @Valid Form details) {}

    @PutMapping("/api/admin/website-requests/{id}")
    WebdevService.RequestView update(@PathVariable UUID id, @Valid @RequestBody AdminUpdate u) {
        return webdev.adminUpdate(id, u.status(), u.adminNotes(), u.details() == null ? null : toForm(u.details()));
    }
}
