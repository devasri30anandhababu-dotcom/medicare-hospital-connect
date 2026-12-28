package com.medicare.hospital.service;

import com.medicare.hospital.dto.CommonDtos;
import com.medicare.hospital.dto.LeaveDtos;
import com.medicare.hospital.dto.ScheduleDtos;
import com.medicare.hospital.entity.StaffProfile;
import com.medicare.hospital.entity.enums.LeaveStatus;
import com.medicare.hospital.entity.enums.Role;
import com.medicare.hospital.exception.ResourceNotFoundException;
import com.medicare.hospital.repository.NurseScheduleRepository;
import com.medicare.hospital.repository.StaffProfileRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class NurseService {

    private final StaffProfileRepository staffProfileRepository;
    private final NurseScheduleRepository nurseScheduleRepository;
    private final LeaveService leaveService;
    private final AnnouncementService announcementService;
    private final AdminService adminService;

    public NurseService(StaffProfileRepository staffProfileRepository,
                        NurseScheduleRepository nurseScheduleRepository,
                        LeaveService leaveService,
                        AnnouncementService announcementService,
                        AdminService adminService) {
        this.staffProfileRepository = staffProfileRepository;
        this.nurseScheduleRepository = nurseScheduleRepository;
        this.leaveService = leaveService;
        this.announcementService = announcementService;
        this.adminService = adminService;
    }

    @Transactional(readOnly = true)
    public CommonDtos.NurseDashboardResponse getDashboardForUser(Long userId) {
        StaffProfile sp = staffProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Nurse profile not found."));

        List<ScheduleDtos.NurseScheduleResponse> schedules = getMySchedules(userId);
        List<LeaveDtos.LeaveRequestResponse> leaves = leaveService.getMyLeaves(userId);
        long pending = leaves.stream().filter(l -> l.status() == LeaveStatus.PENDING).count();
        long approved = leaves.stream().filter(l -> l.status() == LeaveStatus.APPROVED).count();

        return new CommonDtos.NurseDashboardResponse(
                adminService.toStaffSummary(sp),
                schedules,
                leaves,
                pending,
                approved,
                announcementService.getForRole(Role.NURSE),
                Instant.now()
        );
    }

    @Transactional(readOnly = true)
    public List<ScheduleDtos.NurseScheduleResponse> getMySchedules(Long userId) {
        StaffProfile sp = staffProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Nurse profile not found."));
        return nurseScheduleRepository.findByStaffIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(sp.getId()).stream()
                .map(s -> new ScheduleDtos.NurseScheduleResponse(
                        s.getId(), sp.getId(), s.getDayOfWeek(),
                        s.getShiftName(), s.getStartTime(), s.getEndTime(), s.getWardName(), s.isActive()
                )).toList();
    }
}
