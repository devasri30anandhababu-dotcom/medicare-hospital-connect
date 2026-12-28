package com.medicare.hospital.service;

import com.medicare.hospital.dto.DepartmentDtos;
import com.medicare.hospital.entity.Department;
import com.medicare.hospital.entity.StaffProfile;
import com.medicare.hospital.entity.User;
import com.medicare.hospital.entity.enums.ComputedAvailabilityStatus;
import com.medicare.hospital.entity.enums.StaffType;
import com.medicare.hospital.exception.ConflictException;
import com.medicare.hospital.exception.ResourceNotFoundException;
import com.medicare.hospital.repository.DepartmentRepository;
import com.medicare.hospital.repository.StaffProfileRepository;
import com.medicare.hospital.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final StaffProfileRepository staffProfileRepository;
    private final AvailabilityService availabilityService;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public DepartmentService(DepartmentRepository departmentRepository,
                             StaffProfileRepository staffProfileRepository,
                             AvailabilityService availabilityService,
                             UserRepository userRepository,
                             AuditLogService auditLogService) {
        this.departmentRepository = departmentRepository;
        this.staffProfileRepository = staffProfileRepository;
        this.availabilityService = availabilityService;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<DepartmentDtos.DepartmentResponse> listActiveDepartments() {
        return departmentRepository.findByActiveTrueOrderByNameAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DepartmentDtos.DepartmentResponse> listAllDepartments() {
        return departmentRepository.findAllByOrderByNameAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public DepartmentDtos.DepartmentResponse createDepartment(DepartmentDtos.DepartmentRequest req,
                                                              Long actorId, HttpServletRequest httpReq) {
        String name = req.name().trim();
        String code = req.code().trim().toUpperCase();

        if (departmentRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Department with name '" + name + "' already exists.");
        }
        if (departmentRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("Department code '" + code + "' already exists.");
        }

        Department d = new Department();
        d.setName(name);
        d.setCode(code);
        d.setDescription(req.description() != null ? req.description().trim() : null);
        d.setFloorLocation(req.floorLocation() != null ? req.floorLocation().trim() : null);
        d.setActive(req.active() == null || req.active());
        d = departmentRepository.save(d);

        User actor = userRepository.findById(actorId).orElse(null);
        auditLogService.log(actor, "DEPARTMENT_CREATED", "DEPARTMENT", d.getId().toString(),
                "Created department: " + d.getName() + " (" + d.getCode() + ")", httpReq);
        return toResponse(d);
    }

    @Transactional
    public DepartmentDtos.DepartmentResponse updateDepartment(Long id, DepartmentDtos.DepartmentRequest req,
                                                              Long actorId, HttpServletRequest httpReq) {
        Department d = departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));

        String name = req.name().trim();
        String code = req.code().trim().toUpperCase();

        if (!d.getName().equalsIgnoreCase(name) && departmentRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Another department with name '" + name + "' already exists.");
        }
        if (!d.getCode().equalsIgnoreCase(code) && departmentRepository.existsByCodeIgnoreCase(code)) {
            throw new ConflictException("Another department with code '" + code + "' already exists.");
        }

        d.setName(name);
        d.setCode(code);
        d.setDescription(req.description() != null ? req.description().trim() : null);
        d.setFloorLocation(req.floorLocation() != null ? req.floorLocation().trim() : null);
        if (req.active() != null) {
            d.setActive(req.active());
        }
        d = departmentRepository.save(d);

        User actor = userRepository.findById(actorId).orElse(null);
        auditLogService.log(actor, "DEPARTMENT_UPDATED", "DEPARTMENT", d.getId().toString(),
                "Updated department: " + d.getName() + " (active=" + d.isActive() + ")", httpReq);
        return toResponse(d);
    }

    @Transactional(readOnly = true)
    public DepartmentDtos.DepartmentResponse toResponse(Department d) {
        List<StaffProfile> doctors = staffProfileRepository.findPublicDoctorsByDepartment(d.getId());
        long availableCount = doctors.stream()
                .filter(sp -> sp.getStaffType() == StaffType.DOCTOR)
                .filter(sp -> availabilityService.evaluate(sp).status() == ComputedAvailabilityStatus.AVAILABLE)
                .count();
        return new DepartmentDtos.DepartmentResponse(
                d.getId(),
                d.getName(),
                d.getCode(),
                d.getDescription(),
                d.getFloorLocation(),
                d.isActive(),
                doctors.size(),
                availableCount
        );
    }
}
