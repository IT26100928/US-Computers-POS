
package com.uscomputers.pos.uscomputerspos.service;

import com.uscomputers.pos.uscomputerspos.entity.User;
import com.uscomputers.pos.uscomputerspos.entity.Role;
import com.uscomputers.pos.uscomputerspos.repository.UserRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.session.SessionRegistry;
import org.springframework.security.core.session.SessionInformation;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;

@Service
public class UserManagementService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final SessionRegistry sessionRegistry;

    public UserManagementService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            SessionRegistry sessionRegistry) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.sessionRegistry = sessionRegistry;
    }

    // Get all users
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    // Get user by ID
    public User getUserById(Long id) {

        return userRepository.findById(id)
                .orElseThrow(() ->
                        new RuntimeException("User not found!")
                );
    }

    // Create new user
    public User createUser(User user) {

        validateUser(user);

        // Validate password before encryption
        if (user.getPassword() == null
                || user.getPassword().isBlank()) {

            throw new RuntimeException("Password is required!");
        }

        user.setUsername(user.getUsername().trim());
        user.setFullName(user.getFullName().trim());

        if (userRepository.existsByUsername(user.getUsername())) {

            throw new RuntimeException(
                    "Username already exists!"
            );
        }

        // Encrypt password using BCrypt
        user.setPassword(
                passwordEncoder.encode(user.getPassword())
        );

        user.setActive(true);

        return userRepository.save(user);
    }

    // Update existing user

    @Transactional
    public User updateUser(Long id, User updatedUser) {

        User existingUser = getUserById(id);

        // Protect the original Super Admin account
        if (existingUser.getRole() == Role.SUPER_ADMIN) {
            throw new RuntimeException(
                    "Super Admin account cannot be modified through User Management!"
            );
        }

        validateUser(updatedUser);

        String newUsername = updatedUser.getUsername().trim();

        // Check duplicate username
        if (userRepository.existsByUsernameAndIdNot(newUsername, id)) {
            throw new RuntimeException(
                    "Username already exists!"
            );
        }

        boolean passwordProvided =
                updatedUser.getPassword() != null
                        && !updatedUser.getPassword().isBlank();

        boolean securityDetailsChanged =
                !existingUser.getUsername().equals(newUsername)
                        || existingUser.getRole() != updatedUser.getRole()
                        || passwordProvided;

        // Expire existing sessions before changing security details
        if (securityDetailsChanged) {
            expireUserSessions(existingUser.getUsername());
        }

        existingUser.setUsername(newUsername);

        existingUser.setFullName(
                updatedUser.getFullName().trim()
        );

        existingUser.setRole(updatedUser.getRole());

        // Update password only when a new password is provided
        if (passwordProvided) {
            existingUser.setPassword(
                    passwordEncoder.encode(updatedUser.getPassword())
            );
        }

        return userRepository.save(existingUser);
    }



    @Transactional
    public void changeUserStatus(Long id, boolean active) {

        User user = getUserById(id);

        // Expire all existing sessions when account is deactivated
        if (!active) {
            expireUserSessions(user.getUsername());
        }

        user.setActive(active);
        userRepository.save(user);

        // Expire all existing sessions when account is deactivated
        if (!active) {

            for (Object principal : sessionRegistry.getAllPrincipals()) {

                if (principal instanceof UserDetails userDetails
                        && userDetails.getUsername().equals(user.getUsername())) {

                    for (SessionInformation session :
                            sessionRegistry.getAllSessions(principal, false)) {

                        session.expireNow();
                    }
                }
            }
        }
    }


    // Validate user information
    private void validateUser(User user) {

        if (user.getUsername() == null
                || user.getUsername().isBlank()) {

            throw new RuntimeException(
                    "Username is required!"
            );
        }

        if (user.getFullName() == null
                || user.getFullName().isBlank()) {

            throw new RuntimeException(
                    "Full name is required!"
            );
        }

        if (user.getRole() == null
                || user.getRole() == Role.SUPER_ADMIN) {

            throw new RuntimeException(
                    "Invalid user role!"
            );
        }
    }

    private void expireUserSessions(String username) {

        for (Object principal : sessionRegistry.getAllPrincipals()) {

            if (principal instanceof UserDetails userDetails
                    && userDetails.getUsername().equals(username)) {

                for (SessionInformation session :
                        sessionRegistry.getAllSessions(principal, false)) {

                    session.expireNow();
                }
            }
        }
    }

}
