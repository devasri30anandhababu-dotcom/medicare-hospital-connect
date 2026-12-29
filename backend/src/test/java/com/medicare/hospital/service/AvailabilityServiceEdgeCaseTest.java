package com.medicare.hospital.service;

import com.medicare.hospital.entity.Department;
import com.medicare.hospital.entity.DoctorSchedule;
import com.medicare.hospital.entity.StaffProfile;
import com.medicare.hospital.entity.User;
import com.medicare.hospital.entity.enums.AdminAvailabilityStatus;
import com.medicare.hospital.entity.enums.ComputedAvailabilityStatus;
import com.medicare.hospital.repository.DoctorScheduleRepository;
import com.medicare.hospital.repository.LeaveRequestRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AvailabilityServiceEdgeCaseTest {

    @Mock
    private LeaveRequestRepository leaveRequestRepository;
    @Mock
    private DoctorScheduleRepository doctorScheduleRepository;

    @InjectMocks
    private AvailabilityService availabilityService;

    private StaffProfile staff;
    private ZonedDateTime tuesdayNineAm;

    @BeforeEach
    void setUp() {
        User u = new User();
        u.setId(1L);
        u.setActive(true);

        Department d = new Department();
        d.setId(10L);
        d.setActive(true);

        staff = new StaffProfile();
        staff.setId(200L);
        staff.setUser(u);
        staff.setDepartment(d);
        staff.setAdminAvailabilityStatus(AdminAvailabilityStatus.AUTO);

        tuesdayNineAm = ZonedDateTime.of(2026, 12, 29, 9, 0, 0, 0, AvailabilityService.IST_ZONE);
    }

    @Test
    void returnsNotAvailableWhenDepartmentIsInactive() {
        staff.getDepartment().setActive(false);
        when(doctorScheduleRepository.findByStaffIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(200L, DayOfWeek.TUESDAY))
                .thenReturn(List.of());

        var result = availabilityService.evaluateAt(staff, tuesdayNineAm);
        assertThat(result.status()).isEqualTo(ComputedAvailabilityStatus.NOT_AVAILABLE);
    }

    @Test
    void respectsManualNotAvailableOverrideWhenNotOnLeave() {
        staff.setAdminAvailabilityStatus(AdminAvailabilityStatus.NOT_AVAILABLE);
        when(doctorScheduleRepository.findByStaffIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(200L, DayOfWeek.TUESDAY))
                .thenReturn(List.of());
        when(leaveRequestRepository.findApprovedLeavesOnDate(200L, tuesdayNineAm.toLocalDate()))
                .thenReturn(List.of());

        var result = availabilityService.evaluateAt(staff, tuesdayNineAm);
        assertThat(result.status()).isEqualTo(ComputedAvailabilityStatus.NOT_AVAILABLE);
        assertThat(result.note()).contains("administration");
    }

    @Test
    void reportsOnCallNoteForManualAvailableWithoutSchedule() {
        staff.setAdminAvailabilityStatus(AdminAvailabilityStatus.AVAILABLE);
        when(doctorScheduleRepository.findByStaffIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(200L, DayOfWeek.TUESDAY))
                .thenReturn(List.of());
        when(leaveRequestRepository.findApprovedLeavesOnDate(200L, tuesdayNineAm.toLocalDate()))
                .thenReturn(List.of());

        var result = availabilityService.evaluateAt(staff, tuesdayNineAm);
        assertThat(result.status()).isEqualTo(ComputedAvailabilityStatus.AVAILABLE);
        assertThat(result.note()).contains("on-call");
    }

    @Test
    void includesExactScheduleStartBoundary() {
        DoctorSchedule morning = new DoctorSchedule();
        morning.setDayOfWeek(DayOfWeek.TUESDAY);
        morning.setStartTime(LocalTime.of(9, 0));
        morning.setEndTime(LocalTime.of(12, 0));

        DoctorSchedule evening = new DoctorSchedule();
        evening.setDayOfWeek(DayOfWeek.TUESDAY);
        evening.setStartTime(LocalTime.of(16, 0));
        evening.setEndTime(LocalTime.of(19, 0));

        when(doctorScheduleRepository.findByStaffIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(200L, DayOfWeek.TUESDAY))
                .thenReturn(List.of(morning, evening));
        when(leaveRequestRepository.findApprovedLeavesOnDate(200L, tuesdayNineAm.toLocalDate()))
                .thenReturn(List.of());

        var result = availabilityService.evaluateAt(staff, tuesdayNineAm);
        assertThat(result.status()).isEqualTo(ComputedAvailabilityStatus.AVAILABLE);
        assertThat(result.todayTimings()).isEqualTo("09:00 - 12:00, 16:00 - 19:00");
    }

    @Test
    void includesExactScheduleEndBoundary() {
        DoctorSchedule ds = new DoctorSchedule();
        ds.setDayOfWeek(DayOfWeek.TUESDAY);
        ds.setStartTime(LocalTime.of(8, 0));
        ds.setEndTime(LocalTime.of(9, 0));

        when(doctorScheduleRepository.findByStaffIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(200L, DayOfWeek.TUESDAY))
                .thenReturn(List.of(ds));
        when(leaveRequestRepository.findApprovedLeavesOnDate(200L, tuesdayNineAm.toLocalDate()))
                .thenReturn(List.of());

        var result = availabilityService.evaluateAt(staff, tuesdayNineAm);
        assertThat(result.status()).isEqualTo(ComputedAvailabilityStatus.AVAILABLE);
    }

    @Test
    void returnsNotOnDutyWhenNoScheduleConfiguredForDay() {
        when(doctorScheduleRepository.findByStaffIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(200L, DayOfWeek.TUESDAY))
                .thenReturn(List.of());
        when(leaveRequestRepository.findApprovedLeavesOnDate(200L, tuesdayNineAm.toLocalDate()))
                .thenReturn(List.of());

        var result = availabilityService.evaluateAt(staff, tuesdayNineAm);
        assertThat(result.status()).isEqualTo(ComputedAvailabilityStatus.NOT_ON_DUTY);
        assertThat(result.todayTimings()).isEqualTo("Not scheduled today");
        assertThat(result.note()).contains("Tuesday");
    }
}
