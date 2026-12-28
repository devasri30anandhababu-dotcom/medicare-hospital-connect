package com.medicare.hospital.service;

import com.medicare.hospital.entity.DoctorSchedule;
import com.medicare.hospital.entity.LeaveRequest;
import com.medicare.hospital.entity.StaffProfile;
import com.medicare.hospital.entity.enums.AdminAvailabilityStatus;
import com.medicare.hospital.entity.enums.ComputedAvailabilityStatus;
import com.medicare.hospital.repository.DoctorScheduleRepository;
import com.medicare.hospital.repository.LeaveRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AvailabilityService {

    public static final String TIMEZONE_ID = "Asia/Kolkata";
    public static final ZoneId IST_ZONE = ZoneId.of(TIMEZONE_ID);
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private final LeaveRequestRepository leaveRequestRepository;
    private final DoctorScheduleRepository doctorScheduleRepository;

    public AvailabilityService(LeaveRequestRepository leaveRequestRepository,
                               DoctorScheduleRepository doctorScheduleRepository) {
        this.leaveRequestRepository = leaveRequestRepository;
        this.doctorScheduleRepository = doctorScheduleRepository;
    }

    public record AvailabilityResult(
        ComputedAvailabilityStatus status,
        String note,
        String todayTimings,
        LocalDate leaveStartDate,
        LocalDate leaveEndDate,
        Instant evaluatedAt,
        Instant lastUpdated
    ) {}

    @Transactional(readOnly = true)
    public AvailabilityResult evaluate(StaffProfile staff) {
        return evaluateAt(staff, ZonedDateTime.now(IST_ZONE));
    }

    @Transactional(readOnly = true)
    public AvailabilityResult evaluateAt(StaffProfile staff, ZonedDateTime nowIst) {
        LocalDate today = nowIst.toLocalDate();
        LocalTime nowTime = nowIst.toLocalTime();
        DayOfWeek dayOfWeek = nowIst.getDayOfWeek();
        Instant evaluatedAt = nowIst.toInstant();
        Instant lastUpdated = staff.getProfileUpdatedAt() != null ? staff.getProfileUpdatedAt() : staff.getUpdatedAt();

        List<DoctorSchedule> todaySchedules = doctorScheduleRepository
                .findByStaffIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(staff.getId(), dayOfWeek);
        String todayTimings = todaySchedules.isEmpty()
                ? "Not scheduled today"
                : todaySchedules.stream()
                    .map(s -> s.getStartTime().format(TIME_FMT) + " - " + s.getEndTime().format(TIME_FMT))
                    .collect(Collectors.joining(", "));

        for (DoctorSchedule s : todaySchedules) {
            if (s.getUpdatedAt() != null && (lastUpdated == null || s.getUpdatedAt().isAfter(lastUpdated))) {
                lastUpdated = s.getUpdatedAt();
            }
        }

        // 1. Inactive account or inactive department
        if (!staff.getUser().isActive() || !staff.getDepartment().isActive()) {
            return new AvailabilityResult(
                    ComputedAvailabilityStatus.NOT_AVAILABLE,
                    "Currently unavailable.",
                    todayTimings, null, null, evaluatedAt, lastUpdated);
        }

        // 2. Approved leave takes strict precedence over schedules and overrides
        List<LeaveRequest> activeLeaves = leaveRequestRepository.findApprovedLeavesOnDate(staff.getId(), today);
        if (!activeLeaves.isEmpty()) {
            LeaveRequest leave = activeLeaves.get(0);
            if (leave.getUpdatedAt() != null && (lastUpdated == null || leave.getUpdatedAt().isAfter(lastUpdated))) {
                lastUpdated = leave.getUpdatedAt();
            }
            return new AvailabilityResult(
                    ComputedAvailabilityStatus.ON_LEAVE,
                    "On approved leave from " + leave.getStartDate() + " to " + leave.getEndDate(),
                    todayTimings, leave.getStartDate(), leave.getEndDate(), evaluatedAt, lastUpdated);
        }

        // 3. Explicit admin/authorized availability override
        if (staff.getAdminAvailabilityStatus() == AdminAvailabilityStatus.NOT_AVAILABLE) {
            return new AvailabilityResult(
                    ComputedAvailabilityStatus.NOT_AVAILABLE,
                    "Temporarily marked unavailable by hospital administration.",
                    todayTimings, null, null, evaluatedAt, lastUpdated);
        }
        if (staff.getAdminAvailabilityStatus() == AdminAvailabilityStatus.AVAILABLE) {
            return new AvailabilityResult(
                    ComputedAvailabilityStatus.AVAILABLE,
                    todaySchedules.isEmpty() ? "Available for consultation (on-call)" : "Available for consultation",
                    todayTimings, null, null, evaluatedAt, lastUpdated);
        }

        // 4. AUTO mode: derive strictly from today's active schedule in Asia/Kolkata
        if (todaySchedules.isEmpty()) {
            return new AvailabilityResult(
                    ComputedAvailabilityStatus.NOT_ON_DUTY,
                    "Not on duty today (" + capitalize(dayOfWeek.name()) + ").",
                    todayTimings, null, null, evaluatedAt, lastUpdated);
        }

        boolean inWindow = todaySchedules.stream()
                .anyMatch(s -> !nowTime.isBefore(s.getStartTime()) && !nowTime.isAfter(s.getEndTime()));

        if (inWindow) {
            return new AvailabilityResult(
                    ComputedAvailabilityStatus.AVAILABLE,
                    "Currently available for consultation.",
                    todayTimings, null, null, evaluatedAt, lastUpdated);
        }

        return new AvailabilityResult(
                ComputedAvailabilityStatus.NOT_ON_DUTY,
                "Outside consultation hours. Today's schedule: " + todayTimings,
                todayTimings, null, null, evaluatedAt, lastUpdated);
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return "";
        return s.substring(0, 1).toUpperCase() + s.substring(1).toLowerCase();
    }
}
