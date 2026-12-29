
package com.uscomputers.pos.uscomputerspos.controller;

import com.uscomputers.pos.uscomputerspos.entity.User;
import com.uscomputers.pos.uscomputerspos.repository.UserRepository;
import com.uscomputers.pos.uscomputerspos.service.ProductService;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final UserRepository userRepository;
    private final ProductService productService;

    public HomeController(
            UserRepository userRepository,
            ProductService productService) {

        this.userRepository = userRepository;
        this.productService = productService;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/dashboard";
    }

    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication, Model model) {

        User user = userRepository.findByUsername(
                authentication.getName()
        ).orElseThrow();

        model.addAttribute("fullName", user.getFullName());
        model.addAttribute("role", user.getRole().name());

        // Inventory Summary
        model.addAttribute("totalProducts",
                productService.getTotalProducts());

        model.addAttribute("totalStockQuantity",
                productService.getTotalStockQuantity());

        model.addAttribute("lowStockCount",
                productService.getLowStockProducts().size());

        model.addAttribute("totalInventoryValue",
                productService.getTotalInventoryValue());

        return "dashboard";
    }
}
