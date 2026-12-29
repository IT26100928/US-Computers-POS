
package com.uscomputers.pos.uscomputerspos.controller;

import com.uscomputers.pos.uscomputerspos.entity.ShopSettings;
import com.uscomputers.pos.uscomputerspos.service.ShopSettingsService;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Controller
@RequestMapping("/shop-settings")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class ShopSettingsController {

    private final ShopSettingsService shopSettingsService;

    @Value("${app.shop.logo-directory:uploads/shop-logos}")
    private String logoDirectory;

    public ShopSettingsController(
            ShopSettingsService shopSettingsService) {

        this.shopSettingsService = shopSettingsService;
    }

    @GetMapping
    public String showSettings(Model model) {

        model.addAttribute(
                "settings",
                shopSettingsService.getSettings()
        );

        return "shop-settings";
    }

    @PostMapping("/save")
    public String saveSettings(
            @ModelAttribute ShopSettings settings,
            @RequestParam(value = "logoFile", required = false)
            MultipartFile logoFile,
            RedirectAttributes redirectAttributes) {

        try {

            // Upload logo only when a new file is selected
            if (logoFile != null && !logoFile.isEmpty()) {
                String logoPath = saveLogo(logoFile);
                settings.setLogoPath(logoPath);
            }

            shopSettingsService.saveSettings(settings);

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Shop settings updated successfully!"
            );

        } catch (Exception e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Unable to save settings: " + e.getMessage()
            );
        }

        return "redirect:/shop-settings";
    }

    private String saveLogo(MultipartFile file)
            throws IOException {

        // Maximum file size: 2 MB
        if (file.getSize() > 2 * 1024 * 1024) {
            throw new IllegalArgumentException(
                    "Logo must be smaller than 2 MB!"
            );
        }

        String contentType = file.getContentType();

        String extension;

        if ("image/png".equalsIgnoreCase(contentType)) {
            extension = ".png";

        } else if ("image/jpeg".equalsIgnoreCase(contentType)) {
            extension = ".jpg";

        } else {
            throw new IllegalArgumentException(
                    "Only PNG and JPG images are allowed!"
            );
        }

        // Verify that the uploaded file is a valid image
        BufferedImage image = ImageIO.read(file.getInputStream());

        if (image == null
                || image.getWidth() > 4000
                || image.getHeight() > 4000) {

            throw new IllegalArgumentException(
                    "Invalid image or image dimensions are too large!"
            );
        }

        // Create the upload directory
        Path directory = Path.of(logoDirectory)
                .toAbsolutePath()
                .normalize();

        Files.createDirectories(directory);

        // Generate a safe unique filename
        String fileName = UUID.randomUUID() + extension;

        Path destination = directory.resolve(fileName);

        Files.copy(file.getInputStream(), destination);

        return "/shop-logos/" + fileName;
    }
}
