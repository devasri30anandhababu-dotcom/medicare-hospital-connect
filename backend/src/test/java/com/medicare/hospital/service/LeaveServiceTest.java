package com.medicare.hospital.service;

import com.medicare.hospital.dto.LeaveDtos;
import com.medicare.hospital.entity.LeaveRequest;
import com.medicare.hospital.entity.StaffProfile;
import com.medicare.hospital.entity.User;
import com.medicare.hospital.entity.enums.LeaveStatus;
import com.medicare.hospital.entity.enums.LeaveType;
import com.medicare.hospital.exception.BadRequestException;
import com.medicare.hospital.exception.ConflictException;
import com.medicare.hospital.exception.ForbiddenException;
import com.medicare.hospital.repository.LeaveRequestRepository;
import com.medicare.hospital.repository.StaffProfileRepository;
import com.medicare.hospital.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LeaveServiceTest {

    @Mock
    private LeaveRequestRepository leaveRequestRepository;
    @Mock
    private StaffProfileRepository staffProfileRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private LeaveService leaveService;

    @Test
    void rejectsPastStartDate() {
        StaffProfile sp = new StaffProfile();
        sp.setId(5L);
        when(staffProfileRepository.findByUserId(1L)).thenReturn(Optional.of(sp));

        LocalDate yesterday = LocalDate.now(AvailabilityService.IST_ZONE).minusDays(1);
        LeaveDtos.CreateLeaveRequest req = new LeaveDtos.CreateLeaveRequest(
                LeaveType.CASUAL, yesterday, yesterday.plusDays(1), "Personal errand");

        assertThatThrownBy(() -> leaveService.submitLeave(1L, req, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("past");
    }

    @Test
    void rejectsEndDateBeforeStartDate() {
        StaffProfile sp = new StaffProfile();
        sp.setId(5L);
        when(staffProfileRepository.findByUserId(1L)).thenReturn(Optional.of(sp));

        LocalDate start = LocalDate.now(AvailabilityService.IST_ZONE).plusDays(5);
        LeaveDtos.CreateLeaveRequest req = new LeaveDtos.CreateLeaveRequest(
                LeaveType.SICK, start, start.minusDays(1), "Invalid range");

        assertThatThrownBy(() -> leaveService.submitLeave(1L, req, null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("before");
    }

    @Test
    void rejectsOverlappingApprovedLeave() {
        StaffProfile sp = new StaffProfile();
        sp.setId(5L);
        when(staffProfileRepository.findByUserId(1L)).thenReturn(Optional.of(sp));

        LocalDate start = LocalDate.now(AvailabilityService.IST_ZONE).plusDays(3);
        LocalDate end = start.plusDays(2);
        when(leaveRequestRepository.existsOverlappingApprovedLeave(5L, start, end, null)).thenReturn(true);

        LeaveDtos.CreateLeaveRequest req = new LeaveDtos.CreateLeaveRequest(
                LeaveType.ANNUAL, start, end, "Family vacation");

        assertThatThrownBy(() -> leaveService.submitLeave(1L, req, null))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void preventsSelfApproval() {
        User u = new User();
        u.setId(99L);
        StaffProfile sp = new StaffProfile();
        sp.setUser(u);
        LeaveRequest lr = new LeaveRequest();
        lr.setId(7L);
        lr.setStaff(sp);
        lr.setStatus(LeaveStatus.PENDING);

        when(leaveRequestRepository.findById(7L)).thenReturn(Optional.of(lr));
        when(userRepository.findById(99L)).thenReturn(Optional.of(u));

        assertThatThrownBy(() -> leaveService.approveLeave(7L, 99L, "Self approve", null))
                .isInstanceOf(ForbiddenException.class)
                .hasMessageContaining("own leave");
    }
}
