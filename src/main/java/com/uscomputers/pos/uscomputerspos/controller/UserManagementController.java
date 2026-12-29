
package com.uscomputers.pos.uscomputerspos.controller;

import com.uscomputers.pos.uscomputerspos.entity.Role;
import com.uscomputers.pos.uscomputerspos.entity.User;
import com.uscomputers.pos.uscomputerspos.service.UserManagementService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Arrays;

@Controller
@RequestMapping("/users")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class UserManagementController {

    private final UserManagementService userManagementService;

    public UserManagementController(
            UserManagementService userManagementService) {

        this.userManagementService = userManagementService;
    }

    // Display all users
    @GetMapping
    public String listUsers(Model model) {

        model.addAttribute(
                "users",
                userManagementService.getAllUsers()
        );

        return "users";
    }

    // Show create form
    @GetMapping("/new")
    public String showCreateUserForm(Model model) {

        model.addAttribute("user", new User());

        model.addAttribute("roles",
                Arrays.stream(Role.values())
                        .filter(role -> role != Role.SUPER_ADMIN)
                        .toList());

        model.addAttribute("isEdit", false);

        return "add-user";
    }

    // Create user
    @PostMapping("/save")
    public String saveUser(
            @ModelAttribute User user,
            RedirectAttributes redirectAttributes) {

        try {

            userManagementService.createUser(user);

            redirectAttributes.addFlashAttribute(
                    "success",
                    "User created successfully!"
            );

            return "redirect:/users";

        } catch (RuntimeException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );

            return "redirect:/users/new";
        }
    }

    // Show edit form
    @GetMapping("/edit/{id}")
    public String editUser(
            @PathVariable Long id,
            Model model) {

        User user = userManagementService.getUserById(id);

        model.addAttribute("user", user);

        model.addAttribute("roles",
                Arrays.stream(Role.values())
                        .filter(role -> role != Role.SUPER_ADMIN)
                        .toList());

        model.addAttribute("isEdit", true);

        return "add-user";
    }

    // Update user
    @PostMapping("/update/{id}")
    public String updateUser(
            @PathVariable Long id,
            @ModelAttribute User user,
            RedirectAttributes redirectAttributes) {

        try {

            userManagementService.updateUser(id, user);

            redirectAttributes.addFlashAttribute(
                    "success",
                    "User updated successfully!"
            );

        } catch (RuntimeException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );
        }

        return "redirect:/users";
    }

    // Activate or deactivate user
    @PostMapping("/status/{id}")
    public String changeUserStatus(
            @PathVariable Long id,
            @RequestParam boolean active,
            RedirectAttributes redirectAttributes) {

        try {

            userManagementService.changeUserStatus(id, active);

            redirectAttributes.addFlashAttribute(
                    "success",
                    active
                            ? "User activated successfully!"
                            : "User deactivated successfully!"
            );

        } catch (RuntimeException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );
        }

        return "redirect:/users";
    }
}
