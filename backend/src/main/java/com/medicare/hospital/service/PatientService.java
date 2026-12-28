package com.medicare.hospital.service;

import com.medicare.hospital.dto.DoctorDtos;
import com.medicare.hospital.dto.PatientDtos;
import com.medicare.hospital.entity.PatientProfile;
import com.medicare.hospital.entity.User;
import com.medicare.hospital.entity.enums.ComputedAvailabilityStatus;
import com.medicare.hospital.entity.enums.Role;
import com.medicare.hospital.exception.ResourceNotFoundException;
import com.medicare.hospital.repository.PatientProfileRepository;
import com.medicare.hospital.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class PatientService {

    private final PatientProfileRepository patientProfileRepository;
    private final UserRepository userRepository;
    private final DoctorService doctorService;
    private final DepartmentService departmentService;
    private final AnnouncementService announcementService;
    private final AuditLogService auditLogService;

    public PatientService(PatientProfileRepository patientProfileRepository,
                          UserRepository userRepository,
                          DoctorService doctorService,
                          DepartmentService departmentService,
                          AnnouncementService announcementService,
                          AuditLogService auditLogService) {
        this.patientProfileRepository = patientProfileRepository;
        this.userRepository = userRepository;
        this.doctorService = doctorService;
        this.departmentService = departmentService;
        this.announcementService = announcementService;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public PatientDtos.PatientDashboardResponse getDashboard(Long userId) {
        PatientProfile pp = patientProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found."));
        User u = pp.getUser();

        List<DoctorDtos.PublicDoctorResponse> allDoctors = doctorService.searchPublicDoctors(null, null, null, null);
        long availableNow = allDoctors.stream()
                .filter(d -> d.availabilityStatus() == ComputedAvailabilityStatus.AVAILABLE).count();
        long onLeaveToday = allDoctors.stream()
                .filter(d -> d.availabilityStatus() == ComputedAvailabilityStatus.ON_LEAVE).count();

        var departments = departmentService.listActiveDepartments();

        return new PatientDtos.PatientDashboardResponse(
                u.getFullName(),
                u.getEmail(),
                u.getPhone(),
                pp.getGender(),
                pp.getDateOfBirth(),
                pp.getAddress(),
                pp.getBloodGroup(),
                pp.getEmergencyContact(),
                allDoctors.size(),
                availableNow,
                onLeaveToday,
                departments.size(),
                departments,
                allDoctors,
                announcementService.getForRole(Role.PATIENT),
                Instant.now()
        );
    }

    @Transactional
    public PatientDtos.PatientDashboardResponse updateProfile(Long userId,
                                                              PatientDtos.UpdatePatientProfileRequest req,
                                                              HttpServletRequest httpReq) {
        PatientProfile pp = patientProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found."));
        User u = pp.getUser();
        u.setFullName(req.fullName().trim());
        u.setPhone(req.phone().trim());
        userRepository.save(u);

        pp.setAddress(req.address().trim());
        pp.setBloodGroup(req.bloodGroup() != null && !req.bloodGroup().isBlank() ? req.bloodGroup().trim() : null);
        pp.setEmergencyContact(req.emergencyContact() != null && !req.emergencyContact().isBlank() ? req.emergencyContact().trim() : null);
        patientProfileRepository.save(pp);

        auditLogService.log(u, "PATIENT_PROFILE_UPDATED", "PATIENT_PROFILE", pp.getId().toString(),
                "Patient updated contact details", httpReq);
        return getDashboard(userId);
    }
}
