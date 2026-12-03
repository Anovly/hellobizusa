package com.hellobizusa.notifications.web;

import com.hellobizusa.notifications.internal.NotificationService;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/alerts")
class AdminAlertController {
    private final NotificationService notifications;

    AdminAlertController(NotificationService notifications) { this.notifications = notifications; }

    @GetMapping
    List<NotificationService.AlertView> list(@RequestParam(defaultValue = "false") boolean unreadOnly) {
        return notifications.list(unreadOnly);
    }

    @GetMapping("/unread-count")
    Map<String, Long> unread() { return Map.of("unread", notifications.unreadCount()); }

    @PostMapping("/{id}/read")
    void read(@PathVariable UUID id) { notifications.markRead(id); }

    @PostMapping("/read-all")
    Map<String, Integer> readAll() { return Map.of("updated", notifications.markAllRead()); }
}
