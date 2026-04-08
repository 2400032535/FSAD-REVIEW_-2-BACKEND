package com.activityhub.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FinalizeAttendanceRequestDTO {
    private Long eventId;
    private List<AttendanceItemDTO> records;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class AttendanceItemDTO {
        private Long studentId;
        private boolean attended;
    }
}
