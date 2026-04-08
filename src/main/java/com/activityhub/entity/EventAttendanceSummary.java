package com.activityhub.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Entity
@Table(name = "event_attendance_summaries")
public class EventAttendanceSummary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(name = "event_name", nullable = false)
    private String eventName;

    @Column(name = "total_registered", nullable = false)
    private int totalRegistered;

    @Column(name = "total_present", nullable = false)
    private int totalPresent;

    @Column(name = "total_absent", nullable = false)
    private int totalAbsent;

    @Column(name = "total_points_awarded", nullable = false)
    private int totalPointsAwarded;

    @Column(name = "finalized_by_admin_name", nullable = false)
    private String finalizedByAdminName;

    @Column(name = "finalized_at", nullable = false)
    private LocalDateTime finalizedAt;
    
    @PrePersist
    protected void onCreate() {
        if (this.finalizedAt == null) {
            this.finalizedAt = LocalDateTime.now();
        }
    }
}
