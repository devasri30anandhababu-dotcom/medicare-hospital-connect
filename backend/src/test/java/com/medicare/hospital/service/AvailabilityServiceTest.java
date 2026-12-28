package com.medicare.hospital.service;

import com.medicare.hospital.entity.Department;
import com.medicare.hospital.entity.DoctorSchedule;
import com.medicare.hospital.entity.LeaveRequest;
import com.medicare.hospital.entity.StaffProfile;
import com.medicare.hospital.entity.User;
import com.medicare.hospital.entity.enums.AdminAvailabilityStatus;
import com.medicare.hospital.entity.enums.ComputedAvailabilityStatus;
import com.medicare.hospital.entity.enums.LeaveStatus;
import com.medicare.hospital.repository.DoctorScheduleRepository;
import com.medicare.hospital.repository.LeaveRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.*;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AvailabilityServiceTest {

    @Mock
    private LeaveRequestRepository leaveRequestRepository;

    @Mock
    private DoctorScheduleRepository doctorScheduleRepository;

    @InjectMocks
    private AvailabilityService availabilityService;

    private StaffProfile staff;
    private ZonedDateTime mondayTenAm;

    @BeforeEach
    void setUp() {
        User u = new User();
        u.setId(1L);
        u.setActive(true);
        Department d = new Department();
        d.setId(10L);
        d.setActive(true);

        staff = new StaffProfile();
        staff.setId(100L);
        staff.setUser(u);
        staff.setDepartment(d);
        staff.setAdminAvailabilityStatus(AdminAvailabilityStatus.AUTO);

        mondayTenAm = ZonedDateTime.of(2026, 12, 28, 10, 0, 0, 0, AvailabilityService.IST_ZONE);
    }

    @Test
    void returnsNotAvailableWhenAccountIsInactive() {
        staff.getUser().setActive(false);
        when(doctorScheduleRepository.findByStaffIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(100L, DayOfWeek.MONDAY))
                .thenReturn(List.of());

        var result = availabilityService.evaluateAt(staff, mondayTenAm);
        assertThat(result.status()).isEqualTo(ComputedAvailabilityStatus.NOT_AVAILABLE);
    }

    @Test
    void approvedLeaveOverridesAvailableManualStatus() {
        staff.setAdminAvailabilityStatus(AdminAvailabilityStatus.AVAILABLE);
        LeaveRequest lr = new LeaveRequest();
        lr.setStartDate(mondayTenAm.toLocalDate());
        lr.setEndDate(mondayTenAm.toLocalDate().plusDays(2));
        lr.setStatus(LeaveStatus.APPROVED);

        when(doctorScheduleRepository.findByStaffIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(100L, DayOfWeek.MONDAY))
                .thenReturn(List.of());
        when(leaveRequestRepository.findApprovedLeavesOnDate(100L, mondayTenAm.toLocalDate()))
                .thenReturn(List.of(lr));

        var result = availabilityService.evaluateAt(staff, mondayTenAm);
        assertThat(result.status()).isEqualTo(ComputedAvailabilityStatus.ON_LEAVE);
        assertThat(result.leaveStartDate()).isEqualTo(mondayTenAm.toLocalDate());
    }

    @Test
    void returnsAvailableWithinScheduleWindow() {
        DoctorSchedule ds = new DoctorSchedule();
        ds.setDayOfWeek(DayOfWeek.MONDAY);
        ds.setStartTime(LocalTime.of(9, 0));
        ds.setEndTime(LocalTime.of(13, 0));

        when(doctorScheduleRepository.findByStaffIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(100L, DayOfWeek.MONDAY))
                .thenReturn(List.of(ds));
        when(leaveRequestRepository.findApprovedLeavesOnDate(100L, mondayTenAm.toLocalDate()))
                .thenReturn(List.of());

        var result = availabilityService.evaluateAt(staff, mondayTenAm);
        assertThat(result.status()).isEqualTo(ComputedAvailabilityStatus.AVAILABLE);
    }

    @Test
    void returnsNotOnDutyOutsideScheduleWindow() {
        DoctorSchedule ds = new DoctorSchedule();
        ds.setDayOfWeek(DayOfWeek.MONDAY);
        ds.setStartTime(LocalTime.of(14, 0));
        ds.setEndTime(LocalTime.of(18, 0));

        when(doctorScheduleRepository.findByStaffIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(100L, DayOfWeek.MONDAY))
                .thenReturn(List.of(ds));
        when(leaveRequestRepository.findApprovedLeavesOnDate(100L, mondayTenAm.toLocalDate()))
                .thenReturn(List.of());

        var result = availabilityService.evaluateAt(staff, mondayTenAm);
        assertThat(result.status()).isEqualTo(ComputedAvailabilityStatus.NOT_ON_DUTY);
    }
}
