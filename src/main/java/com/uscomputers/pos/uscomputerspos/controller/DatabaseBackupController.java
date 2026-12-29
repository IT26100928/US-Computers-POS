
package com.uscomputers.pos.uscomputerspos.controller;

import com.uscomputers.pos.uscomputerspos.service.DatabaseBackupService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.nio.file.Path;

@Controller
@RequestMapping("/database-backup")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class DatabaseBackupController {

    private final DatabaseBackupService databaseBackupService;

    public DatabaseBackupController(
            DatabaseBackupService databaseBackupService) {

        this.databaseBackupService = databaseBackupService;
    }

    // Display backup page
    @GetMapping
    public String showBackupPage(Model model) {

        try {
            model.addAttribute(
                    "backups",
                    databaseBackupService.getAvailableBackups()
            );

        } catch (IOException e) {

            model.addAttribute(
                    "error",
                    "Unable to load database backups."
            );
        }

        return "database-backup";
    }

    // Create database backup
    @PostMapping("/create")
    public String createBackup(
            RedirectAttributes redirectAttributes) {

        try {

            String backupPath =
                    databaseBackupService.createBackup();

            String fileName =
                    Path.of(backupPath).getFileName().toString();

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Database backup completed successfully! File: "
                            + fileName
            );

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Database backup was interrupted!"
            );

        } catch (Exception e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Database backup failed. Check MySQL settings and logs."
            );
        }

        return "redirect:/database-backup";
    }

    // Restore database backup
    @PostMapping("/restore")
    public String restoreBackup(
            @RequestParam String backupFile,
            @RequestParam String confirmation,
            RedirectAttributes redirectAttributes) {

        // Require explicit confirmation
        if (!"RESTORE".equals(confirmation)) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Please confirm database restoration by entering RESTORE."
            );

            return "redirect:/database-backup";
        }

        try {

            String safetyBackup =
                    databaseBackupService.restoreBackup(backupFile);

            String safetyFileName =
                    Path.of(safetyBackup).getFileName().toString();

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Database restoration completed successfully! "
                            + "Safety backup: " + safetyFileName
            );

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Database restoration was interrupted. "
                            + "Check database status and safety backup."
            );

        } catch (Exception e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Database restoration failed. "
                            + e.getMessage()
            );
        }

        return "redirect:/database-backup";
    }
}
