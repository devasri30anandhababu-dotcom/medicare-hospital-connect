package com.medicare.hospital.controller;

import com.medicare.hospital.dto.DoctorDtos;
import com.medicare.hospital.dto.LeaveDtos;
import com.medicare.hospital.entity.enums.ComputedAvailabilityStatus;
import com.medicare.hospital.security.SecurityUtils;
import com.medicare.hospital.service.DoctorService;
import com.medicare.hospital.service.LeaveService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/doctors")
public class DoctorController {

    private final DoctorService doctorService;
    private final LeaveService leaveService;

    public DoctorController(DoctorService doctorService, LeaveService leaveService) {
        this.doctorService = doctorService;
        this.leaveService = leaveService;
    }

    // ---- Public Doctor Directory ----
    @GetMapping
    public List<DoctorDtos.PublicDoctorResponse> searchDoctors(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String specialization,
            @RequestParam(required = false) ComputedAvailabilityStatus availability) {
        return doctorService.searchPublicDoctors(q, departmentId, specialization, availability);
    }

    @GetMapping("/{id}")
    public DoctorDtos.PublicDoctorResponse getDoctor(@PathVariable Long id) {
        return doctorService.getPublicDoctorById(id);
    }

    @GetMapping("/{id}/availability")
    public DoctorDtos.AvailabilityResponse getAvailability(@PathVariable Long id) {
        return doctorService.getDoctorAvailability(id);
    }

    // ---- Doctor Dashboard (ROLE_DOCTOR) ----
    @GetMapping("/me/dashboard")
    public DoctorDtos.DoctorDashboardResponse getMyDashboard() {
        return doctorService.getDashboardForUser(SecurityUtils.getCurrentUserId());
    }

    @PutMapping("/me/profile")
    public DoctorDtos.DoctorDashboardResponse updateMyProfile(
            @Valid @RequestBody DoctorDtos.DoctorProfileUpdateRequest request,
            HttpServletRequest httpReq) {
        return doctorService.updateMyProfile(SecurityUtils.getCurrentUserId(), request, httpReq);
    }

    @PutMapping("/me/availability")
    public DoctorDtos.AvailabilityResponse updateMyAvailability(
            @Valid @RequestBody DoctorDtos.AvailabilityOverrideRequest request,
            HttpServletRequest httpReq) {
        return doctorService.updateMyAvailability(SecurityUtils.getCurrentUserId(), request, httpReq);
    }

    @PostMapping("/leave-requests")
    public ResponseEntity<LeaveDtos.LeaveRequestResponse> applyLeave(
            @Valid @RequestBody LeaveDtos.CreateLeaveRequest request,
            HttpServletRequest httpReq) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(leaveService.submitLeave(SecurityUtils.getCurrentUserId(), request, httpReq));
    }

    @GetMapping("/leave-requests")
    public List<LeaveDtos.LeaveRequestResponse> getMyLeaves() {
        return leaveService.getMyLeaves(SecurityUtils.getCurrentUserId());
    }
}
