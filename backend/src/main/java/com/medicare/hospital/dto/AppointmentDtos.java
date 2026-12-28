package com.medicare.hospital.dto;

import com.medicare.hospital.entity.enums.AppointmentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public final class AppointmentDtos {
    private AppointmentDtos() {}

    public record BookAppointmentRequest(
        @NotNull(message = "Doctor is required")
        Long doctorId,

        @NotNull(message = "Appointment date is required")
        LocalDate appointmentDate,

        @NotNull(message = "Appointment time is required")
        LocalTime appointmentTime,

        @NotBlank(message = "Reason for visit is required")
        @Size(min = 5, max = 500, message = "Reason must be between 5 and 500 characters")
        String reason
    ) {}

    public record UpdateAppointmentStatusRequest(
        @Size(max = 500)
        String doctorNotes
    ) {}

    public record AppointmentResponse(
        Long id,
        Long patientId,
        String patientName,
        Long doctorId,
        String doctorName,
        String departmentName,
        String consultationRoom,
        LocalDate appointmentDate,
        LocalTime appointmentTime,
        String reason,
        AppointmentStatus status,
        String doctorNotes,
        Instant createdAt
    ) {}
}
