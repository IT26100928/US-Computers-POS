
package com.uscomputers.pos.uscomputerspos.controller;

import com.uscomputers.pos.uscomputerspos.service.DiscountSettingService;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/discount-settings")
@PreAuthorize("hasRole('SUPER_ADMIN')")
public class DiscountSettingController {

    private final DiscountSettingService discountSettingService;

    public DiscountSettingController(
            DiscountSettingService discountSettingService) {
        this.discountSettingService = discountSettingService;
    }

    @GetMapping
    public String showSettings(Model model) {
        model.addAttribute(
                "setting",
                discountSettingService.getSettings()
        );

        return "discount-settings";
    }

    @PostMapping("/save")
    public String saveSettings(
            @RequestParam double maximumDiscount,
            RedirectAttributes redirectAttributes) {

        try {
            discountSettingService.updateMaximumDiscount(maximumDiscount);

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Maximum discount updated successfully!"
            );

        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute(
                    "error",
                    e.getMessage()
            );
        }

        return "redirect:/discount-settings";
    }
}
