package com.quickbite.controller;

import com.quickbite.dto.cart.AddToCartRequest;
import com.quickbite.dto.cart.CartResponse;
import com.quickbite.dto.cart.CartSuggestionResponse;
import com.quickbite.dto.cart.CartValidateRequest;
import com.quickbite.dto.cart.ReplaceCartItemRequest;
import com.quickbite.dto.cart.UpdateCartItemRequest;
import com.quickbite.dto.food.FoodItemResponse;
import com.quickbite.response.ApiResponse;
import com.quickbite.service.CartService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * CUSTOMER-only shopping cart endpoints protected by role authorization and CSRF.
 */
@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<CartResponse>> getCart(
            @RequestParam(required = false) String pinCode,
            @RequestParam(required = false) Long addressId,
            Authentication authentication) {
        CartResponse cart = cartService.getCustomerCart(
                authentication.getName(),
                pinCode,
                addressId
        );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Cart retrieved successfully",
                        HttpStatus.OK.value(),
                        cart
                )
        );
    }

    @PostMapping("/validate")
    public ResponseEntity<ApiResponse<CartResponse>> validateCart(
            @Valid @RequestBody(required = false) CartValidateRequest request,
            Authentication authentication) {

        CartResponse cart = cartService.validateCustomerCart(authentication.getName(), request);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Cart validated successfully",
                        HttpStatus.OK.value(),
                        cart
                )
        );
    }

    @GetMapping("/suggestions")
    public ResponseEntity<ApiResponse<List<CartSuggestionResponse>>> getReplacementSuggestions(
            @RequestParam(required = false) String pinCode,
            @RequestParam(required = false) Long addressId,
            Authentication authentication) {

        List<CartSuggestionResponse> suggestions =
                cartService.getReplacementSuggestions(authentication.getName(), pinCode, addressId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Cart replacement suggestions retrieved successfully",
                        HttpStatus.OK.value(),
                        suggestions
                )
        );
    }

    @GetMapping("/location-alternatives")
    public ResponseEntity<ApiResponse<List<FoodItemResponse>>> getLocationAlternatives(
            @RequestParam(required = false) String pinCode,
            @RequestParam(required = false) Long addressId,
            Authentication authentication) {

        List<FoodItemResponse> alternatives =
                cartService.getLocationAlternatives(authentication.getName(), pinCode, addressId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Serviceable meal alternatives retrieved successfully",
                        HttpStatus.OK.value(),
                        alternatives
                )
        );
    }

    @PostMapping("/items/{itemId}/replace")
    public ResponseEntity<ApiResponse<CartResponse>> replaceCartItem(
            @PathVariable Long itemId,
            @Valid @RequestBody ReplaceCartItemRequest request,
            Authentication authentication) {

        CartResponse cart = cartService.replaceUnavailableItem(
                authentication.getName(),
                itemId,
                request
        );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Unavailable cart item replaced successfully",
                        HttpStatus.OK.value(),
                        cart
                )
        );
    }

    @PostMapping("/items")
    public ResponseEntity<ApiResponse<CartResponse>> addItem(
            @Valid @RequestBody AddToCartRequest request,
            Authentication authentication) {

        CartResponse cart = cartService.addItemToCart(authentication.getName(), request);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Item added to cart successfully",
                        HttpStatus.OK.value(),
                        cart
                )
        );
    }

    @PutMapping("/items/{itemId}")
    public ResponseEntity<ApiResponse<CartResponse>> updateItemQuantity(
            @PathVariable Long itemId,
            @Valid @RequestBody UpdateCartItemRequest request,
            Authentication authentication) {

        CartResponse cart = cartService.updateCartItemQuantity(
                authentication.getName(),
                itemId,
                request
        );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Cart item quantity updated successfully",
                        HttpStatus.OK.value(),
                        cart
                )
        );
    }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<ApiResponse<CartResponse>> removeItem(
            @PathVariable Long itemId,
            @RequestParam(required = false) String pinCode,
            @RequestParam(required = false) Long addressId,
            Authentication authentication) {

        CartResponse cart = cartService.removeCartItem(
                authentication.getName(),
                itemId,
                pinCode,
                addressId
        );

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Cart item removed successfully",
                        HttpStatus.OK.value(),
                        cart
                )
        );
    }

    @DeleteMapping
    public ResponseEntity<ApiResponse<CartResponse>> clearCart(
            @RequestParam(required = false) String pinCode,
            @RequestParam(required = false) Long addressId,
            Authentication authentication) {
        CartResponse cart = cartService.clearCart(authentication.getName(), pinCode, addressId);

        return ResponseEntity.ok(
                ApiResponse.success(
                        "Cart cleared successfully",
                        HttpStatus.OK.value(),
                        cart
                )
        );
    }
}
