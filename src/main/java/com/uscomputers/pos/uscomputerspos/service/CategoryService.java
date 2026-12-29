
package com.uscomputers.pos.uscomputerspos.service;

import com.uscomputers.pos.uscomputerspos.entity.Category;
import com.uscomputers.pos.uscomputerspos.repository.CategoryRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public Category saveCategory(Category category) {

        if (category.getCategoryName() == null ||
                category.getCategoryName().isBlank()) {
            throw new RuntimeException("Category name is required!");
        }

        if (categoryRepository.existsByCategoryNameIgnoreCase(
                category.getCategoryName().trim())) {
            throw new RuntimeException("Category already exists!");
        }

        category.setCategoryName(category.getCategoryName().trim());

        return categoryRepository.save(category);
    }

    public List<Category> getAllCategories() {
        return categoryRepository.findAll();
    }

    public Category getCategoryById(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Category not found!"));
    }

    public void deleteCategory(Long id) {
        categoryRepository.deleteById(id);
    }
}
