package com.medicare.hospital.dto;

import com.medicare.hospital.entity.enums.ShiftName;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.DayOfWeek;
import java.time.LocalTime;

public final class ScheduleDtos {
    private ScheduleDtos() {}

    public record DoctorScheduleRequest(
        @NotNull(message = "Day of week is required")
        DayOfWeek dayOfWeek,
        @NotNull(message = "Start time is required")
        LocalTime startTime,
        @NotNull(message = "End time is required")
        LocalTime endTime,
        @Size(max = 40)
        String roomNumber,
        Boolean active
    ) {}

    public record DoctorScheduleResponse(
        Long id,
        Long staffId,
        DayOfWeek dayOfWeek,
        LocalTime startTime,
        LocalTime endTime,
        String roomNumber,
        boolean active
    ) {}

    public record NurseScheduleRequest(
        @NotNull(message = "Day of week is required")
        DayOfWeek dayOfWeek,
        @NotNull(message = "Shift name is required")
        ShiftName shiftName,
        @NotNull(message = "Start time is required")
        LocalTime startTime,
        @NotNull(message = "End time is required")
        LocalTime endTime,
        @NotBlank(message = "Ward name is required")
        @Size(max = 80)
        String wardName,
        Boolean active
    ) {}

    public record NurseScheduleResponse(
        Long id,
        Long staffId,
        DayOfWeek dayOfWeek,
        ShiftName shiftName,
        LocalTime startTime,
        LocalTime endTime,
        String wardName,
        boolean active
    ) {}
}
