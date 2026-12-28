package com.medicare.hospital.service;

import com.medicare.hospital.dto.DoctorDtos;
import com.medicare.hospital.dto.LeaveDtos;
import com.medicare.hospital.dto.ScheduleDtos;
import com.medicare.hospital.entity.StaffProfile;
import com.medicare.hospital.entity.User;
import com.medicare.hospital.entity.enums.ComputedAvailabilityStatus;
import com.medicare.hospital.entity.enums.LeaveStatus;
import com.medicare.hospital.entity.enums.Role;
import com.medicare.hospital.entity.enums.StaffType;
import com.medicare.hospital.exception.ResourceNotFoundException;
import com.medicare.hospital.repository.DoctorScheduleRepository;
import com.medicare.hospital.repository.StaffProfileRepository;
import com.medicare.hospital.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class DoctorService {

    private final StaffProfileRepository staffProfileRepository;
    private final DoctorScheduleRepository doctorScheduleRepository;
    private final UserRepository userRepository;
    private final AvailabilityService availabilityService;
    private final LeaveService leaveService;
    private final AnnouncementService announcementService;
    private final AdminService adminService;
    private final AuditLogService auditLogService;

    public DoctorService(StaffProfileRepository staffProfileRepository,
                         DoctorScheduleRepository doctorScheduleRepository,
                         UserRepository userRepository,
                         AvailabilityService availabilityService,
                         LeaveService leaveService,
                         AnnouncementService announcementService,
                         AdminService adminService,
                         AuditLogService auditLogService) {
        this.staffProfileRepository = staffProfileRepository;
        this.doctorScheduleRepository = doctorScheduleRepository;
        this.userRepository = userRepository;
        this.availabilityService = availabilityService;
        this.leaveService = leaveService;
        this.announcementService = announcementService;
        this.adminService = adminService;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<DoctorDtos.PublicDoctorResponse> searchPublicDoctors(String query,
                                                                     Long departmentId,
                                                                     String specialization,
                                                                     ComputedAvailabilityStatus availability) {
        String q = (query != null && !query.isBlank()) ? query.trim().toLowerCase() : null;
        String spec = (specialization != null && !specialization.isBlank()) ? specialization.trim().toLowerCase() : null;

        List<StaffProfile> allPublic = staffProfileRepository.findPublicDoctors();

        return allPublic.stream()
                .filter(sp -> departmentId == null || sp.getDepartment().getId().equals(departmentId))
                .filter(sp -> spec == null || (sp.getSpecialization() != null && sp.getSpecialization().toLowerCase().contains(spec)))
                .filter(sp -> q == null ||
                        sp.getUser().getFullName().toLowerCase().contains(q) ||
                        (sp.getSpecialization() != null && sp.getSpecialization().toLowerCase().contains(q)) ||
                        sp.getDepartment().getName().toLowerCase().contains(q))
                .map(sp -> toPublicDoctorResponse(sp, allPublic))
                .filter(dto -> availability == null || dto.availabilityStatus() == availability)
                .toList();
    }

    @Transactional(readOnly = true)
    public DoctorDtos.PublicDoctorResponse getPublicDoctorById(Long doctorId) {
        StaffProfile sp = staffProfileRepository.findByIdWithDetails(doctorId)
                .filter(s -> s.getStaffType() == StaffType.DOCTOR && s.getUser().isActive() && s.isPublicDisplay())
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found."));
        List<StaffProfile> sameDept = staffProfileRepository.findPublicDoctorsByDepartment(sp.getDepartment().getId());
        return toPublicDoctorResponse(sp, sameDept);
    }

    @Transactional(readOnly = true)
    public DoctorDtos.AvailabilityResponse getDoctorAvailability(Long doctorId) {
        StaffProfile sp = staffProfileRepository.findByIdWithDetails(doctorId)
                .filter(s -> s.getStaffType() == StaffType.DOCTOR)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor not found."));
        AvailabilityService.AvailabilityResult av = availabilityService.evaluate(sp);
        return new DoctorDtos.AvailabilityResponse(
                sp.getId(),
                sp.getUser().getFullName(),
                av.status(),
                av.note(),
                av.todayTimings(),
                av.leaveStartDate(),
                av.leaveEndDate(),
                AvailabilityService.TIMEZONE_ID,
                av.evaluatedAt(),
                av.lastUpdated()
        );
    }

    @Transactional(readOnly = true)
    public DoctorDtos.DoctorDashboardResponse getDashboardForUser(Long userId) {
        StaffProfile sp = staffProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found."));
        List<ScheduleDtos.DoctorScheduleResponse> schedules = doctorScheduleRepository
                .findByStaffIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(sp.getId()).stream()
                .map(s -> new ScheduleDtos.DoctorScheduleResponse(
                        s.getId(), sp.getId(), s.getDayOfWeek(),
                        s.getStartTime(), s.getEndTime(), s.getRoomNumber(), s.isActive()
                )).toList();

        List<LeaveDtos.LeaveRequestResponse> leaves = leaveService.getMyLeaves(userId);
        long pending = leaves.stream().filter(l -> l.status() == LeaveStatus.PENDING).count();
        long approved = leaves.stream().filter(l -> l.status() == LeaveStatus.APPROVED).count();

        return new DoctorDtos.DoctorDashboardResponse(
                adminService.toStaffSummary(sp),
                schedules,
                leaves,
                pending,
                approved,
                announcementService.getForRole(Role.DOCTOR),
                Instant.now()
        );
    }

    @Transactional
    public DoctorDtos.DoctorDashboardResponse updateMyProfile(Long userId,
                                                              DoctorDtos.DoctorProfileUpdateRequest req,
                                                              HttpServletRequest httpReq) {
        StaffProfile sp = staffProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found."));
        User u = sp.getUser();
        u.setPhone(req.phone().trim());
        userRepository.save(u);

        sp.setQualification(req.qualification() != null && !req.qualification().isBlank() ? req.qualification().trim() : null);
        sp.setBio(req.bio() != null && !req.bio().isBlank() ? req.bio().trim() : null);
        sp.setProfileUpdatedAt(Instant.now());
        staffProfileRepository.save(sp);

        auditLogService.log(u, "DOCTOR_PROFILE_UPDATED", "STAFF", sp.getId().toString(),
                "Doctor updated personal profile details", httpReq);
        return getDashboardForUser(userId);
    }

    @Transactional
    public DoctorDtos.AvailabilityResponse updateMyAvailability(Long userId,
                                                                DoctorDtos.AvailabilityOverrideRequest req,
                                                                HttpServletRequest httpReq) {
        StaffProfile sp = staffProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor profile not found."));
        sp.setAdminAvailabilityStatus(req.adminAvailabilityStatus());
        sp.setProfileUpdatedAt(Instant.now());
        staffProfileRepository.save(sp);

        auditLogService.log(sp.getUser(), "DOCTOR_AVAILABILITY_UPDATED", "STAFF", sp.getId().toString(),
                "Updated availability mode to " + req.adminAvailabilityStatus(), httpReq);
        return getDoctorAvailability(sp.getId());
    }

    public DoctorDtos.PublicDoctorResponse toPublicDoctorResponse(StaffProfile sp, List<StaffProfile> pool) {
        AvailabilityService.AvailabilityResult av = availabilityService.evaluate(sp);
        List<ScheduleDtos.DoctorScheduleResponse> schedules = doctorScheduleRepository
                .findByStaffIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(sp.getId()).stream()
                .map(s -> new ScheduleDtos.DoctorScheduleResponse(
                        s.getId(), sp.getId(), s.getDayOfWeek(),
                        s.getStartTime(), s.getEndTime(), s.getRoomNumber(), s.isActive()
                )).toList();

        List<DoctorDtos.AlternativeDoctorResponse> alternatives = List.of();
        if (av.status() == ComputedAvailabilityStatus.ON_LEAVE || av.status() == ComputedAvailabilityStatus.NOT_AVAILABLE) {
            alternatives = pool.stream()
                    .filter(other -> !other.getId().equals(sp.getId()))
                    .filter(other -> other.getDepartment().getId().equals(sp.getDepartment().getId()))
                    .map(other -> {
                        AvailabilityService.AvailabilityResult otherAv = availabilityService.evaluate(other);
                        return new DoctorDtos.AlternativeDoctorResponse(
                                other.getId(),
                                other.getUser().getFullName(),
                                other.getSpecialization(),
                                other.getConsultationRoom(),
                                otherAv.todayTimings(),
                                otherAv.status()
                        );
                    })
                    .filter(alt -> alt.availabilityStatus() == ComputedAvailabilityStatus.AVAILABLE)
                    .toList();
        }

        // Strict public projection: NO email, phone, employeeCode, licenseNumber, or private remarks.
        return new DoctorDtos.PublicDoctorResponse(
                sp.getId(),
                sp.getUser().getFullName(),
                sp.getDepartment().getId(),
                sp.getDepartment().getName(),
                sp.getDepartment().getFloorLocation(),
                sp.getSpecialization(),
                sp.getQualification(),
                sp.getExperienceYears(),
                sp.getConsultationRoom(),
                sp.getBio(),
                av.status(),
                av.note(),
                av.todayTimings(),
                av.leaveStartDate(),
                av.leaveEndDate(),
                av.lastUpdated(),
                schedules,
                alternatives
        );
    }
}
