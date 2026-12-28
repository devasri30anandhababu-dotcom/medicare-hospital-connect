package com.medicare.hospital.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class DepartmentDtos {
    private DepartmentDtos() {}

    public record DepartmentRequest(
        @NotBlank(message = "Department name is required")
        @Size(min = 2, max = 100)
        String name,

        @NotBlank(message = "Department code is required")
        @Size(min = 2, max = 20)
        String code,

        @Size(max = 500)
        String description,

        @Size(max = 80)
        String floorLocation,

        Boolean active
    ) {}

    public record DepartmentResponse(
        Long id,
        String name,
        String code,
        String description,
        String floorLocation,
        boolean active,
        long doctorCount,
        long availableDoctorCount
    ) {}
}
