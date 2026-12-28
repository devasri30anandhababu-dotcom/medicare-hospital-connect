package com.medicare.hospital.controller;

import com.medicare.hospital.dto.CommonDtos;
import com.medicare.hospital.security.SecurityUtils;
import com.medicare.hospital.service.NotificationService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public Map<String, Object> getMyNotifications() {
        Long userId = SecurityUtils.getCurrentUserId();
        List<CommonDtos.NotificationResponse> items = notificationService.getMyNotifications(userId);
        long unread = notificationService.getUnreadCount(userId);
        return Map.of("items", items, "unreadCount", unread);
    }

    @PutMapping("/{id}/read")
    public CommonDtos.MessageResponse markAsRead(@PathVariable Long id) {
        notificationService.markAsRead(id, SecurityUtils.getCurrentUserId());
        return new CommonDtos.MessageResponse("Notification marked as read.");
    }

    @PutMapping("/read-all")
    public CommonDtos.MessageResponse markAllRead() {
        notificationService.markAllAsRead(SecurityUtils.getCurrentUserId());
        return new CommonDtos.MessageResponse("All notifications marked as read.");
    }
}
