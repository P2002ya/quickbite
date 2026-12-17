package com.quickbite.service;

import com.quickbite.dto.category.CategoryRequest;
import com.quickbite.dto.category.CategoryResponse;
import com.quickbite.dto.category.CategoryStatusRequest;
import com.quickbite.entity.Category;
import com.quickbite.exception.BadRequestException;
import com.quickbite.exception.ResourceNotFoundException;
import com.quickbite.repository.CategoryRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Service for managing global QuickBite food categories.
 */
@Service
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public List<CategoryResponse> getActiveCategories() {
        return categoryRepository.findByActiveTrueOrderByNameAsc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public List<CategoryResponse> getAllCategories() {
        return categoryRepository.findAllByOrderByNameAsc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    public CategoryResponse getCategoryById(Long id) {
        return toResponse(findCategory(id));
    }

    @Transactional
    public CategoryResponse createCategory(CategoryRequest request) {
        validateRequest(request);
        String cleanName = request.name().strip();

        if (categoryRepository.existsByNameIgnoreCase(cleanName)) {
            throw new BadRequestException("Category already exists: " + cleanName);
        }

        Category category = new Category();
        category.setName(cleanName);
        category.setDescription(normalizeOptional(request.description()));
        category.setActive(true);

        return toResponse(categoryRepository.saveAndFlush(category));
    }

    @Transactional
    public CategoryResponse updateCategory(Long id, CategoryRequest request) {
        validateRequest(request);
        Category category = findCategory(id);
        String cleanName = request.name().strip();

        categoryRepository.findByNameIgnoreCase(cleanName)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new BadRequestException("Category already exists: " + cleanName);
                });

        category.setName(cleanName);
        category.setDescription(normalizeOptional(request.description()));

        return toResponse(categoryRepository.saveAndFlush(category));
    }

    @Transactional
    public CategoryResponse updateCategoryStatus(Long id, CategoryStatusRequest request) {
        if (request == null || request.active() == null) {
            throw new BadRequestException("Category active status is required");
        }

        Category category = findCategory(id);
        category.setActive(request.active());

        return toResponse(categoryRepository.saveAndFlush(category));
    }

    private Category findCategory(Long id) {
        if (id == null || id <= 0) {
            throw new BadRequestException("Category ID must be a positive number");
        }
        return categoryRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Category not found with ID: " + id));
    }

    private void validateRequest(CategoryRequest request) {
        if (request == null || request.name() == null || request.name().isBlank()) {
            throw new BadRequestException("Category name is required");
        }
        if (request.name().strip().length() > 100) {
            throw new BadRequestException("Category name must not exceed 100 characters");
        }
        if (request.description() != null && request.description().strip().length() > 255) {
            throw new BadRequestException("Description must not exceed 255 characters");
        }
    }

    private String normalizeOptional(String value) {
        return (value == null || value.isBlank()) ? null : value.strip();
    }

    private CategoryResponse toResponse(Category category) {
        return new CategoryResponse(
                category.getId(),
                category.getName(),
                category.getDescription(),
                category.getActive(),
                category.getCreatedAt(),
                category.getUpdatedAt()
        );
    }
}
