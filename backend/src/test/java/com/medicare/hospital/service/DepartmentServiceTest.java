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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DepartmentServiceTest {

    @Mock
    private DepartmentRepository departmentRepository;
    @Mock
    private StaffProfileRepository staffProfileRepository;
    @Mock
    private AvailabilityService availabilityService;
    @Mock
    private UserRepository userRepository;
    @Mock
    private AuditLogService auditLogService;

    @InjectMocks
    private DepartmentService departmentService;

    @Test
    void rejectsDuplicateDepartmentNameOnCreate() {
        var req = new DepartmentDtos.DepartmentRequest("Cardiology", "card", "Heart care", "Floor 2", true);
        when(departmentRepository.existsByNameIgnoreCase("Cardiology")).thenReturn(true);

        assertThatThrownBy(() -> departmentService.createDepartment(req, 1L, null))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already exists");
    }

    @Test
    void rejectsDuplicateDepartmentCodeOnCreate() {
        var req = new DepartmentDtos.DepartmentRequest("Cardiology", "card", "Heart care", "Floor 2", true);
        when(departmentRepository.existsByNameIgnoreCase("Cardiology")).thenReturn(false);
        when(departmentRepository.existsByCodeIgnoreCase("CARD")).thenReturn(true);

        assertThatThrownBy(() -> departmentService.createDepartment(req, 1L, null))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("code");
    }

    @Test
    void createsDepartmentWithUppercasedCodeAndDefaultsActiveTrue() {
        var req = new DepartmentDtos.DepartmentRequest("  Cardiology  ", " card ", "  Heart care ", " Floor 2 ", null);
        User admin = new User();
        admin.setId(1L);

        when(departmentRepository.existsByNameIgnoreCase("Cardiology")).thenReturn(false);
        when(departmentRepository.existsByCodeIgnoreCase("CARD")).thenReturn(false);
        when(departmentRepository.save(any(Department.class))).thenAnswer(inv -> {
            Department d = inv.getArgument(0);
            d.setId(10L);
            return d;
        });
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));
        when(staffProfileRepository.findPublicDoctorsByDepartment(10L)).thenReturn(List.of());

        var res = departmentService.createDepartment(req, 1L, null);

        assertThat(res.id()).isEqualTo(10L);
        assertThat(res.name()).isEqualTo("Cardiology");
        assertThat(res.code()).isEqualTo("CARD");
        assertThat(res.description()).isEqualTo("Heart care");
        assertThat(res.floorLocation()).isEqualTo("Floor 2");
        assertThat(res.active()).isTrue();
        verify(auditLogService).log(eq(admin), eq("DEPARTMENT_CREATED"), eq("DEPARTMENT"),
                eq("10"), any(), eq(null));
    }

    @Test
    void throwsNotFoundWhenUpdatingMissingDepartment() {
        var req = new DepartmentDtos.DepartmentRequest("Neurology", "NEUR", null, null, true);
        when(departmentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> departmentService.updateDepartment(99L, req, 1L, null))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void countsTotalAndAvailableDoctorsInDepartment() {
        Department d = new Department();
        d.setId(10L);
        d.setName("Cardiology");
        d.setCode("CARD");
        d.setActive(true);

        StaffProfile doc1 = new StaffProfile();
        doc1.setStaffType(StaffType.DOCTOR);
        StaffProfile doc2 = new StaffProfile();
        doc2.setStaffType(StaffType.DOCTOR);

        when(staffProfileRepository.findPublicDoctorsByDepartment(10L)).thenReturn(List.of(doc1, doc2));
        when(availabilityService.evaluate(doc1)).thenReturn(new AvailabilityService.AvailabilityResult(
                ComputedAvailabilityStatus.AVAILABLE, "Available", "09:00 - 13:00", null, null,
                Instant.now(), Instant.now()));
        when(availabilityService.evaluate(doc2)).thenReturn(new AvailabilityService.AvailabilityResult(
                ComputedAvailabilityStatus.ON_LEAVE, "On leave", "Not scheduled today", null, null,
                Instant.now(), Instant.now()));

        var res = departmentService.toResponse(d);

        assertThat(res.doctorCount()).isEqualTo(2);
        assertThat(res.availableDoctorCount()).isEqualTo(1);
    }
}
