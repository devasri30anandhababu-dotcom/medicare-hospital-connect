package com.medicare.hospital.service;

import com.medicare.hospital.dto.AdminDtos;
import com.medicare.hospital.dto.ScheduleDtos;
import com.medicare.hospital.entity.*;
import com.medicare.hospital.entity.enums.*;
import com.medicare.hospital.exception.BadRequestException;
import com.medicare.hospital.exception.ConflictException;
import com.medicare.hospital.exception.ResourceNotFoundException;
import com.medicare.hospital.repository.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final StaffProfileRepository staffProfileRepository;
    private final PatientProfileRepository patientProfileRepository;
    private final DoctorScheduleRepository doctorScheduleRepository;
    private final NurseScheduleRepository nurseScheduleRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final AvailabilityService availabilityService;
    private final LeaveService leaveService;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private final PasswordEncoder passwordEncoder;

    public AdminService(UserRepository userRepository,
                        DepartmentRepository departmentRepository,
                        StaffProfileRepository staffProfileRepository,
                        PatientProfileRepository patientProfileRepository,
                        DoctorScheduleRepository doctorScheduleRepository,
                        NurseScheduleRepository nurseScheduleRepository,
                        LeaveRequestRepository leaveRequestRepository,
                        AvailabilityService availabilityService,
                        LeaveService leaveService,
                        AuditLogService auditLogService,
                        NotificationService notificationService,
                        PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.staffProfileRepository = staffProfileRepository;
        this.patientProfileRepository = patientProfileRepository;
        this.doctorScheduleRepository = doctorScheduleRepository;
        this.nurseScheduleRepository = nurseScheduleRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.availabilityService = availabilityService;
        this.leaveService = leaveService;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public AdminDtos.AdminDashboardResponse getDashboard() {
        List<StaffProfile> allStaff = staffProfileRepository.findAllWithDetails();
        List<StaffProfile> doctors = allStaff.stream().filter(s -> s.getStaffType() == StaffType.DOCTOR).toList();
        List<StaffProfile> nurses = allStaff.stream().filter(s -> s.getStaffType() == StaffType.NURSE).toList();

        long activeDoctors = doctors.stream().filter(s -> s.getUser().isActive()).count();
        long activeNurses = nurses.stream().filter(s -> s.getUser().isActive()).count();
        long availableDoctors = 0, onLeaveDoctors = 0, notAvailableDoctors = 0, notOnDutyDoctors = 0;

        Map<Long, long[]> deptCounts = new LinkedHashMap<>();
        for (Department d : departmentRepository.findByActiveTrueOrderByNameAsc()) {
            deptCounts.put(d.getId(), new long[]{0, 0, 0}); // doctors, nurses, availableDoctors
        }

        for (StaffProfile doc : doctors) {
            AvailabilityService.AvailabilityResult av = availabilityService.evaluate(doc);
            if (doc.getUser().isActive()) {
                switch (av.status()) {
                    case AVAILABLE -> availableDoctors++;
                    case ON_LEAVE -> onLeaveDoctors++;
                    case NOT_AVAILABLE -> notAvailableDoctors++;
                    case NOT_ON_DUTY -> notOnDutyDoctors++;
                }
            }
            long[] arr = deptCounts.get(doc.getDepartment().getId());
            if (arr != null && doc.getUser().isActive()) {
                arr[0]++;
                if (av.status() == ComputedAvailabilityStatus.AVAILABLE) {
                    arr[2]++;
                }
            }
        }
        for (StaffProfile nurse : nurses) {
            long[] arr = deptCounts.get(nurse.getDepartment().getId());
            if (arr != null && nurse.getUser().isActive()) {
                arr[1]++;
            }
        }

        List<AdminDtos.DepartmentCount> deptBreakdown = new ArrayList<>();
        for (Department d : departmentRepository.findByActiveTrueOrderByNameAsc()) {
            long[] arr = deptCounts.getOrDefault(d.getId(), new long[]{0, 0, 0});
            deptBreakdown.add(new AdminDtos.DepartmentCount(d.getId(), d.getName(), arr[0], arr[1], arr[2]));
        }

        var pendingLeaves = leaveService.listAllLeaves(LeaveStatus.PENDING);

        return new AdminDtos.AdminDashboardResponse(
                doctors.size(),
                activeDoctors,
                nurses.size(),
                activeNurses,
                userRepository.countByRole(Role.PATIENT),
                availableDoctors,
                onLeaveDoctors,
                notAvailableDoctors,
                notOnDutyDoctors,
                leaveRequestRepository.countByStatus(LeaveStatus.PENDING),
                departmentRepository.findByActiveTrueOrderByNameAsc().size(),
                deptBreakdown,
                pendingLeaves.stream().limit(8).toList(),
                auditLogService.getRecentLogs().stream().limit(12).toList(),
                Instant.now()
        );
    }

    @Transactional
    public AdminDtos.StaffSummaryResponse createDoctor(AdminDtos.CreateDoctorRequest req,
                                                       Long adminUserId, HttpServletRequest httpReq) {
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists.");
        }
        Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));

        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(email);
        user.setPhone(req.phone().trim());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole(Role.DOCTOR);
        user.setActive(true);
        user = userRepository.save(user);

        StaffProfile sp = new StaffProfile();
        sp.setUser(user);
        sp.setEmployeeCode(generateEmployeeCode("DOC"));
        sp.setStaffType(StaffType.DOCTOR);
        sp.setDepartment(dept);
        sp.setSpecialization(req.specialization().trim());
        sp.setQualification(emptyToNull(req.qualification()));
        sp.setExperienceYears(req.experienceYears());
        sp.setLicenseNumber(emptyToNull(req.licenseNumber()));
        sp.setConsultationRoom(emptyToNull(req.consultationRoom()));
        sp.setBio(emptyToNull(req.bio()));
        sp.setPublicDisplay(req.publicDisplay() == null || req.publicDisplay());
        sp.setAdminAvailabilityStatus(req.adminAvailabilityStatus() != null
                ? req.adminAvailabilityStatus() : AdminAvailabilityStatus.AUTO);
        sp = staffProfileRepository.save(sp);

        User admin = userRepository.findById(adminUserId).orElse(null);
        auditLogService.log(admin, "DOCTOR_CREATED", "STAFF", sp.getId().toString(),
                "Created doctor " + user.getFullName() + " (" + sp.getEmployeeCode() + ") in " + dept.getName(), httpReq);

        return toStaffSummary(sp);
    }

    @Transactional
    public AdminDtos.StaffSummaryResponse updateDoctor(Long staffId, AdminDtos.UpdateDoctorRequest req,
                                                       Long adminUserId, HttpServletRequest httpReq) {
        StaffProfile sp = staffProfileRepository.findByIdWithDetails(staffId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found."));
        if (sp.getStaffType() != StaffType.DOCTOR) {
            throw new BadRequestException("Requested staff member is not a doctor.");
        }
        Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));

        User u = sp.getUser();
        u.setFullName(req.fullName().trim());
        u.setPhone(req.phone().trim());
        if (req.active() != null) {
            u.setActive(req.active());
        }
        userRepository.save(u);

        sp.setDepartment(dept);
        sp.setSpecialization(req.specialization().trim());
        sp.setQualification(emptyToNull(req.qualification()));
        sp.setExperienceYears(req.experienceYears());
        sp.setLicenseNumber(emptyToNull(req.licenseNumber()));
        sp.setConsultationRoom(emptyToNull(req.consultationRoom()));
        sp.setBio(emptyToNull(req.bio()));
        if (req.publicDisplay() != null) {
            sp.setPublicDisplay(req.publicDisplay());
        }
        if (req.adminAvailabilityStatus() != null) {
            sp.setAdminAvailabilityStatus(req.adminAvailabilityStatus());
        }
        sp.setProfileUpdatedAt(Instant.now());
        sp = staffProfileRepository.save(sp);

        User admin = userRepository.findById(adminUserId).orElse(null);
        auditLogService.log(admin, "DOCTOR_UPDATED", "STAFF", sp.getId().toString(),
                "Updated doctor " + u.getFullName() + " (active=" + u.isActive() + ")", httpReq);

        return toStaffSummary(sp);
    }

    @Transactional
    public void deactivateStaff(Long staffId, Long adminUserId, HttpServletRequest httpReq) {
        StaffProfile sp = staffProfileRepository.findByIdWithDetails(staffId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff profile not found."));
        User u = sp.getUser();
        u.setActive(false);
        userRepository.save(u);
        sp.setProfileUpdatedAt(Instant.now());
        staffProfileRepository.save(sp);

        User admin = userRepository.findById(adminUserId).orElse(null);
        auditLogService.log(admin, "STAFF_DEACTIVATED", "STAFF", sp.getId().toString(),
                "Deactivated " + sp.getStaffType() + " " + u.getFullName(), httpReq);
    }

    @Transactional
    public AdminDtos.StaffSummaryResponse createNurse(AdminDtos.CreateNurseRequest req,
                                                      Long adminUserId, HttpServletRequest httpReq) {
        String email = req.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists.");
        }
        Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));

        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(email);
        user.setPhone(req.phone().trim());
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole(Role.NURSE);
        user.setActive(true);
        user = userRepository.save(user);

        StaffProfile sp = new StaffProfile();
        sp.setUser(user);
        sp.setEmployeeCode(generateEmployeeCode("NRS"));
        sp.setStaffType(StaffType.NURSE);
        sp.setDepartment(dept);
        sp.setSpecialization("Nursing Care");
        sp.setQualification(emptyToNull(req.qualification()));
        sp.setExperienceYears(req.experienceYears());
        sp.setLicenseNumber(emptyToNull(req.licenseNumber()));
        sp.setBio(emptyToNull(req.bio()));
        sp.setPublicDisplay(false);
        sp = staffProfileRepository.save(sp);

        User admin = userRepository.findById(adminUserId).orElse(null);
        auditLogService.log(admin, "NURSE_CREATED", "STAFF", sp.getId().toString(),
                "Created nurse " + user.getFullName() + " (" + sp.getEmployeeCode() + ") in " + dept.getName(), httpReq);

        return toStaffSummary(sp);
    }

    @Transactional
    public AdminDtos.StaffSummaryResponse updateNurse(Long staffId, AdminDtos.UpdateNurseRequest req,
                                                      Long adminUserId, HttpServletRequest httpReq) {
        StaffProfile sp = staffProfileRepository.findByIdWithDetails(staffId)
                .orElseThrow(() -> new ResourceNotFoundException("Nurse profile not found."));
        if (sp.getStaffType() != StaffType.NURSE) {
            throw new BadRequestException("Requested staff member is not a nurse.");
        }
        Department dept = departmentRepository.findById(req.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));

        User u = sp.getUser();
        u.setFullName(req.fullName().trim());
        u.setPhone(req.phone().trim());
        if (req.active() != null) {
            u.setActive(req.active());
        }
        userRepository.save(u);

        sp.setDepartment(dept);
        sp.setQualification(emptyToNull(req.qualification()));
        sp.setExperienceYears(req.experienceYears());
        sp.setLicenseNumber(emptyToNull(req.licenseNumber()));
        sp.setBio(emptyToNull(req.bio()));
        sp.setProfileUpdatedAt(Instant.now());
        sp = staffProfileRepository.save(sp);

        User admin = userRepository.findById(adminUserId).orElse(null);
        auditLogService.log(admin, "NURSE_UPDATED", "STAFF", sp.getId().toString(),
                "Updated nurse " + u.getFullName() + " (active=" + u.isActive() + ")", httpReq);

        return toStaffSummary(sp);
    }

    @Transactional(readOnly = true)
    public List<AdminDtos.StaffSummaryResponse> listDoctors() {
        return staffProfileRepository.findByStaffTypeWithDetails(StaffType.DOCTOR).stream()
                .map(this::toStaffSummary).toList();
    }

    @Transactional(readOnly = true)
    public List<AdminDtos.StaffSummaryResponse> listAllStaff() {
        return staffProfileRepository.findAllWithDetails().stream()
                .map(this::toStaffSummary).toList();
    }

    @Transactional(readOnly = true)
    public List<AdminDtos.AdminPatientResponse> listPatients() {
        return patientProfileRepository.findAllWithUserOrderByCreatedAtDesc().stream()
                .map(p -> new AdminDtos.AdminPatientResponse(
                        p.getId(),
                        p.getUser().getId(),
                        p.getUser().getFullName(),
                        p.getUser().getEmail(),
                        p.getUser().getPhone(),
                        p.getGender().name(),
                        p.getDateOfBirth(),
                        p.getAddress(),
                        p.getBloodGroup(),
                        p.getEmergencyContact(),
                        p.getUser().isActive(),
                        p.getCreatedAt()
                )).toList();
    }

    @Transactional(readOnly = true)
    public List<ScheduleDtos.DoctorScheduleResponse> getDoctorSchedules(Long staffId) {
        return doctorScheduleRepository.findByStaffIdOrderByDayOfWeekAscStartTimeAsc(staffId).stream()
                .map(s -> new ScheduleDtos.DoctorScheduleResponse(
                        s.getId(), s.getStaff().getId(), s.getDayOfWeek(),
                        s.getStartTime(), s.getEndTime(), s.getRoomNumber(), s.isActive()
                )).toList();
    }

    @Transactional
    public ScheduleDtos.DoctorScheduleResponse addDoctorSchedule(Long staffId,
                                                                 ScheduleDtos.DoctorScheduleRequest req,
                                                                 Long adminUserId,
                                                                 HttpServletRequest httpReq) {
        StaffProfile sp = staffProfileRepository.findByIdWithDetails(staffId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found."));
        if (sp.getStaffType() != StaffType.DOCTOR) {
            throw new BadRequestException("Schedule can only be added for doctors here.");
        }
        if (!req.endTime().isAfter(req.startTime())) {
            throw new BadRequestException("End time must be after start time.");
        }
        DoctorSchedule ds = new DoctorSchedule();
        ds.setStaff(sp);
        ds.setDayOfWeek(req.dayOfWeek());
        ds.setStartTime(req.startTime());
        ds.setEndTime(req.endTime());
        ds.setRoomNumber(emptyToNull(req.roomNumber()) != null ? req.roomNumber().trim() : sp.getConsultationRoom());
        ds.setActive(req.active() == null || req.active());
        ds = doctorScheduleRepository.save(ds);

        sp.setProfileUpdatedAt(Instant.now());
        staffProfileRepository.save(sp);

        notificationService.notifyUser(sp.getUser(), "Schedule Updated",
                "Consultation timing added for " + req.dayOfWeek() + ": " + req.startTime() + " - " + req.endTime(),
                NotificationType.SCHEDULE, ds.getId());

        User admin = userRepository.findById(adminUserId).orElse(null);
        auditLogService.log(admin, "DOCTOR_SCHEDULE_ADDED", "DOCTOR_SCHEDULE", ds.getId().toString(),
                "Added schedule for " + sp.getUser().getFullName() + " on " + req.dayOfWeek(), httpReq);

        return new ScheduleDtos.DoctorScheduleResponse(
                ds.getId(), sp.getId(), ds.getDayOfWeek(),
                ds.getStartTime(), ds.getEndTime(), ds.getRoomNumber(), ds.isActive());
    }

    @Transactional
    public void deleteDoctorSchedule(Long scheduleId, Long adminUserId, HttpServletRequest httpReq) {
        DoctorSchedule ds = doctorScheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Schedule entry not found."));
        doctorScheduleRepository.delete(ds);
        User admin = userRepository.findById(adminUserId).orElse(null);
        auditLogService.log(admin, "DOCTOR_SCHEDULE_DELETED", "DOCTOR_SCHEDULE", scheduleId.toString(),
                "Deleted doctor schedule entry", httpReq);
    }

    @Transactional(readOnly = true)
    public List<ScheduleDtos.NurseScheduleResponse> getNurseSchedules(Long staffId) {
        return nurseScheduleRepository.findByStaffIdOrderByDayOfWeekAscStartTimeAsc(staffId).stream()
                .map(s -> new ScheduleDtos.NurseScheduleResponse(
                        s.getId(), s.getStaff().getId(), s.getDayOfWeek(),
                        s.getShiftName(), s.getStartTime(), s.getEndTime(), s.getWardName(), s.isActive()
                )).toList();
    }

    @Transactional
    public ScheduleDtos.NurseScheduleResponse addNurseSchedule(Long staffId,
                                                               ScheduleDtos.NurseScheduleRequest req,
                                                               Long adminUserId,
                                                               HttpServletRequest httpReq) {
        StaffProfile sp = staffProfileRepository.findByIdWithDetails(staffId)
                .orElseThrow(() -> new ResourceNotFoundException("Nurse not found."));
        if (sp.getStaffType() != StaffType.NURSE) {
            throw new BadRequestException("Shift schedule can only be added for nurses here.");
        }
        NurseSchedule ns = new NurseSchedule();
        ns.setStaff(sp);
        ns.setDayOfWeek(req.dayOfWeek());
        ns.setShiftName(req.shiftName());
        ns.setStartTime(req.startTime());
        ns.setEndTime(req.endTime());
        ns.setWardName(req.wardName().trim());
        ns.setActive(req.active() == null || req.active());
        ns = nurseScheduleRepository.save(ns);

        notificationService.notifyUser(sp.getUser(), "Duty Shift Assigned",
                req.shiftName() + " shift assigned on " + req.dayOfWeek() + " (" + req.wardName() + ").",
                NotificationType.SCHEDULE, ns.getId());

        User admin = userRepository.findById(adminUserId).orElse(null);
        auditLogService.log(admin, "NURSE_SCHEDULE_ADDED", "NURSE_SCHEDULE", ns.getId().toString(),
                "Added nurse shift for " + sp.getUser().getFullName() + " on " + req.dayOfWeek(), httpReq);

        return new ScheduleDtos.NurseScheduleResponse(
                ns.getId(), sp.getId(), ns.getDayOfWeek(),
                ns.getShiftName(), ns.getStartTime(), ns.getEndTime(), ns.getWardName(), ns.isActive());
    }

    @Transactional
    public void deleteNurseSchedule(Long scheduleId, Long adminUserId, HttpServletRequest httpReq) {
        NurseSchedule ns = nurseScheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new ResourceNotFoundException("Nurse schedule entry not found."));
        nurseScheduleRepository.delete(ns);
        User admin = userRepository.findById(adminUserId).orElse(null);
        auditLogService.log(admin, "NURSE_SCHEDULE_DELETED", "NURSE_SCHEDULE", scheduleId.toString(),
                "Deleted nurse schedule entry", httpReq);
    }

    public AdminDtos.StaffSummaryResponse toStaffSummary(StaffProfile sp) {
        AvailabilityService.AvailabilityResult av = availabilityService.evaluate(sp);
        return new AdminDtos.StaffSummaryResponse(
                sp.getId(),
                sp.getUser().getId(),
                sp.getEmployeeCode(),
                sp.getStaffType(),
                sp.getUser().getFullName(),
                sp.getUser().getEmail(),
                sp.getUser().getPhone(),
                sp.getDepartment().getId(),
                sp.getDepartment().getName(),
                sp.getSpecialization(),
                sp.getQualification(),
                sp.getExperienceYears(),
                sp.getLicenseNumber(),
                sp.getConsultationRoom(),
                sp.getBio(),
                sp.isPublicDisplay(),
                sp.getUser().isActive(),
                sp.getAdminAvailabilityStatus(),
                av.status(),
                av.note(),
                av.lastUpdated()
        );
    }

    private String generateEmployeeCode(String prefix) {
        String code;
        int attempts = 0;
        do {
            int num = 1000 + new Random().nextInt(9000);
            code = prefix + "-" + num;
            attempts++;
        } while (staffProfileRepository.existsByEmployeeCodeIgnoreCase(code) && attempts < 20);
        return code;
    }

    private String emptyToNull(String val) {
        return (val == null || val.isBlank()) ? null : val.trim();
    }
}
