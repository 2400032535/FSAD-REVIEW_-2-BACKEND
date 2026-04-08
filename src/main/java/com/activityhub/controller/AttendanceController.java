package com.activityhub.controller;

import com.activityhub.dto.AttendanceDTO;
import com.activityhub.dto.FinalizeAttendanceRequestDTO;
import com.activityhub.service.AttendanceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {

    @Autowired
    private AttendanceService attendanceService;

    @GetMapping("/event/{eventId}")
    public ResponseEntity<List<AttendanceDTO>> getAttendanceByEvent(@PathVariable Long eventId) {
        return ResponseEntity.ok(attendanceService.getAttendanceByEvent(eventId));
    }

    @PostMapping("/mark")
    public ResponseEntity<AttendanceDTO> markAttendance(@RequestBody AttendanceDTO dto) {
        return ResponseEntity.ok(attendanceService.markAttendance(dto));
    }

    @PostMapping("/finalize/{eventId}")
    public ResponseEntity<?> finalizeAttendance(@PathVariable Long eventId) {
        String msg = attendanceService.finalizeAttendance(eventId);
        return ResponseEntity.ok().body("{\"message\": \"" + msg + "\"}");
    }

    @PostMapping("/bulk-finalize")
    public ResponseEntity<?> bulkFinalizeAttendance(@RequestBody FinalizeAttendanceRequestDTO request) {
        String msg = attendanceService.bulkFinalizeAttendance(request);
        return ResponseEntity.ok().body("{\"message\": \"" + msg + "\"}");
    }
}
