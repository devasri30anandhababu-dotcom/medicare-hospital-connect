package com.medicare.hospital.repository;

import com.medicare.hospital.entity.StaffProfile;
import com.medicare.hospital.entity.enums.StaffType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StaffProfileRepository extends JpaRepository<StaffProfile, Long> {
    Optional<StaffProfile> findByUserId(Long userId);
    boolean existsByEmployeeCodeIgnoreCase(String employeeCode);

    @Query("SELECT s FROM StaffProfile s JOIN FETCH s.user JOIN FETCH s.department WHERE s.staffType = :staffType ORDER BY s.user.fullName ASC")
    List<StaffProfile> findByStaffTypeWithDetails(@Param("staffType") StaffType staffType);

    @Query("SELECT s FROM StaffProfile s JOIN FETCH s.user JOIN FETCH s.department ORDER BY s.staffType ASC, s.user.fullName ASC")
    List<StaffProfile> findAllWithDetails();

    @Query("SELECT s FROM StaffProfile s JOIN FETCH s.user u JOIN FETCH s.department d " +
           "WHERE s.staffType = 'DOCTOR' AND u.active = true AND s.publicDisplay = true AND d.active = true " +
           "ORDER BY u.fullName ASC")
    List<StaffProfile> findPublicDoctors();

    @Query("SELECT s FROM StaffProfile s JOIN FETCH s.user u JOIN FETCH s.department d " +
           "WHERE s.staffType = 'DOCTOR' AND d.id = :departmentId AND u.active = true AND s.publicDisplay = true " +
           "ORDER BY u.fullName ASC")
    List<StaffProfile> findPublicDoctorsByDepartment(@Param("departmentId") Long departmentId);

    @Query("SELECT s FROM StaffProfile s JOIN FETCH s.user JOIN FETCH s.department WHERE s.id = :id")
    Optional<StaffProfile> findByIdWithDetails(@Param("id") Long id);

    long countByStaffType(StaffType staffType);
    long countByStaffTypeAndUserActiveTrue(StaffType staffType);
    long countByDepartmentIdAndStaffTypeAndUserActiveTrue(Long departmentId, StaffType staffType);
}
