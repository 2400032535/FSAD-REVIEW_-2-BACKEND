package com.activityhub.controller;

import com.activityhub.dto.UserDTO;

import com.activityhub.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@CrossOrigin(origins = "*", maxAge = 3600)
@RestController
@RequestMapping("/api/users")
public class UserController {

    @Autowired
    private UserRepository userRepository;

    @GetMapping
    public ResponseEntity<List<UserDTO>> getAllUsers() {
        List<UserDTO> users = userRepository.findAll().stream()
                .map(user -> UserDTO.builder()
                        .id(user.getId())
                        .name(user.getName())
                        .email(user.getEmail())
                        .role(user.getRoles().stream().findFirst()
                                .map(r -> r.getName().name().replace("ROLE_", ""))
                                .orElse("STUDENT"))
                        .isVerified(user.isVerified())
                        .build())
                .collect(Collectors.toList());
        return ResponseEntity.ok(users);
    }
}
