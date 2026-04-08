package com.activityhub.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AttendanceDTO {
    private Long id;
    private Long eventId;
    private Long studentId;
    private String studentName; // useful for frontend lists
    private boolean attended;
    private Integer points;
}
