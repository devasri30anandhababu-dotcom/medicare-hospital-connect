package com.medicare.hospital.controller;

import com.medicare.hospital.dto.DepartmentDtos;
import com.medicare.hospital.dto.DoctorDtos;
import com.medicare.hospital.dto.PatientDtos;
import com.medicare.hospital.entity.enums.ComputedAvailabilityStatus;
import com.medicare.hospital.security.SecurityUtils;
import com.medicare.hospital.service.DepartmentService;
import com.medicare.hospital.service.DoctorService;
import com.medicare.hospital.service.PatientService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/patients")
public class PatientController {

    private final PatientService patientService;
    private final DoctorService doctorService;
    private final DepartmentService departmentService;

    public PatientController(PatientService patientService,
                             DoctorService doctorService,
                             DepartmentService departmentService) {
        this.patientService = patientService;
        this.doctorService = doctorService;
        this.departmentService = departmentService;
    }

    @GetMapping("/dashboard")
    public PatientDtos.PatientDashboardResponse getDashboard() {
        return patientService.getDashboard(SecurityUtils.getCurrentUserId());
    }

    @PutMapping("/profile")
    public PatientDtos.PatientDashboardResponse updateProfile(
            @Valid @RequestBody PatientDtos.UpdatePatientProfileRequest request,
            HttpServletRequest httpReq) {
        return patientService.updateProfile(SecurityUtils.getCurrentUserId(), request, httpReq);
    }

    @GetMapping("/doctors")
    public List<DoctorDtos.PublicDoctorResponse> searchDoctors(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) String specialization,
            @RequestParam(required = false) ComputedAvailabilityStatus availability) {
        return doctorService.searchPublicDoctors(q, departmentId, specialization, availability);
    }

    @GetMapping("/departments")
    public List<DepartmentDtos.DepartmentResponse> listDepartments() {
        return departmentService.listActiveDepartments();
    }
}
