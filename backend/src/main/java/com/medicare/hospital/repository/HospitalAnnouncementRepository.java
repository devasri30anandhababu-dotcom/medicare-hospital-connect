package com.medicare.hospital.repository;

import com.medicare.hospital.entity.HospitalAnnouncement;
import com.medicare.hospital.entity.enums.AnnouncementTargetRole;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface HospitalAnnouncementRepository extends JpaRepository<HospitalAnnouncement, Long> {

    @Query("SELECT a FROM HospitalAnnouncement a LEFT JOIN FETCH a.department JOIN FETCH a.createdBy " +
           "ORDER BY a.createdAt DESC")
    List<HospitalAnnouncement> findAllWithDetails();

    @Query("SELECT a FROM HospitalAnnouncement a LEFT JOIN FETCH a.department JOIN FETCH a.createdBy " +
           "WHERE a.active = true AND (a.expiresAt IS NULL OR a.expiresAt >= :today) " +
           "AND (a.targetRole = 'ALL' OR a.targetRole = :targetRole) " +
           "ORDER BY a.createdAt DESC")
    List<HospitalAnnouncement> findActiveForRole(@Param("targetRole") AnnouncementTargetRole targetRole,
                                                 @Param("today") LocalDate today);
}
