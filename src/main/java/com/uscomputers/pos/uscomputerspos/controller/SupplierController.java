
package com.uscomputers.pos.uscomputerspos.controller;

import com.uscomputers.pos.uscomputerspos.entity.Supplier;
import com.uscomputers.pos.uscomputerspos.service.SupplierService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/suppliers")
public class SupplierController {

    private final SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @GetMapping("/new")
    public String showAddSupplierForm(Model model) {

        model.addAttribute("supplier", new Supplier());

        return "add-supplier";
    }

    @PostMapping("/save")
    public String saveSupplier(
            @ModelAttribute Supplier supplier,
            RedirectAttributes redirectAttributes) {

        supplierService.saveSupplier(supplier);

        redirectAttributes.addFlashAttribute(
                "success", "Supplier saved successfully!"
        );

        return "redirect:/suppliers";
    }

    @GetMapping("/edit/{id}")
    public String editSupplier(
            @PathVariable Long id,
            Model model) {

        Supplier supplier = supplierService.getSupplierById(id);

        model.addAttribute("supplier", supplier);

        return "add-supplier";
    }

    // Secure supplier deletion using POST
    @PostMapping("/delete/{id}")
    public String deleteSupplier(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        try {

            supplierService.deleteSupplier(id);

            redirectAttributes.addFlashAttribute(
                    "success",
                    "Supplier deleted successfully!"
            );

        } catch (RuntimeException e) {

            redirectAttributes.addFlashAttribute(
                    "error",
                    "Unable to delete supplier. It may be linked to existing purchase records."
            );
        }

        return "redirect:/suppliers";
    }

    // Display and search suppliers
    @GetMapping
    public String getAllSuppliers(
            @RequestParam(required = false) String keyword,
            Model model) {

        List<Supplier> suppliers;

        if (keyword != null && !keyword.isBlank()) {

            suppliers = supplierService.searchSuppliers(keyword);

        } else {

            suppliers = supplierService.getAllSuppliers();
        }

        model.addAttribute("suppliers", suppliers);
        model.addAttribute("keyword", keyword);

        return "suppliers";
    }
}
