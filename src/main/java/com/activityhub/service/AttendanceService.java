package com.activityhub.service;

import com.activityhub.dto.AttendanceDTO;
import com.activityhub.entity.Attendance;
import com.activityhub.entity.Event;
import com.activityhub.entity.User;
import com.activityhub.exception.ResourceNotFoundException;
import com.activityhub.repository.AttendanceRepository;
import com.activityhub.repository.EventRepository;
import com.activityhub.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.Authentication;
import com.activityhub.dto.FinalizeAttendanceRequestDTO;
import com.activityhub.entity.EventAttendanceSummary;
import com.activityhub.repository.EventAttendanceSummaryRepository;
import com.activityhub.entity.StudentCategoryReport;
import com.activityhub.repository.StudentCategoryReportRepository;

@Service
public class AttendanceService {

    @Autowired
    private AttendanceRepository attendanceRepository;
    
    @Autowired
    private EventRepository eventRepository;
    
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EventAttendanceSummaryRepository summaryRepository;

    @Autowired
    private StudentCategoryReportRepository categoryReportRepository;

    @Transactional
    public AttendanceDTO markAttendance(AttendanceDTO dto) {
        Event event = eventRepository.findById(dto.getEventId())
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
                
        if (event.isAttendanceLocked()) {
            throw new RuntimeException("Attendance for this event is locked and cannot be modified.");
        }

        checkOwnership(event);

        User student = userRepository.findById(dto.getStudentId())
                .orElseThrow(() -> new ResourceNotFoundException("Student not found"));

        Attendance attendance = attendanceRepository.findByEventIdAndStudentId(dto.getEventId(), dto.getStudentId())
                .orElseGet(() -> new Attendance());

        attendance.setEvent(event);
        attendance.setEventName(event.getName());
        attendance.setStudent(student);
        attendance.setStudentName(student.getName());
        attendance.setAttended(dto.isAttended());
        attendance.setPoints(dto.isAttended() ? event.getDefaultPoints() : 0);
        attendance.setMarkedAt(LocalDateTime.now());

        Attendance saved = attendanceRepository.save(attendance);
        return mapToDTO(saved);
    }

    @Transactional
    public String finalizeAttendance(Long eventId) {
        // Fallback for simple finalize
        Event event = eventRepository.findById(eventId)
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));
        
        event.setAttendanceLocked(true);
        eventRepository.save(event);
        return "Attendance finalized and locked for event: " + event.getName();
    }

    @Transactional
    public String bulkFinalizeAttendance(FinalizeAttendanceRequestDTO request) {
        Event event = eventRepository.findById(request.getEventId())
                .orElseThrow(() -> new ResourceNotFoundException("Event not found"));

        if (event.isAttendanceLocked()) {
            throw new RuntimeException("Attendance for this event is locked and cannot be modified.");
        }

        checkOwnership(event);

        int totalPresent = 0;
        int totalAbsent = 0;
        int totalPointsAwarded = 0;

        for (FinalizeAttendanceRequestDTO.AttendanceItemDTO record : request.getRecords()) {
            User student = userRepository.findById(record.getStudentId()).orElse(null);
            if (student != null) {
                Attendance attendance = attendanceRepository.findByEventIdAndStudentId(event.getId(), student.getId())
                        .orElseGet(() -> new Attendance());
                
                attendance.setEvent(event);
                attendance.setEventName(event.getName());
                attendance.setStudent(student);
                attendance.setStudentName(student.getName());
                attendance.setAttended(record.isAttended());
                int points = record.isAttended() ? event.getDefaultPoints() : 0;
                attendance.setPoints(points);
                attendance.setMarkedAt(LocalDateTime.now());
                
                attendanceRepository.save(attendance);
                
                if (record.isAttended()) {
                    totalPresent++;
                    totalPointsAwarded += points;
                } else {
                    totalAbsent++;
                }
                
                // Add the Student Category Report entry
                StudentCategoryReport report = categoryReportRepository.findByEventIdAndStudentId(event.getId(), student.getId())
                        .orElseGet(() -> new StudentCategoryReport());
                report.setStudent(student);
                report.setEvent(event);
                report.setStudentName(student.getName());
                report.setEventName(event.getName());
                report.setCategory(event.getType() != null ? event.getType() : "General");
                report.setPointsEarned(points);
                report.setAttended(record.isAttended());
                
                categoryReportRepository.save(report);
            }
        }

        event.setAttendanceLocked(true);
        eventRepository.save(event);

        // Calculate and save the Event Summary Table record for database inspection
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String currentAdminEmail = auth != null ? auth.getName() : "Unknown Admin";
        
        User admin = userRepository.findByEmail(currentAdminEmail).orElse(null);
        String adminName = admin != null ? admin.getName() : "System";

        EventAttendanceSummary summary = summaryRepository.findByEventId(event.getId())
                .orElseGet(() -> new EventAttendanceSummary());
                
        summary.setEvent(event);
        summary.setEventName(event.getName());
        summary.setTotalRegistered(request.getRecords().size());
        summary.setTotalPresent(totalPresent);
        summary.setTotalAbsent(totalAbsent);
        summary.setTotalPointsAwarded(totalPointsAwarded);
        summary.setFinalizedByAdminName(adminName);
        summary.setFinalizedAt(LocalDateTime.now());
        
        summaryRepository.save(summary);

        return "Attendance securely summarized and recorded into database tables!";
    }

    public List<AttendanceDTO> getAttendanceByEvent(Long eventId) {
        return attendanceRepository.findByEventId(eventId).stream()
                .map(this::mapToDTO)
                .collect(Collectors.toList());
    }

    private AttendanceDTO mapToDTO(Attendance attendance) {
        return AttendanceDTO.builder()
                .id(attendance.getId())
                .eventId(attendance.getEvent().getId())
                .studentId(attendance.getStudent().getId())
                .studentName(attendance.getStudent().getName())
                .attended(attendance.isAttended())
                .points(attendance.getPoints())
                .build();
    }

    private void checkOwnership(Event event) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        
        if (isAdmin) return;

        String email = auth.getName();
        if (event.getCreator() == null || !event.getCreator().getEmail().equals(email)) {
            throw new RuntimeException("You do not have permission to modify attendance for this event.");
        }
    }
}
