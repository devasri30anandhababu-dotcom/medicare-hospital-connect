package com.medicare.hospital.repository;

import com.medicare.hospital.entity.NurseSchedule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NurseScheduleRepository extends JpaRepository<NurseSchedule, Long> {
    List<NurseSchedule> findByStaffIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(Long staffId);
    List<NurseSchedule> findByStaffIdOrderByDayOfWeekAscStartTimeAsc(Long staffId);
    void deleteByStaffId(Long staffId);
}
