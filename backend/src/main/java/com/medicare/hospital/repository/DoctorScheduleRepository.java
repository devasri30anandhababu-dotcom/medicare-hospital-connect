package com.medicare.hospital.repository;

import com.medicare.hospital.entity.DoctorSchedule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.DayOfWeek;
import java.util.List;

public interface DoctorScheduleRepository extends JpaRepository<DoctorSchedule, Long> {
    List<DoctorSchedule> findByStaffIdAndActiveTrueOrderByDayOfWeekAscStartTimeAsc(Long staffId);
    List<DoctorSchedule> findByStaffIdOrderByDayOfWeekAscStartTimeAsc(Long staffId);
    List<DoctorSchedule> findByStaffIdAndDayOfWeekAndActiveTrueOrderByStartTimeAsc(Long staffId, DayOfWeek dayOfWeek);
    void deleteByStaffId(Long staffId);
}
