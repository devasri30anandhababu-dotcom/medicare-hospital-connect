package com.medicare.hospital.dto;

import com.medicare.hospital.entity.enums.Gender;
import com.medicare.hospital.entity.enums.Role;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

public final class AuthDtos {
    private AuthDtos() {}

    public record LoginRequest(
        @NotBlank(message = "Email is required")
        @Email(message = "Please enter a valid email address")
        String email,
        @NotBlank(message = "Password is required")
        String password
    ) {}

    public record PatientRegisterRequest(
        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 120, message = "Full name must be between 2 and 120 characters")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Please enter a valid email address")
        @Size(max = 150)
        String email,

        @NotBlank(message = "Phone number is required")
        @Pattern(regexp = "^[+0-9\\s()-]{7,25}$", message = "Please enter a valid phone number")
        String phone,

        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 100, message = "Password must be at least 8 characters long")
        String password,

        @NotBlank(message = "Please confirm your password")
        String confirmPassword,

        @NotNull(message = "Gender is required")
        Gender gender,

        @NotNull(message = "Date of birth is required")
        @Past(message = "Date of birth must be in the past")
        LocalDate dateOfBirth,

        @NotBlank(message = "Address is required")
        @Size(min = 5, max = 500, message = "Address must be between 5 and 500 characters")
        String address,

        @Size(max = 10)
        String bloodGroup,

        @Size(max = 30)
        String emergencyContact
    ) {}

    public record UserSessionResponse(
        Long id,
        String fullName,
        String email,
        String phone,
        Role role,
        Long staffId,
        String employeeCode,
        Long departmentId,
        String departmentName,
        String specialization,
        String redirectUrl
    ) {}
}
