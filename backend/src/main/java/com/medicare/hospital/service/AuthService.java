package com.medicare.hospital.service;

import com.medicare.hospital.dto.AuthDtos;
import com.medicare.hospital.entity.PatientProfile;
import com.medicare.hospital.entity.StaffProfile;
import com.medicare.hospital.entity.User;
import com.medicare.hospital.entity.enums.Role;
import com.medicare.hospital.exception.BadRequestException;
import com.medicare.hospital.exception.ConflictException;
import com.medicare.hospital.repository.PatientProfileRepository;
import com.medicare.hospital.repository.StaffProfileRepository;
import com.medicare.hospital.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PatientProfileRepository patientProfileRepository;
    private final StaffProfileRepository staffProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final AuditLogService auditLogService;
    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    public AuthService(UserRepository userRepository,
                       PatientProfileRepository patientProfileRepository,
                       StaffProfileRepository staffProfileRepository,
                       PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager,
                       AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.patientProfileRepository = patientProfileRepository;
        this.staffProfileRepository = staffProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public AuthDtos.UserSessionResponse registerPatient(AuthDtos.PatientRegisterRequest req,
                                                        HttpServletRequest httpReq) {
        if (!req.password().equals(req.confirmPassword())) {
            throw new BadRequestException("Password and confirm password do not match.");
        }
        String normalizedEmail = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email address already exists.");
        }

        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPhone(req.phone().trim());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        // Public registration is strictly restricted to PATIENT role.
        user.setRole(Role.PATIENT);
        user.setActive(true);
        user = userRepository.save(user);

        PatientProfile profile = new PatientProfile();
        profile.setUser(user);
        profile.setGender(req.gender());
        profile.setDateOfBirth(req.dateOfBirth());
        profile.setAddress(req.address().trim());
        profile.setBloodGroup(emptyToNull(req.bloodGroup()));
        profile.setEmergencyContact(emptyToNull(req.emergencyContact()));
        patientProfileRepository.save(profile);

        auditLogService.log(user, "PATIENT_REGISTERED", "USER", user.getId().toString(),
                "New patient account registered: " + user.getEmail(), httpReq);

        return buildSessionResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserSessionResponse login(AuthDtos.LoginRequest req,
                                              HttpServletRequest httpReq,
                                              HttpServletResponse httpRes) {
        String normalizedEmail = req.email().trim().toLowerCase();
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, req.password())
        );

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, httpReq, httpRes);

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new BadRequestException("Unable to load user account."));

        auditLogService.log(user, "USER_LOGIN", "USER", user.getId().toString(),
                "Successful login as " + user.getRole().name(), httpReq);

        return buildSessionResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserSessionResponse getCurrentSession(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BadRequestException("User session not found."));
        return buildSessionResponse(user);
    }

    public AuthDtos.UserSessionResponse buildSessionResponse(User user) {
        Long staffId = null;
        String employeeCode = null;
        Long departmentId = null;
        String departmentName = null;
        String specialization = null;

        if (user.getRole() == Role.DOCTOR || user.getRole() == Role.NURSE) {
            Optional<StaffProfile> optStaff = staffProfileRepository.findByUserId(user.getId());
            if (optStaff.isPresent()) {
                StaffProfile sp = optStaff.get();
                staffId = sp.getId();
                employeeCode = sp.getEmployeeCode();
                departmentId = sp.getDepartment().getId();
                departmentName = sp.getDepartment().getName();
                specialization = sp.getSpecialization();
            }
        }

        String redirectUrl = switch (user.getRole()) {
            case ADMIN -> "admin-dashboard.html";
            case DOCTOR -> "doctor-dashboard.html";
            case NURSE -> "nurse-dashboard.html";
            case PATIENT -> "patient-dashboard.html";
        };

        return new AuthDtos.UserSessionResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhone(),
                user.getRole(),
                staffId,
                employeeCode,
                departmentId,
                departmentName,
                specialization,
                redirectUrl
        );
    }

    private String emptyToNull(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }
}
