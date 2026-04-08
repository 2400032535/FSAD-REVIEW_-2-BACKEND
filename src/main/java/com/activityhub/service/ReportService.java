package com.activityhub.service;

import com.activityhub.dto.AttendanceDTO;
import com.activityhub.entity.Attendance;
// removed unused imports
import com.activityhub.exception.ResourceNotFoundException;
import com.activityhub.repository.AttendanceRepository;
import com.activityhub.repository.EventRepository;
import com.activityhub.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ReportService {

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private EventRepository eventRepository;

    @Autowired
    private UserRepository userRepository;

    public List<AttendanceDTO> getStudentReport(Long studentId) {
        if (!userRepository.existsById(studentId)) {
            throw new ResourceNotFoundException("Student not found");
        }
                
        return attendanceRepository.findByStudentId(studentId).stream()
                .map(attendance -> AttendanceDTO.builder()
                        .id(attendance.getId())
                        .eventId(attendance.getEvent().getId())
                        .studentId(attendance.getStudent().getId())
                        .studentName(attendance.getStudent().getName())
                        .attended(attendance.isAttended())
                        .points(attendance.getPoints())
                        .build())
                .collect(Collectors.toList());
    }

    public String exportEventAttendanceToCsv(Long eventId) {
        if (!eventRepository.existsById(eventId)) {
            throw new ResourceNotFoundException("Event not found");
        }
                
        List<Attendance> attendances = attendanceRepository.findByEventId(eventId);

        StringBuilder csv = new StringBuilder();
        csv.append("Student ID,Student Name,Attended,Points Awarded\n");

        for (Attendance a : attendances) {
            csv.append(a.getStudent().getId()).append(",")
               .append(escapeSpecialCharacters(a.getStudent().getName())).append(",")
               .append(a.isAttended() ? "Yes" : "No").append(",")
               .append(a.getPoints()).append("\n");
        }

        return csv.toString();
    }
    
    private String escapeSpecialCharacters(String data) {
        String escapedData = data.replaceAll("\\R", " ");
        if (data.contains(",") || data.contains("\"") || data.contains("'")) {
            data = data.replace("\"", "\"\"");
            escapedData = "\"" + data + "\"";
        }
        return escapedData;
    }
}
