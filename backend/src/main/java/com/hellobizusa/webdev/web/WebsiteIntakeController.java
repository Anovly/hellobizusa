package com.hellobizusa.webdev.web;

import com.hellobizusa.shared.ApiErrors;
import com.hellobizusa.shared.ClientInfo;
import com.hellobizusa.shared.CurrentUser;
import com.hellobizusa.shared.RateLimiter;
import com.hellobizusa.webdev.internal.WebsiteIntakeService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** AI Business Analyst chat for website projects. sessionId is a random id kept by the browser. */
@RestController
@RequestMapping("/api/website-intake")
class WebsiteIntakeController {
    private static final String SESSION = "[A-Za-z0-9-]{16,64}";

    private final WebsiteIntakeService intake;
    private final RateLimiter limiter;

    WebsiteIntakeController(WebsiteIntakeService intake, RateLimiter limiter) {
        this.intake = intake;
        this.limiter = limiter;
    }

    record Checklists(java.util.List<String> everyBusiness, java.util.List<com.hellobizusa.webdev.internal.IndustryChecklists.Checklist> industries) {}

    /** "What to have ready" lists, by type of business. */
    @GetMapping("/checklists")
    Checklists checklists() {
        return new Checklists(com.hellobizusa.webdev.internal.IndustryChecklists.everyBusinessList(),
            com.hellobizusa.webdev.internal.IndustryChecklists.ALL);
    }

    record Turn(@NotBlank String sessionId, @NotBlank @Size(max = 1500) String message) {}

    @PostMapping("/chat")
    WebsiteIntakeService.IntakeTurn chat(@Valid @RequestBody Turn t, HttpServletRequest http) {
        check(t.sessionId());
        limiter.check("intake:" + ClientInfo.ip(http), 40, 600);
        return intake.chat(t.sessionId(), t.message().strip());
    }

    @PostMapping(path = "/{sessionId}/files", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    List<String> upload(@PathVariable String sessionId, @RequestParam("file") MultipartFile file, HttpServletRequest http) {
        check(sessionId);
        limiter.check("intake-file:" + ClientInfo.ip(http), 20, 3600);
        return intake.upload(sessionId, file);
    }

    @PostMapping("/{sessionId}/submit")
    WebsiteIntakeService.SubmitResult submit(@PathVariable String sessionId) {
        check(sessionId);
        return intake.submit(sessionId, CurrentUser.id().orElse(null));
    }

    @DeleteMapping("/{sessionId}")
    void reset(@PathVariable String sessionId) {
        check(sessionId);
        intake.reset(sessionId);
    }

    private static void check(String id) {
        if (!id.matches(SESSION)) throw ApiErrors.badRequest("Bad session id");
    }
}
