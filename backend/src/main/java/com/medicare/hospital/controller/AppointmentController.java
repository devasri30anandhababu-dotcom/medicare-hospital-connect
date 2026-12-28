package com.medicare.hospital.controller;

import com.medicare.hospital.dto.AppointmentDtos;
import com.medicare.hospital.security.SecurityUtils;
import com.medicare.hospital.service.AppointmentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping
    @PreAuthorize("hasRole('PATIENT')")
    public ResponseEntity<AppointmentDtos.AppointmentResponse> book(
            @Valid @RequestBody AppointmentDtos.BookAppointmentRequest request,
            HttpServletRequest httpReq) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(appointmentService.bookAppointment(SecurityUtils.getCurrentUserId(), request, httpReq));
    }

    @GetMapping("/patient")
    @PreAuthorize("hasRole('PATIENT')")
    public List<AppointmentDtos.AppointmentResponse> myPatientAppointments() {
        return appointmentService.getMyPatientAppointments(SecurityUtils.getCurrentUserId());
    }

    @GetMapping("/doctor")
    @PreAuthorize("hasRole('DOCTOR')")
    public List<AppointmentDtos.AppointmentResponse> myDoctorAppointments() {
        return appointmentService.getMyDoctorAppointments(SecurityUtils.getCurrentUserId());
    }

    @PutMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('PATIENT','DOCTOR')")
    public AppointmentDtos.AppointmentResponse cancel(@PathVariable Long id, HttpServletRequest httpReq) {
        return appointmentService.cancelAppointment(id, SecurityUtils.getCurrentUserId(), httpReq);
    }

    @PutMapping("/{id}/complete")
    @PreAuthorize("hasRole('DOCTOR')")
    public AppointmentDtos.AppointmentResponse complete(
            @PathVariable Long id,
            @RequestBody(required = false) AppointmentDtos.UpdateAppointmentStatusRequest request,
            HttpServletRequest httpReq) {
        String notes = request != null ? request.doctorNotes() : null;
        return appointmentService.completeAppointment(id, SecurityUtils.getCurrentUserId(), notes, httpReq);
    }
}
