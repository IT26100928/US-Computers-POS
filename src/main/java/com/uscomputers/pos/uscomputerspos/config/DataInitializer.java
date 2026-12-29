package com.uscomputers.pos.uscomputerspos.config;

import com.uscomputers.pos.uscomputerspos.entity.Role;
import com.uscomputers.pos.uscomputerspos.entity.User;
import com.uscomputers.pos.uscomputerspos.repository.UserRepository;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DataInitializer {

    @Bean
    public CommandLineRunner createSuperAdmin(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        return args -> {

            if (!userRepository.existsByUsername("superadmin")) {

                User admin = new User();

                admin.setUsername("superadmin");
                admin.setPassword(
                    passwordEncoder.encode("ChangeMe@123")
                );
                admin.setFullName("System Super Admin");
                admin.setRole(Role.SUPER_ADMIN);
                admin.setActive(true);

                userRepository.save(admin);

                System.out.println("Super Admin created successfully!");
            }
        };
    }
}
