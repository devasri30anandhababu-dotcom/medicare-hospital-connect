package com.medicare.hospital.controller;

import com.medicare.hospital.dto.CommonDtos;
import com.medicare.hospital.dto.LeaveDtos;
import com.medicare.hospital.dto.ScheduleDtos;
import com.medicare.hospital.security.SecurityUtils;
import com.medicare.hospital.service.LeaveService;
import com.medicare.hospital.service.NurseService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/nurses")
public class NurseController {

    private final NurseService nurseService;
    private final LeaveService leaveService;

    public NurseController(NurseService nurseService, LeaveService leaveService) {
        this.nurseService = nurseService;
        this.leaveService = leaveService;
    }

    @GetMapping("/dashboard")
    public CommonDtos.NurseDashboardResponse getDashboard() {
        return nurseService.getDashboardForUser(SecurityUtils.getCurrentUserId());
    }

    @GetMapping("/schedule")
    public List<ScheduleDtos.NurseScheduleResponse> getSchedule() {
        return nurseService.getMySchedules(SecurityUtils.getCurrentUserId());
    }

    @PostMapping("/leave-requests")
    public ResponseEntity<LeaveDtos.LeaveRequestResponse> applyLeave(
            @Valid @RequestBody LeaveDtos.CreateLeaveRequest request,
            HttpServletRequest httpReq) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(leaveService.submitLeave(SecurityUtils.getCurrentUserId(), request, httpReq));
    }

    @GetMapping("/leave-requests")
    public List<LeaveDtos.LeaveRequestResponse> getMyLeaves() {
        return leaveService.getMyLeaves(SecurityUtils.getCurrentUserId());
    }
}
