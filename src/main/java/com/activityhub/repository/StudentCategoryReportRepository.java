package com.activityhub.repository;

import com.activityhub.entity.StudentCategoryReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface StudentCategoryReportRepository extends JpaRepository<StudentCategoryReport, Long> {
    List<StudentCategoryReport> findByEventId(Long eventId);
    List<StudentCategoryReport> findByStudentId(Long studentId);
    Optional<StudentCategoryReport> findByEventIdAndStudentId(Long eventId, Long studentId);
}
