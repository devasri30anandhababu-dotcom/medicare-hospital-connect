package com.medicare.hospital.dto;

import com.medicare.hospital.entity.enums.AdminAvailabilityStatus;
import com.medicare.hospital.entity.enums.ComputedAvailabilityStatus;
import com.medicare.hospital.entity.enums.StaffType;
import jakarta.validation.constraints.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class AdminDtos {
    private AdminDtos() {}

    public record AdminDashboardResponse(
        long totalDoctors,
        long activeDoctors,
        long totalNurses,
        long activeNurses,
        long totalPatients,
        long availableDoctors,
        long doctorsOnLeave,
        long doctorsNotAvailable,
        long doctorsNotOnDuty,
        long pendingLeaveRequests,
        long totalDepartments,
        List<DepartmentCount> doctorsByDepartment,
        List<LeaveDtos.LeaveRequestResponse> recentPendingLeaves,
        List<CommonDtos.AuditLogResponse> recentAuditLogs,
        Instant lastUpdated
    ) {}

    public record DepartmentCount(
        Long departmentId,
        String departmentName,
        long doctorCount,
        long nurseCount,
        long availableDoctors
    ) {}

    public record CreateDoctorRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120)
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Please enter a valid email address")
        String email,

        @NotBlank(message = "Phone number is required")
        String phone,

        @NotBlank(message = "Initial password is required")
        @Size(min = 8, max = 100, message = "Password must be at least 8 characters")
        String password,

        @NotNull(message = "Department is required")
        Long departmentId,

        @NotBlank(message = "Specialization is required")
        @Size(max = 120)
        String specialization,

        @Size(max = 150)
        String qualification,

        @Min(value = 0, message = "Experience years cannot be negative")
        @Max(value = 70)
        int experienceYears,

        @Size(max = 60)
        String licenseNumber,

        @Size(max = 40)
        String consultationRoom,

        @Size(max = 800)
        String bio,

        Boolean publicDisplay,

        AdminAvailabilityStatus adminAvailabilityStatus
    ) {}

    public record UpdateDoctorRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120)
        String fullName,

        @NotBlank(message = "Phone number is required")
        String phone,

        @NotNull(message = "Department is required")
        Long departmentId,

        @NotBlank(message = "Specialization is required")
        @Size(max = 120)
        String specialization,

        @Size(max = 150)
        String qualification,

        @Min(0) @Max(70)
        int experienceYears,

        @Size(max = 60)
        String licenseNumber,

        @Size(max = 40)
        String consultationRoom,

        @Size(max = 800)
        String bio,

        Boolean publicDisplay,

        AdminAvailabilityStatus adminAvailabilityStatus,

        Boolean active
    ) {}

    public record CreateNurseRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120)
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Please enter a valid email address")
        String email,

        @NotBlank(message = "Phone number is required")
        String phone,

        @NotBlank(message = "Initial password is required")
        @Size(min = 8, max = 100)
        String password,

        @NotNull(message = "Department is required")
        Long departmentId,

        @Size(max = 150)
        String qualification,

        @Min(0) @Max(70)
        int experienceYears,

        @Size(max = 60)
        String licenseNumber,

        @Size(max = 800)
        String bio
    ) {}

    public record UpdateNurseRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120)
        String fullName,

        @NotBlank(message = "Phone number is required")
        String phone,

        @NotNull(message = "Department is required")
        Long departmentId,

        @Size(max = 150)
        String qualification,

        @Min(0) @Max(70)
        int experienceYears,

        @Size(max = 60)
        String licenseNumber,

        @Size(max = 800)
        String bio,

        Boolean active
    ) {}

    public record StaffSummaryResponse(
        Long staffId,
        Long userId,
        String employeeCode,
        StaffType staffType,
        String fullName,
        String email,
        String phone,
        Long departmentId,
        String departmentName,
        String specialization,
        String qualification,
        int experienceYears,
        String licenseNumber,
        String consultationRoom,
        String bio,
        boolean publicDisplay,
        boolean active,
        AdminAvailabilityStatus adminAvailabilityStatus,
        ComputedAvailabilityStatus currentAvailability,
        String availabilityNote,
        Instant lastUpdated
    ) {}

    public record AdminPatientResponse(
        Long patientProfileId,
        Long userId,
        String fullName,
        String email,
        String phone,
        String gender,
        LocalDate dateOfBirth,
        String address,
        String bloodGroup,
        String emergencyContact,
        boolean active,
        Instant registeredAt
    ) {}
}
