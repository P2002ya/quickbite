package com.quickbite.controller;

import com.quickbite.dto.restaurant.RestaurantRejectionRequest;
import com.quickbite.dto.restaurant.RestaurantRequest;
import com.quickbite.dto.restaurant.RestaurantResponse;
import com.quickbite.dto.restaurant.RestaurantStatusRequest;
import com.quickbite.dto.restaurant.RestaurantSuspensionRequest;
import com.quickbite.entity.ApprovalStatus;
import com.quickbite.response.ApiResponse;
import com.quickbite.service.RestaurantService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * ADMIN-only restaurant management APIs.
 *
 * Spring Security restricts /api/admin/**
 * to authenticated users with the ADMIN role.
 */
@RestController
@RequestMapping("/api/admin/restaurants")
public class AdminRestaurantController {

    private final RestaurantService restaurantService;

    public AdminRestaurantController(
            RestaurantService restaurantService) {

        this.restaurantService = restaurantService;
    }

    // GET /api/admin/restaurants?approvalStatus=PENDING
    @GetMapping
    public ResponseEntity<ApiResponse<List<RestaurantResponse>>>
            getAllRestaurants(
                    @RequestParam(required = false) ApprovalStatus approvalStatus) {

        List<RestaurantResponse> restaurants =
                restaurantService.getAllRestaurants(approvalStatus);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "All restaurants retrieved successfully",
                        HttpStatus.OK.value(),
                        restaurants
                )
        );
    }

    // GET /api/admin/restaurants/{id}
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<RestaurantResponse>>
            getRestaurantById(@PathVariable Long id) {

        RestaurantResponse restaurant =
                restaurantService.getRestaurantById(id);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Restaurant retrieved successfully",
                        HttpStatus.OK.value(),
                        restaurant
                )
        );
    }

    // POST /api/admin/restaurants
    @PostMapping
    public ResponseEntity<ApiResponse<RestaurantResponse>>
            createRestaurant(
                    @Valid @RequestBody RestaurantRequest request) {

        RestaurantResponse restaurant =
                restaurantService.createRestaurant(request);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(
                    ApiResponse.success(
                            "Restaurant created successfully",
                            HttpStatus.CREATED.value(),
                            restaurant
                    )
                );
    }

    // PUT /api/admin/restaurants/{id}
    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<RestaurantResponse>>
            updateRestaurant(
                    @PathVariable Long id,
                    @Valid @RequestBody RestaurantRequest request) {

        RestaurantResponse restaurant =
                restaurantService.updateRestaurant(id, request);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Restaurant updated successfully",
                        HttpStatus.OK.value(),
                        restaurant
                )
        );
    }

    // PATCH /api/admin/restaurants/{id}/status
    @PatchMapping("/{id}/status")
    public ResponseEntity<ApiResponse<RestaurantResponse>>
            updateRestaurantStatus(
                    @PathVariable Long id,
                    @Valid @RequestBody RestaurantStatusRequest request) {

        RestaurantResponse restaurant =
                restaurantService.updateRestaurantStatus(id, request);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Restaurant status updated successfully",
                        HttpStatus.OK.value(),
                        restaurant
                )
        );
    }

    // PATCH /api/admin/restaurants/{id}/approve
    @PatchMapping("/{id}/approve")
    public ResponseEntity<ApiResponse<RestaurantResponse>>
            approveRestaurant(
                    @PathVariable Long id,
                    Authentication authentication) {

        RestaurantResponse restaurant =
                restaurantService.approveRestaurant(id, authentication.getName());

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Restaurant approved successfully",
                        HttpStatus.OK.value(),
                        restaurant
                )
        );
    }

    // PATCH /api/admin/restaurants/{id}/reject
    @PatchMapping("/{id}/reject")
    public ResponseEntity<ApiResponse<RestaurantResponse>>
            rejectRestaurant(
                    @PathVariable Long id,
                    @Valid @RequestBody RestaurantRejectionRequest request,
                    Authentication authentication) {

        RestaurantResponse restaurant =
                restaurantService.rejectRestaurant(id, authentication.getName(), request);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Restaurant rejected successfully",
                        HttpStatus.OK.value(),
                        restaurant
                )
        );
    }

    // PATCH /api/admin/restaurants/{id}/suspension
    @PatchMapping("/{id}/suspension")
    public ResponseEntity<ApiResponse<RestaurantResponse>>
            updateRestaurantSuspension(
                    @PathVariable Long id,
                    @Valid @RequestBody RestaurantSuspensionRequest request) {

        RestaurantResponse restaurant =
                restaurantService.updateRestaurantSuspension(id, request);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Restaurant suspension updated successfully",
                        HttpStatus.OK.value(),
                        restaurant
                )
        );
    }
}
