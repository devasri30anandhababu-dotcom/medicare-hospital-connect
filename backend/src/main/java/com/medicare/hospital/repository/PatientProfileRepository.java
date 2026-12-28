package com.medicare.hospital.repository;

import com.medicare.hospital.entity.PatientProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface PatientProfileRepository extends JpaRepository<PatientProfile, Long> {
    Optional<PatientProfile> findByUserId(Long userId);

    @Query("SELECT p FROM PatientProfile p JOIN FETCH p.user ORDER BY p.createdAt DESC")
    List<PatientProfile> findAllWithUserOrderByCreatedAtDesc();
}
