package com.activityhub.service;

import com.activityhub.dto.AuthRequestDTO;
import com.activityhub.dto.AuthResponseDTO;
import com.activityhub.dto.UserDTO;
import com.activityhub.entity.OtpVerification;
import com.activityhub.entity.User;
import com.activityhub.exception.ResourceNotFoundException;
import com.activityhub.repository.RoleRepository;
import com.activityhub.repository.OtpVerificationRepository;
import com.activityhub.repository.UserRepository;
import com.activityhub.entity.ERole;
import com.activityhub.entity.Role;
import com.activityhub.repository.EventRepository;
import com.activityhub.repository.AttendanceRepository;
import com.activityhub.security.JwtUtils;
import com.activityhub.dto.FacultyStatsDTO;
import com.activityhub.dto.EventSummaryDTO;
import com.activityhub.util.EmailUtil;
import com.activityhub.util.OtpUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;
// removed import java.util.Optional;

@Service
public class AuthService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private OtpVerificationRepository otpRepository;
    
    @Autowired
    private EventRepository eventRepository;
    
    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtUtils jwtUtils;

    @Autowired
    private EmailUtil emailUtil;

    @Autowired
    private OtpUtil otpUtil;

    @Transactional
    public String registerUser(User user, String roleName) {
        if (userRepository.existsByEmail(user.getEmail())) {
            throw new RuntimeException("Error: Email is already taken!");
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setVerified(false);
        user.setCreatedAt(LocalDateTime.now());
        
        ERole selectedERole = roleName.equalsIgnoreCase("FACULTY") ? ERole.ROLE_FACULTY : ERole.ROLE_STUDENT;
        Role selectedRole = roleRepository.findByName(selectedERole)
                .orElseThrow(() -> new RuntimeException("Error: Role is not found."));
        
        user.getRoles().add(selectedRole);
        
        // Students are auto-approved, Faculty require admin approval
        user.setApproved(selectedERole == ERole.ROLE_STUDENT);
        user.setRole(selectedERole.name().replace("ROLE_", ""));
        
        userRepository.save(user);

        sendOtp(user.getEmail());

        return "User registered successfully! Please check your email for OTP verification.";
    }

    public void sendOtp(String email) {
        String otp = otpUtil.generateOtp();
        
        otpRepository.findByEmail(email).ifPresent(otpRepository::delete);

        OtpVerification otpEntity = new OtpVerification();
        otpEntity.setEmail(email);
        otpEntity.setOtp(otp);
        otpEntity.setExpiryDate(LocalDateTime.now().plusMinutes(5));
        otpEntity.setVerified(false);
        otpRepository.save(otpEntity);

        emailUtil.sendVerificationOtp(email, otp);
    }

    @Transactional
    public String verifyOtp(String email, String otp) {
        OtpVerification otpEntity = otpRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("OTP not found for this email"));

        if (otpEntity.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("OTP has expired. Please request a new one.");
        }

        if (!otpEntity.getOtp().equals(otp)) {
            throw new RuntimeException("Invalid OTP");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        
        user.setVerified(true);
        userRepository.save(user);

        otpEntity.setVerified(true);
        otpRepository.save(otpEntity);

        return "Email verified successfully.";
    }

    public AuthResponseDTO login(AuthRequestDTO loginRequest) {
        String identifier = loginRequest.getEmail(); // The frontend field is named 'email' but can contain ID
        
        User user = userRepository.findByEmail(identifier)
                .or(() -> userRepository.findByStudentId(identifier))
                .orElseThrow(() -> new ResourceNotFoundException("User not found with identifier: " + identifier));

        if (!user.isVerified()) {
            throw new RuntimeException("Please verify your email via OTP before logging in.");
        }

        boolean isFaculty = user.getRoles().stream()
                .anyMatch(r -> r.getName() == ERole.ROLE_FACULTY)
                || "FACULTY".equalsIgnoreCase(user.getRole());
        
        if (isFaculty && !user.isApproved()) {
            throw new RuntimeException("Your faculty account is pending administrator approval.");
        }

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginRequest.getEmail(), loginRequest.getPassword()));

        SecurityContextHolder.getContext().setAuthentication(authentication);
        String jwt = jwtUtils.generateJwtToken(authentication);

        UserDTO userDTO = UserDTO.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRoles().stream().findFirst()
                        .map(r -> r.getName().name().replace("ROLE_", ""))
                        .orElse("STUDENT"))
                .studentId(user.getStudentId())
                .isVerified(user.isVerified())
                .isApproved(user.isApproved())
                .build();

        return new AuthResponseDTO(jwt, userDTO, "Login successful");
    }

    @Transactional
    public String changePassword(String currentPassword, String newPassword) {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
            throw new RuntimeException("Current password does not match");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        
        return "Password changed successfully";
    }

    public UserDTO getMe() {
        String email = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        return UserDTO.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .role(user.getRoles().stream().findFirst()
                        .map(r -> r.getName().name().replace("ROLE_", ""))
                        .orElse("STUDENT"))
                .studentId(user.getStudentId())
                .isApproved(user.isApproved())
                .build();
    }

    public List<UserDTO> getPendingFaculty() {
        return userRepository.findAll().stream()
                .filter(u -> "FACULTY".equalsIgnoreCase(u.getRole()) || u.getRoles().stream().anyMatch(r -> r.getName() == ERole.ROLE_FACULTY))
                .filter(u -> !u.isApproved())
                .map(u -> UserDTO.builder()
                        .id(u.getId())
                        .name(u.getName())
                        .email(u.getEmail())
                        .role("FACULTY")
                        .studentId(u.getStudentId())
                        .isVerified(u.isVerified())
                        .isApproved(u.isApproved())
                        .build())
                .collect(Collectors.toList());
    }

    @Transactional
    public String approveFaculty(Long facultyId) {
        User faculty = userRepository.findById(facultyId)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty not found"));
        
        faculty.setApproved(true);
        faculty.setRole("FACULTY");
        
        // Ensure the roles Set is also synchronized
        Role facultyRole = roleRepository.findByName(ERole.ROLE_FACULTY)
                .orElseThrow(() -> new RuntimeException("Error: Faculty role not found."));
        if (!faculty.getRoles().contains(facultyRole)) {
            faculty.getRoles().add(facultyRole);
        }
        
        userRepository.save(faculty);
        return "Faculty member '" + faculty.getName() + "' has been approved successfully.";
    }

    public void forgotPassword(String email) {
        userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));

        String otp = otpUtil.generateOtp();
        
        otpRepository.findByEmail(email).ifPresent(otpRepository::delete);

        OtpVerification otpEntity = new OtpVerification();
        otpEntity.setEmail(email);
        otpEntity.setOtp(otp);
        otpEntity.setExpiryDate(LocalDateTime.now().plusMinutes(10));
        otpEntity.setVerified(false);
        otpRepository.save(otpEntity);

        emailUtil.sendPasswordResetOtp(email, otp);
    }

    @Transactional
    public String resetPassword(String email, String otp, String newPassword) {
        OtpVerification otpEntity = otpRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("OTP not found for this email"));

        if (otpEntity.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new RuntimeException("OTP has expired. Please request a new one.");
        }

        if (!otpEntity.getOtp().equals(otp)) {
            throw new RuntimeException("Invalid OTP");
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);

        otpRepository.delete(otpEntity);

        return "Password reset successfully.";
    }

    public List<UserDTO> getAllFaculty() {
        return userRepository.findAll().stream()
                .filter(u -> "FACULTY".equalsIgnoreCase(u.getRole()) || u.getRoles().stream().anyMatch(r -> r.getName() == ERole.ROLE_FACULTY))
                .filter(u -> u.isApproved())
                .map(u -> UserDTO.builder()
                        .id(u.getId())
                        .name(u.getName())
                        .email(u.getEmail())
                        .role("FACULTY")
                        .studentId(u.getStudentId()) // This is their faculty ID
                        .isVerified(u.isVerified())
                        .isApproved(u.isApproved())
                        .build())
                .collect(Collectors.toList());
    }

    public FacultyStatsDTO getFacultyStats(Long facultyId) {
        User user = userRepository.findById(facultyId)
                .orElseThrow(() -> new ResourceNotFoundException("Faculty not found"));

        List<EventSummaryDTO> events = eventRepository.findByCreatorId(facultyId).stream()
                .map(e -> {
                    long total = attendanceRepository.countByEventId(e.getId());
                    long attended = attendanceRepository.countByEventIdAndAttended(e.getId(), true);
                    return EventSummaryDTO.builder()
                            .id(e.getId())
                            .name(e.getName())
                            .type(e.getType())
                            .date(e.getDate())
                            .totalStudents(total)
                            .attendedCount(attended)
                            .absentCount(total - attended)
                            .build();
                })
                .collect(Collectors.toList());

        return FacultyStatsDTO.builder()
                .id(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .facultyId(user.getStudentId())
                .events(events)
                .build();
    }
}
