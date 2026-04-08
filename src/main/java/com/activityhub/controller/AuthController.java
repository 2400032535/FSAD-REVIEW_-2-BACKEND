package com.activityhub.controller;

import com.activityhub.dto.AuthRequestDTO;
import com.activityhub.dto.AuthResponseDTO;
import com.activityhub.entity.User;
import com.activityhub.service.AuthService;
import com.activityhub.dto.UserDTO;
import com.activityhub.dto.FacultyStatsDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<?> registerUser(@RequestBody User user, @RequestParam(defaultValue = "STUDENT") String role) {
        String msg = authService.registerUser(user, role);
        return ResponseEntity.ok().body("{\"message\": \"" + msg + "\"}");
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponseDTO> authenticateUser(@RequestBody AuthRequestDTO loginRequest) {
        return ResponseEntity.ok(authService.login(loginRequest));
    }

    @PostMapping("/send-otp")
    public ResponseEntity<?> sendOtp(@RequestParam String email) {
        authService.sendOtp(email);
        return ResponseEntity.ok().body("{\"message\": \"OTP sent successfully\"}");
    }

    @PostMapping("/verify-otp")
    public ResponseEntity<?> verifyOtp(@RequestParam String email, @RequestParam String otp) {
        String msg = authService.verifyOtp(email, otp);
        return ResponseEntity.ok().body("{\"message\": \"" + msg + "\"}");
    }

    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(@RequestParam String currentPassword, @RequestParam String newPassword) {
        String msg = authService.changePassword(currentPassword, newPassword);
        return ResponseEntity.ok().body("{\"message\": \"" + msg + "\"}");
    }

    @GetMapping("/me")
    public ResponseEntity<?> getMe() {
        return ResponseEntity.ok(authService.getMe());
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<?> forgotPassword(@RequestParam String email) {
        authService.forgotPassword(email);
        return ResponseEntity.ok().body("{\"message\": \"Password reset OTP sent to your email.\"}");
    }

    @PostMapping("/reset-password")
    public ResponseEntity<?> resetPassword(@RequestParam String email, @RequestParam String otp, @RequestParam String newPassword) {
        String msg = authService.resetPassword(email, otp, newPassword);
        return ResponseEntity.ok().body("{\"message\": \"" + msg + "\"}");
    }

    @GetMapping("/faculty/pending")
    public ResponseEntity<?> getPendingFaculty() {
        return ResponseEntity.ok(authService.getPendingFaculty());
    }

    @PostMapping("/faculty/approve/{id}")
    public ResponseEntity<?> approveFaculty(@PathVariable Long id) {
        String msg = authService.approveFaculty(id);
        return ResponseEntity.ok().body("{\"message\": \"" + msg + "\"}");
    }

    @GetMapping("/faculty/all")
    public ResponseEntity<List<UserDTO>> getAllFaculty() {
        return ResponseEntity.ok(authService.getAllFaculty());
    }

    @GetMapping("/faculty/{id}/stats")
    public ResponseEntity<FacultyStatsDTO> getFacultyStats(@PathVariable Long id) {
        return ResponseEntity.ok(authService.getFacultyStats(id));
    }
}
