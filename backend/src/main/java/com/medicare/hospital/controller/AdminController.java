package com.medicare.hospital.controller;

import com.medicare.hospital.dto.*;
import com.medicare.hospital.entity.enums.LeaveStatus;
import com.medicare.hospital.security.SecurityUtils;
import com.medicare.hospital.service.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;
    private final DepartmentService departmentService;
    private final LeaveService leaveService;
    private final AnnouncementService announcementService;
    private final AuditLogService auditLogService;

    public AdminController(AdminService adminService,
                           DepartmentService departmentService,
                           LeaveService leaveService,
                           AnnouncementService announcementService,
                           AuditLogService auditLogService) {
        this.adminService = adminService;
        this.departmentService = departmentService;
        this.leaveService = leaveService;
        this.announcementService = announcementService;
        this.auditLogService = auditLogService;
    }

    @GetMapping("/dashboard")
    public AdminDtos.AdminDashboardResponse getDashboard() {
        return adminService.getDashboard();
    }

    // ---- Doctors ----
    @GetMapping("/doctors")
    public List<AdminDtos.StaffSummaryResponse> listDoctors() {
        return adminService.listDoctors();
    }

    @PostMapping("/doctors")
    public ResponseEntity<AdminDtos.StaffSummaryResponse> createDoctor(
            @Valid @RequestBody AdminDtos.CreateDoctorRequest request,
            HttpServletRequest httpReq) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminService.createDoctor(request, SecurityUtils.getCurrentUserId(), httpReq));
    }

    @PutMapping("/doctors/{id}")
    public AdminDtos.StaffSummaryResponse updateDoctor(
            @PathVariable Long id,
            @Valid @RequestBody AdminDtos.UpdateDoctorRequest request,
            HttpServletRequest httpReq) {
        return adminService.updateDoctor(id, request, SecurityUtils.getCurrentUserId(), httpReq);
    }

    @DeleteMapping("/doctors/{id}")
    public CommonDtos.MessageResponse deactivateDoctor(@PathVariable Long id, HttpServletRequest httpReq) {
        adminService.deactivateStaff(id, SecurityUtils.getCurrentUserId(), httpReq);
        return new CommonDtos.MessageResponse("Doctor account deactivated successfully.");
    }

    // ---- Nurses ----
    @PostMapping("/nurses")
    public ResponseEntity<AdminDtos.StaffSummaryResponse> createNurse(
            @Valid @RequestBody AdminDtos.CreateNurseRequest request,
            HttpServletRequest httpReq) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminService.createNurse(request, SecurityUtils.getCurrentUserId(), httpReq));
    }

    @PutMapping("/nurses/{id}")
    public AdminDtos.StaffSummaryResponse updateNurse(
            @PathVariable Long id,
            @Valid @RequestBody AdminDtos.UpdateNurseRequest request,
            HttpServletRequest httpReq) {
        return adminService.updateNurse(id, request, SecurityUtils.getCurrentUserId(), httpReq);
    }

    @DeleteMapping("/nurses/{id}")
    public CommonDtos.MessageResponse deactivateNurse(@PathVariable Long id, HttpServletRequest httpReq) {
        adminService.deactivateStaff(id, SecurityUtils.getCurrentUserId(), httpReq);
        return new CommonDtos.MessageResponse("Nurse account deactivated successfully.");
    }

    // ---- All Staff & Patients ----
    @GetMapping("/staff")
    public List<AdminDtos.StaffSummaryResponse> listAllStaff() {
        return adminService.listAllStaff();
    }

    @GetMapping("/patients")
    public List<AdminDtos.AdminPatientResponse> listPatients() {
        return adminService.listPatients();
    }

    // ---- Departments ----
    @GetMapping("/departments")
    public List<DepartmentDtos.DepartmentResponse> listAllDepartments() {
        return departmentService.listAllDepartments();
    }

    @PostMapping("/departments")
    public ResponseEntity<DepartmentDtos.DepartmentResponse> createDepartment(
            @Valid @RequestBody DepartmentDtos.DepartmentRequest request,
            HttpServletRequest httpReq) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(departmentService.createDepartment(request, SecurityUtils.getCurrentUserId(), httpReq));
    }

    @PutMapping("/departments/{id}")
    public DepartmentDtos.DepartmentResponse updateDepartment(
            @PathVariable Long id,
            @Valid @RequestBody DepartmentDtos.DepartmentRequest request,
            HttpServletRequest httpReq) {
        return departmentService.updateDepartment(id, request, SecurityUtils.getCurrentUserId(), httpReq);
    }

    // ---- Schedules ----
    @GetMapping("/doctors/{id}/schedules")
    public List<ScheduleDtos.DoctorScheduleResponse> getDoctorSchedules(@PathVariable Long id) {
        return adminService.getDoctorSchedules(id);
    }

    @PostMapping("/doctors/{id}/schedules")
    public ResponseEntity<ScheduleDtos.DoctorScheduleResponse> addDoctorSchedule(
            @PathVariable Long id,
            @Valid @RequestBody ScheduleDtos.DoctorScheduleRequest request,
            HttpServletRequest httpReq) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminService.addDoctorSchedule(id, request, SecurityUtils.getCurrentUserId(), httpReq));
    }

    @DeleteMapping("/doctor-schedules/{scheduleId}")
    public CommonDtos.MessageResponse deleteDoctorSchedule(@PathVariable Long scheduleId, HttpServletRequest httpReq) {
        adminService.deleteDoctorSchedule(scheduleId, SecurityUtils.getCurrentUserId(), httpReq);
        return new CommonDtos.MessageResponse("Doctor schedule deleted.");
    }

    @GetMapping("/nurses/{id}/schedules")
    public List<ScheduleDtos.NurseScheduleResponse> getNurseSchedules(@PathVariable Long id) {
        return adminService.getNurseSchedules(id);
    }

    @PostMapping("/nurses/{id}/schedules")
    public ResponseEntity<ScheduleDtos.NurseScheduleResponse> addNurseSchedule(
            @PathVariable Long id,
            @Valid @RequestBody ScheduleDtos.NurseScheduleRequest request,
            HttpServletRequest httpReq) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(adminService.addNurseSchedule(id, request, SecurityUtils.getCurrentUserId(), httpReq));
    }

    @DeleteMapping("/nurse-schedules/{scheduleId}")
    public CommonDtos.MessageResponse deleteNurseSchedule(@PathVariable Long scheduleId, HttpServletRequest httpReq) {
        adminService.deleteNurseSchedule(scheduleId, SecurityUtils.getCurrentUserId(), httpReq);
        return new CommonDtos.MessageResponse("Nurse schedule deleted.");
    }

    // ---- Leave Approval Workflow ----
    @GetMapping("/leave-requests")
    public List<LeaveDtos.LeaveRequestResponse> listLeaves(
            @RequestParam(required = false) LeaveStatus status) {
        return leaveService.listAllLeaves(status);
    }

    @PutMapping("/leave-requests/{id}/approve")
    public LeaveDtos.LeaveRequestResponse approveLeave(
            @PathVariable Long id,
            @RequestBody(required = false) LeaveDtos.LeaveDecisionRequest request,
            HttpServletRequest httpReq) {
        String remarks = request != null ? request.adminRemarks() : null;
        return leaveService.approveLeave(id, SecurityUtils.getCurrentUserId(), remarks, httpReq);
    }

    @PutMapping("/leave-requests/{id}/reject")
    public LeaveDtos.LeaveRequestResponse rejectLeave(
            @PathVariable Long id,
            @RequestBody(required = false) LeaveDtos.LeaveDecisionRequest request,
            HttpServletRequest httpReq) {
        String remarks = request != null ? request.adminRemarks() : null;
        return leaveService.rejectLeave(id, SecurityUtils.getCurrentUserId(), remarks, httpReq);
    }

    // ---- Announcements ----
    @PostMapping("/announcements")
    public ResponseEntity<CommonDtos.AnnouncementResponse> createAnnouncement(
            @Valid @RequestBody CommonDtos.AnnouncementRequest request,
            HttpServletRequest httpReq) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(announcementService.createAnnouncement(request, SecurityUtils.getCurrentUserId(), httpReq));
    }

    @DeleteMapping("/announcements/{id}")
    public CommonDtos.MessageResponse deleteAnnouncement(@PathVariable Long id, HttpServletRequest httpReq) {
        announcementService.deleteAnnouncement(id, SecurityUtils.getCurrentUserId(), httpReq);
        return new CommonDtos.MessageResponse("Announcement deactivated.");
    }

    // ---- Audit Logs ----
    @GetMapping("/audit-logs")
    public List<CommonDtos.AuditLogResponse> getAuditLogs() {
        return auditLogService.getRecentLogs();
    }
}
