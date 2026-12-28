package com.medicare.hospital.service;

import com.medicare.hospital.dto.LeaveDtos;
import com.medicare.hospital.entity.LeaveRequest;
import com.medicare.hospital.entity.StaffProfile;
import com.medicare.hospital.entity.User;
import com.medicare.hospital.entity.enums.LeaveStatus;
import com.medicare.hospital.entity.enums.NotificationType;
import com.medicare.hospital.entity.enums.Role;
import com.medicare.hospital.exception.BadRequestException;
import com.medicare.hospital.exception.ConflictException;
import com.medicare.hospital.exception.ForbiddenException;
import com.medicare.hospital.exception.ResourceNotFoundException;
import com.medicare.hospital.repository.LeaveRequestRepository;
import com.medicare.hospital.repository.StaffProfileRepository;
import com.medicare.hospital.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
public class LeaveService {

    private final LeaveRequestRepository leaveRequestRepository;
    private final StaffProfileRepository staffProfileRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    public LeaveService(LeaveRequestRepository leaveRequestRepository,
                        StaffProfileRepository staffProfileRepository,
                        UserRepository userRepository,
                        NotificationService notificationService,
                        AuditLogService auditLogService) {
        this.leaveRequestRepository = leaveRequestRepository;
        this.staffProfileRepository = staffProfileRepository;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public LeaveDtos.LeaveRequestResponse submitLeave(Long userId, LeaveDtos.CreateLeaveRequest req,
                                                      HttpServletRequest httpReq) {
        StaffProfile staff = staffProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff profile not found for this account."));

        LocalDate today = LocalDate.now(AvailabilityService.IST_ZONE);
        if (req.startDate().isBefore(today)) {
            throw new BadRequestException("Leave start date cannot be in the past.");
        }
        if (req.endDate().isBefore(req.startDate())) {
            throw new BadRequestException("Leave end date cannot be before the start date.");
        }
        if (leaveRequestRepository.existsOverlappingApprovedLeave(
                staff.getId(), req.startDate(), req.endDate(), null)) {
            throw new ConflictException("You already have an approved leave overlapping these dates.");
        }

        LeaveRequest lr = new LeaveRequest();
        lr.setStaff(staff);
        lr.setLeaveType(req.leaveType());
        lr.setStartDate(req.startDate());
        lr.setEndDate(req.endDate());
        lr.setReason(req.reason().trim());
        lr.setStatus(LeaveStatus.PENDING);
        lr = leaveRequestRepository.save(lr);

        // Notify all admins
        notificationService.notifyRole(
                Role.ADMIN,
                "New Leave Request",
                staff.getUser().getFullName() + " (" + staff.getStaffType() + ") requested " +
                        req.leaveType() + " leave from " + req.startDate() + " to " + req.endDate() + ".",
                NotificationType.LEAVE,
                lr.getId()
        );

        auditLogService.log(staff.getUser(), "LEAVE_SUBMITTED", "LEAVE_REQUEST", lr.getId().toString(),
                "Submitted " + req.leaveType() + " leave (" + req.startDate() + " to " + req.endDate() + ")", httpReq);

        return toResponse(lr);
    }

    @Transactional(readOnly = true)
    public List<LeaveDtos.LeaveRequestResponse> getMyLeaves(Long userId) {
        StaffProfile staff = staffProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Staff profile not found."));
        return leaveRequestRepository.findByStaffIdOrderByCreatedAtDesc(staff.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<LeaveDtos.LeaveRequestResponse> listAllLeaves(LeaveStatus status) {
        List<LeaveRequest> list = (status == null)
                ? leaveRequestRepository.findAllWithDetails()
                : leaveRequestRepository.findByStatusWithDetails(status);
        return list.stream().map(this::toResponse).toList();
    }

    @Transactional
    public LeaveDtos.LeaveRequestResponse approveLeave(Long leaveId, Long adminUserId,
                                                       String remarks, HttpServletRequest httpReq) {
        LeaveRequest lr = leaveRequestRepository.findById(leaveId)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found."));
        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found."));

        // Prevent self-approval under any circumstances
        if (lr.getStaff().getUser().getId().equals(adminUserId)) {
            throw new ForbiddenException("You cannot approve your own leave request.");
        }
        if (lr.getStatus() != LeaveStatus.PENDING) {
            throw new BadRequestException("Only pending leave requests can be approved.");
        }
        if (leaveRequestRepository.existsOverlappingApprovedLeave(
                lr.getStaff().getId(), lr.getStartDate(), lr.getEndDate(), lr.getId())) {
            throw new ConflictException("This request overlaps with an already approved leave for this staff member.");
        }

        lr.setStatus(LeaveStatus.APPROVED);
        lr.setAdminRemarks(remarks != null && !remarks.isBlank() ? remarks.trim() : "Approved by administration.");
        lr.setReviewedBy(admin);
        lr.setReviewedAt(Instant.now());
        lr = leaveRequestRepository.save(lr);

        // Update staff profile timestamp so patient-facing lastUpdated refreshes
        StaffProfile staff = lr.getStaff();
        staff.setProfileUpdatedAt(Instant.now());
        staffProfileRepository.save(staff);

        notificationService.notifyUser(
                staff.getUser(),
                "Leave Request Approved",
                "Your " + lr.getLeaveType() + " leave (" + lr.getStartDate() + " to " + lr.getEndDate() + ") has been approved.",
                NotificationType.LEAVE,
                lr.getId()
        );

        auditLogService.log(admin, "LEAVE_APPROVED", "LEAVE_REQUEST", lr.getId().toString(),
                "Approved leave for " + staff.getUser().getFullName() + " (" + lr.getStartDate() + " to " + lr.getEndDate() + ")", httpReq);

        return toResponse(lr);
    }

    @Transactional
    public LeaveDtos.LeaveRequestResponse rejectLeave(Long leaveId, Long adminUserId,
                                                      String remarks, HttpServletRequest httpReq) {
        LeaveRequest lr = leaveRequestRepository.findById(leaveId)
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found."));
        User admin = userRepository.findById(adminUserId)
                .orElseThrow(() -> new ResourceNotFoundException("Admin user not found."));

        if (lr.getStaff().getUser().getId().equals(adminUserId)) {
            throw new ForbiddenException("You cannot reject your own leave request.");
        }
        if (lr.getStatus() != LeaveStatus.PENDING) {
            throw new BadRequestException("Only pending leave requests can be rejected.");
        }

        lr.setStatus(LeaveStatus.REJECTED);
        lr.setAdminRemarks(remarks != null && !remarks.isBlank() ? remarks.trim() : "Rejected by administration.");
        lr.setReviewedBy(admin);
        lr.setReviewedAt(Instant.now());
        lr = leaveRequestRepository.save(lr);

        notificationService.notifyUser(
                lr.getStaff().getUser(),
                "Leave Request Rejected",
                "Your " + lr.getLeaveType() + " leave (" + lr.getStartDate() + " to " + lr.getEndDate() + ") was rejected. Remarks: " + lr.getAdminRemarks(),
                NotificationType.LEAVE,
                lr.getId()
        );

        auditLogService.log(admin, "LEAVE_REJECTED", "LEAVE_REQUEST", lr.getId().toString(),
                "Rejected leave for " + lr.getStaff().getUser().getFullName() + " (" + lr.getStartDate() + " to " + lr.getEndDate() + ")", httpReq);

        return toResponse(lr);
    }

    public LeaveDtos.LeaveRequestResponse toResponse(LeaveRequest lr) {
        StaffProfile s = lr.getStaff();
        return new LeaveDtos.LeaveRequestResponse(
                lr.getId(),
                s.getId(),
                s.getEmployeeCode(),
                s.getUser().getFullName(),
                s.getStaffType(),
                s.getDepartment().getName(),
                lr.getLeaveType(),
                lr.getStartDate(),
                lr.getEndDate(),
                lr.getReason(),
                lr.getStatus(),
                lr.getAdminRemarks(),
                lr.getReviewedBy() != null ? lr.getReviewedBy().getFullName() : null,
                lr.getReviewedAt(),
                lr.getCreatedAt()
        );
    }
}
