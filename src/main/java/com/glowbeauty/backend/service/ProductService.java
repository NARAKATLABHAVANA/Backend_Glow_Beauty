package com.glowbeauty.backend.service;

import com.glowbeauty.backend.entity.Product;
import com.glowbeauty.backend.exception.ApiException;
import com.glowbeauty.backend.repository.ProductRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Business logic for retrieving and filtering beauty catalog products.
 */
@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public List<Product> findProducts(String category, String search) {
        List<Product> baseList;

        if (category == null || category.isBlank() || category.equalsIgnoreCase("all")) {
            baseList = productRepository.findAll();
        } else if (category.equalsIgnoreCase("bestseller")) {
            baseList = productRepository.findBestsellers();
        } else {
            String normalizedCat = category.trim().toLowerCase();
            if (normalizedCat.equals("fragrance") || normalizedCat.equals("fragrances")) {
                baseList = productRepository.findAll().stream()
                    .filter(p -> p.getCategory().equalsIgnoreCase("fragrance")
                              || p.getCategory().equalsIgnoreCase("fragrances"))
                    .toList();
            } else if (normalizedCat.equals("beauty-tools") || normalizedCat.equals("beauty-accessories")) {
                baseList = productRepository.findAll().stream()
                    .filter(p -> p.getCategory().equalsIgnoreCase("beauty-tools")
                              || p.getCategory().equalsIgnoreCase("beauty-accessories"))
                    .toList();
            } else {
                baseList = productRepository.findByCategoryIgnoreCase(normalizedCat);
            }
        }

        if (search == null || search.isBlank()) {
            return baseList;
        }

        String keyword = search.trim().toLowerCase();
        return baseList.stream()
            .filter(p ->
                p.getName().toLowerCase().contains(keyword) ||
                p.getBrand().toLowerCase().contains(keyword) ||
                p.getCategory().toLowerCase().contains(keyword) ||
                p.getDescription().toLowerCase().contains(keyword)
            )
            .toList();
    }

    public Product getById(String id) {
        return productRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found: " + id));
    }
}
