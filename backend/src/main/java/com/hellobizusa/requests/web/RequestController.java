package com.hellobizusa.requests.web;

import com.hellobizusa.requests.internal.RequestService;
import com.hellobizusa.shared.CurrentUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
class RequestController {
    private final RequestService requests;

    RequestController(RequestService requests) { this.requests = requests; }

    // ---- owner portal ----
    @GetMapping("/api/owner/requests")
    List<RequestService.RequestView> mine() { return requests.mine(CurrentUser.require()); }

    @GetMapping("/api/owner/requests/{id}")
    RequestService.RequestView mineOne(@PathVariable UUID id) { return requests.mineOne(CurrentUser.require(), id); }

    record NewRequest(@NotBlank String type, @NotBlank @Size(max = 140) String title, @NotBlank @Size(max = 4000) String body, UUID businessId) {}

    @PostMapping("/api/owner/requests")
    RequestService.RequestView create(@Valid @RequestBody NewRequest r) {
        return requests.ownerCreate(CurrentUser.require(), r.type(), r.title(), r.body(), r.businessId());
    }

    record Reply(@NotBlank @Size(max = 4000) String body, @Size(max = 500) String link) {}

    @PostMapping("/api/owner/requests/{id}/messages")
    RequestService.RequestView reply(@PathVariable UUID id, @Valid @RequestBody Reply r) {
        return requests.ownerReply(CurrentUser.require(), id, r.body());
    }

    // ---- admin portal ----
    @GetMapping("/api/admin/requests")
    Page<RequestService.RequestView> list(@RequestParam(required = false) String status, @RequestParam(required = false) String type,
                                          @RequestParam(required = false) String q, @RequestParam(defaultValue = "0") int page) {
        return requests.adminList(status, type, q, page);
    }

    @GetMapping("/api/admin/requests/open-count")
    Map<String, Long> openCount() { return Map.of("open", requests.openCount()); }

    @GetMapping("/api/admin/requests/{id}")
    RequestService.RequestView get(@PathVariable UUID id) { return requests.adminGet(id); }

    @PostMapping("/api/admin/requests/{id}/messages")
    RequestService.RequestView adminReply(@PathVariable UUID id, @Valid @RequestBody Reply r, @AuthenticationPrincipal Jwt jwt) {
        return requests.adminReply(id, adminName(jwt), r.body(), r.link());
    }

    record StatusChange(@NotBlank String status, @Size(max = 2000) String note) {}

    @PutMapping("/api/admin/requests/{id}/status")
    RequestService.RequestView status(@PathVariable UUID id, @Valid @RequestBody StatusChange r, @AuthenticationPrincipal Jwt jwt) {
        return requests.adminSetStatus(id, adminName(jwt), r.status(), r.note());
    }

    record Complete(@Size(max = 2000) String note, @Size(max = 500) String link) {}

    /** Mark done with an optional link (live listing, finished website...). Shows as Completed in the owner portal. */
    @PostMapping("/api/admin/requests/{id}/complete")
    RequestService.RequestView complete(@PathVariable UUID id, @Valid @RequestBody Complete r, @AuthenticationPrincipal Jwt jwt) {
        return requests.adminComplete(id, adminName(jwt), r.note(), r.link());
    }

    private static String adminName(Jwt jwt) {
        return jwt == null ? "HelloBizUSA team" : "HelloBizUSA team (" + jwt.getClaimAsString("email") + ")";
    }
}
