
package com.uscomputers.pos.uscomputerspos.controller;

import com.uscomputers.pos.uscomputerspos.entity.Category;
import com.uscomputers.pos.uscomputerspos.service.CategoryService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public String getAllCategories(Model model) {

        model.addAttribute(
                "categories",
                categoryService.getAllCategories()
        );

        return "categories";
    }

    @GetMapping("/new")
    public String showCategoryForm(Model model) {

        model.addAttribute("category", new Category());

        return "add-category";
    }

    @PostMapping("/save")
    public String saveCategory(
            @ModelAttribute Category category,
            RedirectAttributes redirectAttributes) {

        try {

            categoryService.saveCategory(category);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Category added successfully!"
            );

        } catch (RuntimeException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    e.getMessage()
            );
        }

        return "redirect:/categories";
    }

    // Secure category deletion using POST
    @PostMapping("/delete/{id}")
    public String deleteCategory(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {

        try {

            categoryService.deleteCategory(id);

            redirectAttributes.addFlashAttribute(
                    "successMessage",
                    "Category deleted successfully!"
            );

        } catch (RuntimeException e) {

            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Unable to delete this category. It may be linked to existing products."
            );
        }

        return "redirect:/categories";
    }
}
