package com.glowbeauty.backend.service;

import com.glowbeauty.backend.dto.AdminDtos.*;
import com.glowbeauty.backend.entity.Category;
import com.glowbeauty.backend.entity.Product;
import com.glowbeauty.backend.exception.ApiException;
import com.glowbeauty.backend.repository.CategoryRepository;
import com.glowbeauty.backend.repository.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Manages public and administrative beauty category operations.
 */
@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;

    public CategoryService(CategoryRepository categoryRepository, ProductRepository productRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
    }

    public List<CategorySummaryDto> listActiveCategories() {
        List<Product> products = productRepository.findAll();
        return categoryRepository.findByActiveTrueOrderByDisplayOrderAscNameAsc().stream()
            .map(c -> toSummary(c, products))
            .toList();
    }

    public List<CategorySummaryDto> listAllCategories() {
        List<Product> products = productRepository.findAll();
        return categoryRepository.findAllByOrderByDisplayOrderAscNameAsc().stream()
            .map(c -> toSummary(c, products))
            .toList();
    }

    @Transactional
    public CategorySummaryDto upsertCategory(CategoryRequest req) {
        String slug = req.slug().trim().toLowerCase();
        Category category = categoryRepository.findById(slug).orElseGet(Category::new);
        category.setSlug(slug);
        category.setName(req.name().trim());
        category.setIcon(req.icon() != null && !req.icon().isBlank() ? req.icon().trim() : "✨");
        category.setDescription(req.description() != null ? req.description().trim() : "");
        category.setActive(req.active());
        category.setDisplayOrder(req.displayOrder());
        Category saved = categoryRepository.save(category);
        return toSummary(saved, productRepository.findAll());
    }

    @Transactional
    public void deleteCategory(String slug) {
        String cleanSlug = slug.trim().toLowerCase();
        if (!categoryRepository.existsById(cleanSlug)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Category not found: " + cleanSlug);
        }
        long count = productRepository.findByCategoryIgnoreCase(cleanSlug).size();
        if (count > 0) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Cannot delete category with " + count + " existing product(s). Reassign or remove them first."
            );
        }
        categoryRepository.deleteById(cleanSlug);
    }

    private CategorySummaryDto toSummary(Category c, List<Product> allProducts) {
        long count = allProducts.stream()
            .filter(p -> p.getCategory() != null && p.getCategory().equalsIgnoreCase(c.getSlug()))
            .count();
        return new CategorySummaryDto(
            c.getSlug(),
            c.getName(),
            c.getIcon(),
            c.getDescription(),
            c.isActive(),
            c.getDisplayOrder(),
            count
        );
    }
}
