package com.quickbite.controller;

import com.quickbite.dto.category.CategoryRequest;
import com.quickbite.dto.category.CategoryResponse;
import com.quickbite.dto.category.CategoryStatusRequest;
import com.quickbite.response.ApiResponse;
import com.quickbite.service.CategoryService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * ADMIN-only global category management APIs.
 */
@RestController
@RequestMapping("/api/admin/categories")
public class AdminCategoryController {

    private final CategoryService categoryService;

    public AdminCategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<CategoryResponse>>> getAllCategories() {
        return ResponseEntity.ok(
                ApiResponse.success(
                        "All categories retrieved successfully",
                        HttpStatus.OK.value(),
                        categoryService.getAllCategories()
                )
        );
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CategoryResponse>> createCategory(
            @Valid @RequestBody CategoryRequest request) {

        CategoryResponse created = categoryService.createCategory(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                        ApiResponse.success(
                                "Category created successfully",
                                HttpStatus.CREATED.value(),
                                created
                        )
                );
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CategoryResponse>> updateCategory(
            @PathVariable Long id,
            @Valid @RequestBody CategoryRequest request) {

        CategoryResponse updated = categoryService.updateCategory(id, request);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Category updated successfully",
                        HttpStatus.OK.value(),
                        updated
                )
        );
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<CategoryResponse>> updateCategoryStatus(
            @PathVariable Long id,
            @Valid @RequestBody CategoryStatusRequest request) {

        CategoryResponse updated = categoryService.updateCategoryStatus(id, request);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Category status updated successfully",
                        HttpStatus.OK.value(),
                        updated
                )
        );
    }
}
