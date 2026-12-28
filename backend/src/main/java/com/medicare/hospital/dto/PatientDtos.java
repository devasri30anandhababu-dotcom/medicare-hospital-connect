package com.medicare.hospital.dto;

import com.medicare.hospital.entity.enums.Gender;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class PatientDtos {
    private PatientDtos() {}

    public record PatientDashboardResponse(
        String patientName,
        String email,
        String phone,
        Gender gender,
        LocalDate dateOfBirth,
        String address,
        String bloodGroup,
        String emergencyContact,
        long totalDoctors,
        long availableDoctorsNow,
        long doctorsOnLeaveToday,
        long totalDepartments,
        List<DepartmentDtos.DepartmentResponse> departments,
        List<DoctorDtos.PublicDoctorResponse> featuredDoctors,
        List<CommonDtos.AnnouncementResponse> announcements,
        Instant lastUpdated
    ) {}

    public record UpdatePatientProfileRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120)
        String fullName,
        @NotBlank(message = "Phone number is required")
        String phone,
        @NotBlank(message = "Address is required")
        @Size(min = 5, max = 500)
        String address,
        @Size(max = 10)
        String bloodGroup,
        @Size(max = 30)
        String emergencyContact
    ) {}
}
