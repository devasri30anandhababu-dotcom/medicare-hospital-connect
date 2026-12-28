package com.medicare.hospital.service;

import com.medicare.hospital.dto.CommonDtos;
import com.medicare.hospital.entity.Department;
import com.medicare.hospital.entity.HospitalAnnouncement;
import com.medicare.hospital.entity.User;
import com.medicare.hospital.entity.enums.AnnouncementTargetRole;
import com.medicare.hospital.entity.enums.NotificationType;
import com.medicare.hospital.entity.enums.Role;
import com.medicare.hospital.exception.ResourceNotFoundException;
import com.medicare.hospital.repository.DepartmentRepository;
import com.medicare.hospital.repository.HospitalAnnouncementRepository;
import com.medicare.hospital.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class AnnouncementService {

    private final HospitalAnnouncementRepository announcementRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    public AnnouncementService(HospitalAnnouncementRepository announcementRepository,
                               DepartmentRepository departmentRepository,
                               UserRepository userRepository,
                               NotificationService notificationService,
                               AuditLogService auditLogService) {
        this.announcementRepository = announcementRepository;
        this.departmentRepository = departmentRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<CommonDtos.AnnouncementResponse> getForRole(Role role) {
        LocalDate today = LocalDate.now(AvailabilityService.IST_ZONE);
        if (role == Role.ADMIN) {
            return announcementRepository.findAllWithDetails().stream().map(this::toResponse).toList();
        }
        AnnouncementTargetRole target = switch (role) {
            case DOCTOR -> AnnouncementTargetRole.DOCTOR;
            case NURSE -> AnnouncementTargetRole.NURSE;
            default -> AnnouncementTargetRole.PATIENT;
        };
        return announcementRepository.findActiveForRole(target, today).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CommonDtos.AnnouncementResponse> getPublicAnnouncements() {
        LocalDate today = LocalDate.now(AvailabilityService.IST_ZONE);
        return announcementRepository.findActiveForRole(AnnouncementTargetRole.PATIENT, today).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public CommonDtos.AnnouncementResponse createAnnouncement(CommonDtos.AnnouncementRequest req,
                                                              Long actorId, HttpServletRequest httpReq) {
        User creator = userRepository.findById(actorId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found."));
        Department dept = null;
        if (req.departmentId() != null) {
            dept = departmentRepository.findById(req.departmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
        }

        HospitalAnnouncement a = new HospitalAnnouncement();
        a.setTitle(req.title().trim());
        a.setMessage(req.message().trim());
        a.setCategory(req.category());
        a.setTargetRole(req.targetRole());
        a.setDepartment(dept);
        a.setCreatedBy(creator);
        a.setExpiresAt(req.expiresAt());
        a.setActive(req.active() == null || req.active());
        a = announcementRepository.save(a);

        // Notify targeted roles
        String noticeTitle = "Announcement: " + a.getTitle();
        String noticeMsg = a.getMessage().length() > 140 ? a.getMessage().substring(0, 140) + "..." : a.getMessage();
        if (a.getTargetRole() == AnnouncementTargetRole.ALL) {
            notificationService.notifyRole(Role.DOCTOR, noticeTitle, noticeMsg, NotificationType.ANNOUNCEMENT, a.getId());
            notificationService.notifyRole(Role.NURSE, noticeTitle, noticeMsg, NotificationType.ANNOUNCEMENT, a.getId());
            notificationService.notifyRole(Role.PATIENT, noticeTitle, noticeMsg, NotificationType.ANNOUNCEMENT, a.getId());
        } else {
            notificationService.notifyRole(Role.valueOf(a.getTargetRole().name()),
                    noticeTitle, noticeMsg, NotificationType.ANNOUNCEMENT, a.getId());
        }

        auditLogService.log(creator, "ANNOUNCEMENT_CREATED", "ANNOUNCEMENT", a.getId().toString(),
                "Published announcement: " + a.getTitle(), httpReq);
        return toResponse(a);
    }

    @Transactional
    public void deleteAnnouncement(Long id, Long actorId, HttpServletRequest httpReq) {
        HospitalAnnouncement a = announcementRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Announcement not found."));
        a.setActive(false);
        announcementRepository.save(a);
        User actor = userRepository.findById(actorId).orElse(null);
        auditLogService.log(actor, "ANNOUNCEMENT_DEACTIVATED", "ANNOUNCEMENT", id.toString(),
                "Deactivated announcement: " + a.getTitle(), httpReq);
    }

    private CommonDtos.AnnouncementResponse toResponse(HospitalAnnouncement a) {
        return new CommonDtos.AnnouncementResponse(
                a.getId(),
                a.getTitle(),
                a.getMessage(),
                a.getCategory(),
                a.getTargetRole(),
                a.getDepartment() != null ? a.getDepartment().getId() : null,
                a.getDepartment() != null ? a.getDepartment().getName() : null,
                a.getCreatedBy().getFullName(),
                a.isActive(),
                a.getExpiresAt(),
                a.getCreatedAt()
        );
    }
}
