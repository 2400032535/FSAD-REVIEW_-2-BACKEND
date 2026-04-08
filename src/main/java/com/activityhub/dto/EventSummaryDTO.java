package com.activityhub.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EventSummaryDTO {
    private Long id;
    private String name;
    private String type;
    private LocalDate date;
    private long totalStudents;
    private long attendedCount;
    private long absentCount;
}
