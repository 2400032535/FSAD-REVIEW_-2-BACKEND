package com.activityhub.repository;

import com.activityhub.entity.EventAttendanceSummary;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EventAttendanceSummaryRepository extends JpaRepository<EventAttendanceSummary, Long> {
    Optional<EventAttendanceSummary> findByEventId(Long eventId);
}
