package com.medicare.hospital.dto;

import com.medicare.hospital.entity.enums.AdminAvailabilityStatus;
import com.medicare.hospital.entity.enums.ComputedAvailabilityStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class DoctorDtos {
    private DoctorDtos() {}

    public record PublicDoctorResponse(
        Long id,
        String fullName,
        Long departmentId,
        String departmentName,
        String departmentFloor,
        String specialization,
        String qualification,
        int experienceYears,
        String consultationRoom,
        String bio,
        ComputedAvailabilityStatus availabilityStatus,
        String availabilityNote,
        String todayTimings,
        LocalDate leaveStartDate,
        LocalDate leaveEndDate,
        Instant lastUpdated,
        List<ScheduleDtos.DoctorScheduleResponse> schedules,
        List<AlternativeDoctorResponse> alternativeDoctors
    ) {}

    public record AlternativeDoctorResponse(
        Long id,
        String fullName,
        String specialization,
        String consultationRoom,
        String todayTimings,
        ComputedAvailabilityStatus availabilityStatus
    ) {}

    public record AvailabilityResponse(
        Long doctorId,
        String doctorName,
        ComputedAvailabilityStatus status,
        String note,
        String todayTimings,
        LocalDate leaveStartDate,
        LocalDate leaveEndDate,
        String timezone,
        Instant evaluatedAt,
        Instant lastUpdated
    ) {}

    public record DoctorDashboardResponse(
        AdminDtos.StaffSummaryResponse profile,
        List<ScheduleDtos.DoctorScheduleResponse> schedules,
        List<LeaveDtos.LeaveRequestResponse> leaveHistory,
        long pendingLeaves,
        long approvedLeaves,
        List<CommonDtos.AnnouncementResponse> announcements,
        Instant lastUpdated
    ) {}

    public record DoctorProfileUpdateRequest(
        @NotBlank(message = "Phone number is required")
        String phone,
        @Size(max = 150)
        String qualification,
        @Size(max = 800)
        String bio
    ) {}

    public record AvailabilityOverrideRequest(
        @NotNull(message = "Availability mode is required")
        AdminAvailabilityStatus adminAvailabilityStatus
    ) {}
}
