package com.activityhub.repository;

import com.activityhub.entity.Attendance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    List<Attendance> findByEventId(Long eventId);
    List<Attendance> findByStudentId(Long studentId);
    Optional<Attendance> findByEventIdAndStudentId(Long eventId, Long studentId);
    long countByEventId(Long eventId);
    long countByEventIdAndAttended(Long eventId, boolean attended);
}
