package com.activityhub.controller;

import com.activityhub.dto.AttendanceDTO;
import com.activityhub.service.ReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/reports")
public class ReportController {

    @Autowired
    private ReportService reportService;

    @GetMapping("/student/{id}")
    public ResponseEntity<List<AttendanceDTO>> getStudentReport(@PathVariable Long id) {
        return ResponseEntity.ok(reportService.getStudentReport(id));
    }

    @GetMapping("/export/event/{id}")
    public ResponseEntity<byte[]> exportEventAttendance(@PathVariable Long id) {
        String csvContent = reportService.exportEventAttendanceToCsv(id);
        
        byte[] bytes = csvContent.getBytes();
        
        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=event_" + id + "_attendance.csv");
        headers.setContentType(MediaType.parseMediaType("text/csv"));

        return ResponseEntity.ok()
                .headers(headers)
                .body(bytes);
    }
}
