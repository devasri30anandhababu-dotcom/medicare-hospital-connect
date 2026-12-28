package com.medicare.hospital.repository;

import com.medicare.hospital.entity.LeaveRequest;
import com.medicare.hospital.entity.enums.LeaveStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    @Query("SELECT lr FROM LeaveRequest lr JOIN FETCH lr.staff s JOIN FETCH s.user JOIN FETCH s.department " +
           "ORDER BY CASE lr.status WHEN 'PENDING' THEN 0 WHEN 'APPROVED' THEN 1 ELSE 2 END, lr.createdAt DESC")
    List<LeaveRequest> findAllWithDetails();

    @Query("SELECT lr FROM LeaveRequest lr JOIN FETCH lr.staff s JOIN FETCH s.user JOIN FETCH s.department " +
           "WHERE lr.status = :status ORDER BY lr.createdAt DESC")
    List<LeaveRequest> findByStatusWithDetails(@Param("status") LeaveStatus status);

    @Query("SELECT lr FROM LeaveRequest lr JOIN FETCH lr.staff s JOIN FETCH s.user JOIN FETCH s.department " +
           "WHERE s.id = :staffId ORDER BY lr.createdAt DESC")
    List<LeaveRequest> findByStaffIdOrderByCreatedAtDesc(@Param("staffId") Long staffId);

    @Query("SELECT lr FROM LeaveRequest lr " +
           "WHERE lr.staff.id = :staffId AND lr.status = 'APPROVED' " +
           "AND lr.startDate <= :date AND lr.endDate >= :date " +
           "ORDER BY lr.endDate DESC")
    List<LeaveRequest> findApprovedLeavesOnDate(@Param("staffId") Long staffId, @Param("date") LocalDate date);

    @Query("SELECT COUNT(lr) > 0 FROM LeaveRequest lr " +
           "WHERE lr.staff.id = :staffId AND lr.status = 'APPROVED' " +
           "AND (:excludeId IS NULL OR lr.id <> :excludeId) " +
           "AND lr.startDate <= :endDate AND lr.endDate >= :startDate")
    boolean existsOverlappingApprovedLeave(@Param("staffId") Long staffId,
                                           @Param("startDate") LocalDate startDate,
                                           @Param("endDate") LocalDate endDate,
                                           @Param("excludeId") Long excludeId);

    long countByStatus(LeaveStatus status);
}
