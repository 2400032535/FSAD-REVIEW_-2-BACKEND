package com.activityhub.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FacultyStatsDTO {
    private Long id;
    private String name;
    private String email;
    private String facultyId; // mapped from studentId column
    private List<EventSummaryDTO> events;
}
