package com.activityhub;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import com.activityhub.entity.ERole;
import com.activityhub.entity.Role;
import com.activityhub.entity.User;
import com.activityhub.repository.RoleRepository;
import com.activityhub.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootApplication
@EnableAsync
public class ActivityHubApplication {

    public static void main(String[] args) {
        SpringApplication.run(ActivityHubApplication.class, args);
    }

    @Bean
    public CommandLineRunner initAdmin(UserRepository userRepository, RoleRepository roleRepository, PasswordEncoder passwordEncoder) {
        return args -> {
            // 1. Initialize DB roles if they don't exist
            if (roleRepository.findByName(ERole.ROLE_ADMIN).isEmpty()) {
                roleRepository.save(new Role(null, ERole.ROLE_ADMIN));
            }
            if (roleRepository.findByName(ERole.ROLE_STUDENT).isEmpty()) {
                roleRepository.save(new Role(null, ERole.ROLE_STUDENT));
            }
            if (roleRepository.findByName(ERole.ROLE_FACULTY).isEmpty()) {
                roleRepository.save(new Role(null, ERole.ROLE_FACULTY));
            }
            
            Role adminRole = roleRepository.findByName(ERole.ROLE_ADMIN).get();
            
            // 2. Safely initialize default admin
            userRepository.findByEmail("admin").ifPresentOrElse(admin -> {
                if (!admin.getRoles().contains(adminRole)) {
                    admin.getRoles().add(adminRole);
                    admin.setVerified(true);
                    userRepository.save(admin);
                    System.out.println("✅ Existing 'admin' user elevated to ADMIN role via new roles table.");
                }
            }, () -> {
                User admin = User.builder()
                        .name("Administrator")
                        .email("admin")
                        .password(passwordEncoder.encode("admin123"))
                        .isVerified(true)
                        .isApproved(true)
                        .role("ADMIN")
                        .build();
                admin.getRoles().add(adminRole);
                userRepository.save(admin);
                System.out.println("✅ Default Admin Profile created successfully.");
            });
        };
    }

}
