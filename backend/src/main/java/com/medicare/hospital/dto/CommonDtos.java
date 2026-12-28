package com.medicare.hospital.dto;

import com.medicare.hospital.entity.enums.AnnouncementCategory;
import com.medicare.hospital.entity.enums.AnnouncementTargetRole;
import com.medicare.hospital.entity.enums.NotificationType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class CommonDtos {
    private CommonDtos() {}

    public record AnnouncementRequest(
        @NotBlank(message = "Title is required")
        @Size(min = 3, max = 180)
        String title,

        @NotBlank(message = "Message is required")
        @Size(min = 5, max = 1500)
        String message,

        @NotNull(message = "Category is required")
        AnnouncementCategory category,

        @NotNull(message = "Target audience is required")
        AnnouncementTargetRole targetRole,

        Long departmentId,

        LocalDate expiresAt,

        Boolean active
    ) {}

    public record AnnouncementResponse(
        Long id,
        String title,
        String message,
        AnnouncementCategory category,
        AnnouncementTargetRole targetRole,
        Long departmentId,
        String departmentName,
        String createdByName,
        boolean active,
        LocalDate expiresAt,
        Instant createdAt
    ) {}

    public record NotificationResponse(
        Long id,
        String title,
        String message,
        NotificationType type,
        boolean read,
        Long referenceId,
        Instant createdAt
    ) {}

    public record AuditLogResponse(
        Long id,
        String actorEmail,
        String actorRole,
        String action,
        String entityType,
        String entityId,
        String details,
        String ipAddress,
        Instant createdAt
    ) {}

    public record NurseDashboardResponse(
        AdminDtos.StaffSummaryResponse profile,
        List<ScheduleDtos.NurseScheduleResponse> schedules,
        List<LeaveDtos.LeaveRequestResponse> leaveHistory,
        long pendingLeaves,
        long approvedLeaves,
        List<AnnouncementResponse> announcements,
        Instant lastUpdated
    ) {}

    public record MessageResponse(String message) {}
}
