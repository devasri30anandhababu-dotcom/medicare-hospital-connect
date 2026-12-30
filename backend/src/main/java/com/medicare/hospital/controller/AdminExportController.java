package com.medicare.hospital.controller;

import com.medicare.hospital.dto.AdminDtos;
import com.medicare.hospital.dto.CommonDtos;
import com.medicare.hospital.service.AdminService;
import com.medicare.hospital.service.AuditLogService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/admin/export")
public class AdminExportController {

    private final AdminService adminService;
    private final AuditLogService auditLogService;

    public AdminExportController(AdminService adminService, AuditLogService auditLogService) {
        this.adminService = adminService;
        this.auditLogService = auditLogService;
    }

    @GetMapping("/staff")
    public ResponseEntity<byte[]> exportStaffCsv() {
        StringBuilder sb = new StringBuilder("EmployeeCode,StaffType,FullName,Email,Phone,Department,Specialization,Status,Availability\n");
        for (AdminDtos.StaffSummaryResponse s : adminService.listAllStaff()) {
            sb.append(csv(s.employeeCode())).append(',')
              .append(csv(s.staffType() != null ? s.staffType().name() : "")).append(',')
              .append(csv(s.fullName())).append(',')
              .append(csv(s.email())).append(',')
              .append(csv(s.phone())).append(',')
              .append(csv(s.departmentName())).append(',')
              .append(csv(s.specialization())).append(',')
              .append(s.active() ? "ACTIVE" : "INACTIVE").append(',')
              .append(csv(s.currentAvailability() != null ? s.currentAvailability().name() : ""))
              .append('\n');
        }
        return csvResponse("medicare-staff.csv", sb.toString());
    }

    @GetMapping("/patients")
    public ResponseEntity<byte[]> exportPatientsCsv() {
        StringBuilder sb = new StringBuilder("FullName,Email,Phone,Gender,DateOfBirth,BloodGroup,Address\n");
        for (AdminDtos.AdminPatientResponse p : adminService.listPatients()) {
            sb.append(csv(p.fullName())).append(',')
              .append(csv(p.email())).append(',')
              .append(csv(p.phone())).append(',')
              .append(csv(p.gender())).append(',')
              .append(csv(p.dateOfBirth() != null ? p.dateOfBirth().toString() : "")).append(',')
              .append(csv(p.bloodGroup())).append(',')
              .append(csv(p.address()))
              .append('\n');
        }
        return csvResponse("medicare-patients.csv", sb.toString());
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<byte[]> exportAuditLogsCsv() {
        StringBuilder sb = new StringBuilder("Timestamp,ActorEmail,ActorRole,Action,EntityType,EntityId,Details\n");
        for (CommonDtos.AuditLogResponse a : auditLogService.getRecentLogs()) {
            sb.append(csv(a.createdAt() != null ? a.createdAt().toString() : "")).append(',')
              .append(csv(a.actorEmail())).append(',')
              .append(csv(a.actorRole())).append(',')
              .append(csv(a.action())).append(',')
              .append(csv(a.entityType())).append(',')
              .append(csv(a.entityId())).append(',')
              .append(csv(a.details()))
              .append('\n');
        }
        return csvResponse("medicare-audit-logs.csv", sb.toString());
    }

    private ResponseEntity<byte[]> csvResponse(String filename, String content) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(content.getBytes(StandardCharsets.UTF_8));
    }

    private String csv(String val) {
        if (val == null) return "\"\"";
        return "\"" + val.replace("\"", "\"\"") + "\"";
    }
}
