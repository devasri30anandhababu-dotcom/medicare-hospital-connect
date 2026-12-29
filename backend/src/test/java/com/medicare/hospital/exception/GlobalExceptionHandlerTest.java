package com.medicare.hospital.exception;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void mapsBadRequestExceptionTo400() {
        var response = handler.handleApiException(new BadRequestException("Invalid input"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).containsEntry("status", 400);
        assertThat(response.getBody()).containsEntry("message", "Invalid input");
    }

    @Test
    void mapsNotFoundExceptionTo404() {
        var response = handler.handleApiException(new ResourceNotFoundException("Not found"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(response.getBody()).containsEntry("status", 404);
    }

    @Test
    void mapsConflictExceptionTo409() {
        var response = handler.handleApiException(new ConflictException("Slot already booked"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody()).containsEntry("message", "Slot already booked");
    }

    @Test
    void mapsForbiddenExceptionTo403() {
        var response = handler.handleApiException(new ForbiddenException("Denied"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(response.getBody()).containsEntry("status", 403);
    }

    @Test
    void mapsBadCredentialsTo401() {
        var response = handler.handleBadCredentials(new BadCredentialsException("Bad creds"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(response.getBody()).containsEntry("message", "Invalid email or password.");
    }

    @Test
    void mapsDisabledAccountTo403() {
        var response = handler.handleDisabled(new DisabledException("Disabled"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void mapsAccessDeniedTo403() {
        var response = handler.handleAccessDenied(new AccessDeniedException("Forbidden"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }

    @Test
    void mapsDataIntegrityViolationTo409() {
        var response = handler.handleDataIntegrity(new DataIntegrityViolationException("Duplicate key"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void mapsIllegalArgumentExceptionTo400() {
        var response = handler.handleIllegalArgument(new IllegalArgumentException("Bad parameter"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).containsEntry("message", "Bad parameter");
    }

    @Test
    void mapsGenericExceptionTo500WithoutLeakingDetails() {
        var response = handler.handleGeneric(new RuntimeException("secret stack detail"));
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(response.getBody().get("message").toString()).doesNotContain("secret stack detail");
    }
}
