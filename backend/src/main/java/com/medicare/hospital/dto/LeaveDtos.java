package com.medicare.hospital.dto;

import com.medicare.hospital.entity.enums.LeaveStatus;
import com.medicare.hospital.entity.enums.LeaveType;
import com.medicare.hospital.entity.enums.StaffType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;

public final class LeaveDtos {
    private LeaveDtos() {}

    public record CreateLeaveRequest(
        @NotNull(message = "Leave type is required")
        LeaveType leaveType,

        @NotNull(message = "Start date is required")
        LocalDate startDate,

        @NotNull(message = "End date is required")
        LocalDate endDate,

        @NotBlank(message = "Reason is required")
        @Size(min = 5, max = 600, message = "Reason must be between 5 and 600 characters")
        String reason
    ) {}

    public record LeaveDecisionRequest(
        @Size(max = 500, message = "Remarks cannot exceed 500 characters")
        String adminRemarks
    ) {}

    public record LeaveRequestResponse(
        Long id,
        Long staffId,
        String employeeCode,
        String staffName,
        StaffType staffType,
        String departmentName,
        LeaveType leaveType,
        LocalDate startDate,
        LocalDate endDate,
        String reason,
        LeaveStatus status,
        String adminRemarks,
        String reviewedByName,
        Instant reviewedAt,
        Instant createdAt
    ) {}
}
