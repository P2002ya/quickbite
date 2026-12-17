package com.quickbite.controller;

import com.quickbite.dto.category.CategoryResponse;
import com.quickbite.response.ApiResponse;
import com.quickbite.service.CategoryService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Public category browsing API.
 */
@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<CategoryResponse>>> getActiveCategories() {
        List<CategoryResponse> categories = categoryService.getActiveCategories();

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Categories retrieved successfully",
                        HttpStatus.OK.value(),
                        categories
                )
        );
    }
}
