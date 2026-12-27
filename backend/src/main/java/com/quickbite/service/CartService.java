package com.quickbite.service;

import com.quickbite.dto.cart.AddToCartRequest;
import com.quickbite.dto.cart.CartConflictResponse;
import com.quickbite.dto.cart.CartItemResponse;
import com.quickbite.dto.cart.CartResponse;
import com.quickbite.dto.cart.CartSuggestionResponse;
import com.quickbite.dto.cart.CartValidateRequest;
import com.quickbite.dto.cart.ReplaceCartItemRequest;
import com.quickbite.dto.cart.UpdateCartItemRequest;
import com.quickbite.dto.food.FoodItemResponse;
import com.quickbite.entity.ApprovalStatus;
import com.quickbite.entity.Cart;
import com.quickbite.entity.CartItem;
import com.quickbite.entity.Category;
import com.quickbite.entity.CustomerAddress;
import com.quickbite.entity.FoodItem;
import com.quickbite.entity.Restaurant;
import com.quickbite.entity.RestaurantServiceArea;
import com.quickbite.entity.Role;
import com.quickbite.entity.User;
import com.quickbite.exception.BadRequestException;
import com.quickbite.exception.CartRestaurantConflictException;
import com.quickbite.exception.CartValidationException;
import com.quickbite.exception.ResourceNotFoundException;
import com.quickbite.repository.CartItemRepository;
import com.quickbite.repository.CartRepository;
import com.quickbite.repository.CustomerAddressRepository;
import com.quickbite.repository.FoodItemRepository;
import com.quickbite.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Service implementing persistent customer shopping carts and the Intelligent Cart Guardian.
 */
@Service
@Transactional(readOnly = true)
public class CartService {

    public static final int MAX_ITEM_QUANTITY = 20;

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final FoodItemRepository foodItemRepository;
    private final UserRepository userRepository;
    private final CustomerAddressRepository customerAddressRepository;
    private final ServiceAreaService serviceAreaService;

    public CartService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            FoodItemRepository foodItemRepository,
            UserRepository userRepository,
            CustomerAddressRepository customerAddressRepository,
            ServiceAreaService serviceAreaService) {

        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.foodItemRepository = foodItemRepository;
        this.userRepository = userRepository;
        this.customerAddressRepository = customerAddressRepository;
        this.serviceAreaService = serviceAreaService;
    }

    // --------------------------------------------------
    // RETRIEVE & VALIDATE CART
    // --------------------------------------------------

    public CartResponse getCustomerCart(String customerEmail) {
        return getCustomerCart(customerEmail, null, null);
    }

    public CartResponse getCustomerCart(String customerEmail, String pinCode, Long addressId) {
        User customer = findActiveCustomer(customerEmail);
        String activePin = resolveDeliveryPin(customer, pinCode, addressId, false, null);
        return cartRepository.findDetailedByUserId(customer.getId())
                .map(cart -> buildCartResponse(cart, Collections.emptyMap(), activePin))
                .orElseGet(() -> emptyCartResponse(null, activePin));
    }

    public CartResponse validateCustomerCart(String customerEmail, CartValidateRequest request) {
        User customer = findActiveCustomer(customerEmail);
        Map<Long, BigDecimal> knownPrices = (request != null && request.knownPrices() != null)
                ? request.knownPrices()
                : Collections.emptyMap();
        String rawPin = request != null ? request.deliveryPinCode() : null;
        Long addressId = request != null ? request.deliveryAddressId() : null;
        String activePin = resolveDeliveryPin(customer, rawPin, addressId, false, null);

        return cartRepository.findDetailedByUserId(customer.getId())
                .map(cart -> buildCartResponse(cart, knownPrices, activePin))
                .orElseGet(() -> emptyCartResponse(null, activePin));
    }

    // --------------------------------------------------
    // ADD / MERGE ITEM & RESTAURANT CONFLICT GUARDIAN
    // --------------------------------------------------

    @Transactional
    public CartResponse addItemToCart(String customerEmail, AddToCartRequest request) {
        if (request == null) {
            throw new BadRequestException("Cart item details are required");
        }
        validateQuantityValue(request.quantity());

        User customer = findActiveCustomer(customerEmail);
        FoodItem foodItem = findFoodItemWithDetails(request.foodItemId());
        validateFoodItemOrderable(foodItem);

        Restaurant targetRestaurant = foodItem.getRestaurant();
        Cart existingCart = cartRepository.findDetailedByUserId(customer.getId()).orElse(null);

        String activePin = resolveDeliveryPin(
                customer,
                request.deliveryPinCode(),
                request.deliveryAddressId(),
                true,
                existingCart
        );

        // Enforce PIN serviceability BEFORE mutating or clearing any existing cart
        verifyRestaurantServiceability(targetRestaurant, activePin, existingCart);

        Cart cart = existingCart != null
                ? existingCart
                : cartRepository.saveAndFlush(new Cart(customer, targetRestaurant));

        // Enforce single-restaurant-per-cart unless explicit confirmation (replaceCart=true) is given
        boolean hasExistingItems = cart.getItems() != null && !cart.getItems().isEmpty();
        if (hasExistingItems
                && cart.getRestaurant() != null
                && !cart.getRestaurant().getId().equals(targetRestaurant.getId())) {

            if (!Boolean.TRUE.equals(request.replaceCart())) {
                throw new CartRestaurantConflictException(
                        "Your cart already contains items from " + cart.getRestaurant().getName()
                                + ". Confirm before replacing your cart with items from "
                                + targetRestaurant.getName() + ".",
                        new CartConflictResponse(
                                "RESTAURANT_CONFLICT",
                                cart.getRestaurant().getId(),
                                cart.getRestaurant().getName(),
                                targetRestaurant.getId(),
                                targetRestaurant.getName(),
                                activePin
                        )
                );
            }

            cart.getItems().clear();
            cart.setRestaurant(targetRestaurant);
            cartRepository.saveAndFlush(cart);
        } else if (cart.getRestaurant() == null || !hasExistingItems) {
            cart.setRestaurant(targetRestaurant);
        }

        CartItem existingItem = cart.getItems().stream()
                .filter(ci -> ci.getFoodItem().getId().equals(foodItem.getId()))
                .findFirst()
                .orElse(null);

        if (existingItem != null) {
            int mergedQuantity = existingItem.getQuantity() + request.quantity();
            if (mergedQuantity > MAX_ITEM_QUANTITY) {
                throw new BadRequestException(
                        "Maximum " + MAX_ITEM_QUANTITY + " units allowed per dish in a single cart");
            }
            existingItem.setQuantity(mergedQuantity);
        } else {
            CartItem newItem = new CartItem(cart, foodItem, request.quantity());
            cart.getItems().add(newItem);
        }

        cartRepository.saveAndFlush(cart);

        Map<Long, BigDecimal> knownPrices = new HashMap<>();
        if (request.expectedPrice() != null) {
            knownPrices.put(foodItem.getId(), request.expectedPrice());
        }

        Cart reloaded = cartRepository.findDetailedByUserId(customer.getId()).orElse(cart);
        return buildCartResponse(reloaded, knownPrices, activePin);
    }

    // --------------------------------------------------
    // UPDATE QUANTITY
    // --------------------------------------------------

    @Transactional
    public CartResponse updateCartItemQuantity(
            String customerEmail,
            Long cartItemId,
            UpdateCartItemRequest request) {

        if (cartItemId == null || cartItemId <= 0) {
            throw new BadRequestException("Cart item ID must be a positive number");
        }
        if (request == null) {
            throw new BadRequestException("Quantity update details are required");
        }
        validateQuantityValue(request.quantity());

        User customer = findActiveCustomer(customerEmail);
        CartItem item = findOwnedCartItem(cartItemId, customer);
        Cart cart = item.getCart();

        boolean increasing = request.quantity() > item.getQuantity();
        String activePin = resolveDeliveryPin(
                customer,
                request.deliveryPinCode(),
                request.deliveryAddressId(),
                increasing,
                cart
        );

        // Safe quantity decreases stay enabled even when a restaurant stops serving the active PIN
        if (request.quantity() >= item.getQuantity()) {
            validateFoodItemOrderable(item.getFoodItem());
        }

        if (increasing) {
            verifyRestaurantServiceability(cart.getRestaurant(), activePin, cart);
        }

        item.setQuantity(request.quantity());
        cartRepository.saveAndFlush(cart);

        Cart reloaded = cartRepository.findDetailedByUserId(customer.getId()).orElse(cart);
        return buildCartResponse(reloaded, Collections.emptyMap(), activePin);
    }

    // --------------------------------------------------
    // REMOVE ITEM & CLEAR CART
    // --------------------------------------------------

    @Transactional
    public CartResponse removeCartItem(String customerEmail, Long cartItemId) {
        return removeCartItem(customerEmail, cartItemId, null, null);
    }

    @Transactional
    public CartResponse removeCartItem(
            String customerEmail,
            Long cartItemId,
            String pinCode,
            Long addressId) {

        if (cartItemId == null || cartItemId <= 0) {
            throw new BadRequestException("Cart item ID must be a positive number");
        }

        User customer = findActiveCustomer(customerEmail);
        CartItem item = findOwnedCartItem(cartItemId, customer);
        Cart cart = item.getCart();
        String activePin = resolveDeliveryPin(customer, pinCode, addressId, false, cart);

        cart.getItems().remove(item);
        if (cart.getItems().isEmpty()) {
            cart.setRestaurant(null);
        }
        cartRepository.saveAndFlush(cart);

        Cart reloaded = cartRepository.findDetailedByUserId(customer.getId()).orElse(cart);
        return buildCartResponse(reloaded, Collections.emptyMap(), activePin);
    }

    @Transactional
    public CartResponse clearCart(String customerEmail) {
        return clearCart(customerEmail, null, null);
    }

    @Transactional
    public CartResponse clearCart(String customerEmail, String pinCode, Long addressId) {
        User customer = findActiveCustomer(customerEmail);
        String activePin = resolveDeliveryPin(customer, pinCode, addressId, false, null);
        Cart cart = cartRepository.findDetailedByUserId(customer.getId()).orElse(null);

        if (cart == null) {
            return emptyCartResponse(null, activePin);
        }

        cart.getItems().clear();
        cart.setRestaurant(null);
        cartRepository.saveAndFlush(cart);

        return emptyCartResponse(cart.getId(), activePin);
    }

    // --------------------------------------------------
    // INTELLIGENT CART GUARDIAN: REPLACEMENT SUGGESTIONS
    // --------------------------------------------------

    public List<CartSuggestionResponse> getReplacementSuggestions(String customerEmail) {
        return getReplacementSuggestions(customerEmail, null, null);
    }

    public List<CartSuggestionResponse> getReplacementSuggestions(
            String customerEmail,
            String pinCode,
            Long addressId) {

        User customer = findActiveCustomer(customerEmail);
        Cart cart = cartRepository.findDetailedByUserId(customer.getId()).orElse(null);
        String activePin = resolveDeliveryPin(customer, pinCode, addressId, false, cart);

        if (cart == null || cart.getItems() == null || cart.getItems().isEmpty()
                || cart.getRestaurant() == null) {
            return Collections.emptyList();
        }

        Restaurant restaurant = cart.getRestaurant();
        if (!Boolean.TRUE.equals(restaurant.getActive())
                || restaurant.getApprovalStatus() != ApprovalStatus.APPROVED
                || !Boolean.TRUE.equals(restaurant.getOpen())) {
            return Collections.emptyList();
        }

        if (activePin != null && serviceAreaService.findActiveServiceArea(restaurant.getId(), activePin).isEmpty()) {
            return Collections.emptyList();
        }

        List<FoodItem> availableSameRestaurant = foodItemRepository
                .findByRestaurant_IdAndAvailableTrue(restaurant.getId())
                .stream()
                .filter(f -> Boolean.TRUE.equals(f.getCategory().getActive()))
                .toList();

        List<CartSuggestionResponse> results = new ArrayList<>();

        for (CartItem ci : cart.getItems()) {
            FoodItem unavailable = ci.getFoodItem();
            boolean isValid = Boolean.TRUE.equals(unavailable.getAvailable())
                    && Boolean.TRUE.equals(unavailable.getCategory().getActive());
            if (isValid) {
                continue;
            }

            BigDecimal originalPrice = unavailable.getPrice().setScale(2, RoundingMode.HALF_UP);
            boolean preferVeg = Boolean.TRUE.equals(unavailable.getVegetarian());
            Long originalCatId = unavailable.getCategory().getId();

            List<CartSuggestionResponse.CartReplacementOption> options = availableSameRestaurant.stream()
                    .filter(candidate -> !candidate.getId().equals(unavailable.getId()))
                    .filter(candidate -> !preferVeg || Boolean.TRUE.equals(candidate.getVegetarian()))
                    .sorted(Comparator
                            .comparing((FoodItem f) -> !f.getCategory().getId().equals(originalCatId))
                            .thenComparing(f -> f.getPrice().subtract(originalPrice).abs())
                            .thenComparing(FoodItem::getName))
                    .limit(3)
                    .map(candidate -> {
                        BigDecimal unitPrice = candidate.getPrice().setScale(2, RoundingMode.HALF_UP);
                        BigDecimal diff = unitPrice.subtract(originalPrice).setScale(2, RoundingMode.HALF_UP);
                        StringBuilder reason = new StringBuilder();
                        reason.append(candidate.getCategory().getId().equals(originalCatId)
                                ? "Same category"
                                : candidate.getCategory().getName());
                        if (preferVeg) {
                            reason.append(" · Veg");
                        }
                        if (diff.compareTo(BigDecimal.ZERO) == 0) {
                            reason.append(" · Same price");
                        } else if (diff.compareTo(BigDecimal.ZERO) < 0) {
                            reason.append(" · Saves ₹").append(diff.abs().toPlainString());
                        } else {
                            reason.append(" · +₹").append(diff.toPlainString());
                        }

                        return new CartSuggestionResponse.CartReplacementOption(
                                candidate.getId(),
                                candidate.getName(),
                                candidate.getCategory().getName(),
                                unitPrice,
                                diff,
                                candidate.getVegetarian(),
                                candidate.getImageUrl(),
                                reason.toString()
                        );
                    })
                    .toList();

            results.add(new CartSuggestionResponse(
                    ci.getId(),
                    unavailable.getId(),
                    unavailable.getName(),
                    originalPrice,
                    options
            ));
        }

        return results;
    }

    public List<FoodItemResponse> getLocationAlternatives(
            String customerEmail,
            String pinCode,
            Long addressId) {

        User customer = findActiveCustomer(customerEmail);
        Cart cart = cartRepository.findDetailedByUserId(customer.getId()).orElse(null);
        String activePin = resolveDeliveryPin(customer, pinCode, addressId, true, cart);

        if (cart == null || cart.getItems() == null || cart.getItems().isEmpty()
                || cart.getRestaurant() == null) {
            return Collections.emptyList();
        }

        if (serviceAreaService.findActiveServiceArea(cart.getRestaurant().getId(), activePin).isPresent()) {
            return Collections.emptyList();
        }

        Long incompatibleRestaurantId = cart.getRestaurant().getId();
        Set<Long> cartCategoryIds = cart.getItems().stream()
                .map(ci -> ci.getFoodItem().getCategory().getId())
                .collect(java.util.stream.Collectors.toSet());
        boolean preferVeg = cart.getItems().stream()
                .allMatch(ci -> Boolean.TRUE.equals(ci.getFoodItem().getVegetarian()));
        BigDecimal averagePrice = cart.getItems().stream()
                .map(ci -> ci.getFoodItem().getPrice())
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .divide(BigDecimal.valueOf(cart.getItems().size()), 2, RoundingMode.HALF_UP);

        return foodItemRepository.searchSmartMeals(null, null, null, null, null, activePin)
                .stream()
                .filter(candidate -> !candidate.getRestaurant().getId().equals(incompatibleRestaurantId))
                .filter(candidate -> !preferVeg || Boolean.TRUE.equals(candidate.getVegetarian()))
                .sorted(Comparator
                        .comparing((FoodItem f) -> !cartCategoryIds.contains(f.getCategory().getId()))
                        .thenComparing(f -> f.getPrice().subtract(averagePrice).abs())
                        .thenComparing(FoodItem::getName))
                .limit(4)
                .map(f -> new FoodItemResponse(
                        f.getId(),
                        f.getRestaurant().getId(),
                        f.getRestaurant().getName(),
                        f.getRestaurant().getOpen(),
                        f.getRestaurant().getCity(),
                        f.getRestaurant().getDeliveryFee(),
                        f.getCategory().getId(),
                        f.getCategory().getName(),
                        f.getName(),
                        f.getDescription(),
                        f.getPrice(),
                        f.getAvailable(),
                        f.getVegetarian(),
                        f.getImageUrl(),
                        f.getCreatedAt(),
                        f.getUpdatedAt()
                ))
                .toList();
    }

    @Transactional
    public CartResponse replaceUnavailableItem(
            String customerEmail,
            Long cartItemId,
            ReplaceCartItemRequest request) {

        if (cartItemId == null || cartItemId <= 0) {
            throw new BadRequestException("Cart item ID must be a positive number");
        }
        if (request == null) {
            throw new BadRequestException("Replacement food item details are required");
        }

        User customer = findActiveCustomer(customerEmail);
        CartItem oldItem = findOwnedCartItem(cartItemId, customer);
        Cart cart = oldItem.getCart();

        String activePin = resolveDeliveryPin(
                customer,
                request.deliveryPinCode(),
                request.deliveryAddressId(),
                true,
                cart
        );

        FoodItem replacement = findFoodItemWithDetails(request.replacementFoodItemId());
        validateFoodItemOrderable(replacement);

        if (cart.getRestaurant() == null
                || !replacement.getRestaurant().getId().equals(cart.getRestaurant().getId())) {
            throw new BadRequestException(
                    "Replacement dish must belong to " +
                            (cart.getRestaurant() != null ? cart.getRestaurant().getName() : "the current restaurant"));
        }

        verifyRestaurantServiceability(cart.getRestaurant(), activePin, cart);

        int targetQuantity = Math.min(MAX_ITEM_QUANTITY, Math.max(1, oldItem.getQuantity()));
        cart.getItems().remove(oldItem);
        cartRepository.saveAndFlush(cart);

        CartItem existingReplacement = cart.getItems().stream()
                .filter(ci -> ci.getFoodItem().getId().equals(replacement.getId()))
                .findFirst()
                .orElse(null);

        if (existingReplacement != null) {
            int merged = existingReplacement.getQuantity() + targetQuantity;
            if (merged > MAX_ITEM_QUANTITY) {
                throw new BadRequestException(
                        "Maximum " + MAX_ITEM_QUANTITY + " units allowed per dish in a single cart");
            }
            existingReplacement.setQuantity(merged);
        } else {
            cart.getItems().add(new CartItem(cart, replacement, targetQuantity));
        }

        cartRepository.saveAndFlush(cart);

        Cart reloaded = cartRepository.findDetailedByUserId(customer.getId()).orElse(cart);
        return buildCartResponse(reloaded, Collections.emptyMap(), activePin);
    }

    // --------------------------------------------------
    // PRIVATE HELPERS & CART GUARDIAN EVALUATION
    // --------------------------------------------------

    private String resolveDeliveryPin(
            User customer,
            String rawPinCode,
            Long deliveryAddressId,
            boolean required,
            Cart cart) {

        String cleanPin = (rawPinCode == null || rawPinCode.isBlank()) ? null : rawPinCode.strip();

        if (deliveryAddressId != null) {
            CustomerAddress address = customerAddressRepository.findById(deliveryAddressId)
                    .orElseThrow(() -> new ResourceNotFoundException("Saved address not found"));

            if (!address.getUser().getId().equals(customer.getId())) {
                throw new CartValidationException(
                        HttpStatus.FORBIDDEN,
                        "UNAUTHORIZED_SAVED_ADDRESS",
                        "You do not have permission to use this saved address",
                        cartConflictDetail("UNAUTHORIZED_SAVED_ADDRESS", cart, null, null, null)
                );
            }

            if (!Boolean.TRUE.equals(address.getDeliveryComplete())
                    || !serviceAreaService.isValidPinCodeFormat(address.getPinCode())) {
                throw new CartValidationException(
                        HttpStatus.BAD_REQUEST,
                        "INCOMPLETE_SAVED_ADDRESS",
                        "This saved address is missing a valid 6-digit delivery PIN code",
                        cartConflictDetail("INCOMPLETE_SAVED_ADDRESS", cart, null, null, null)
                );
            }

            String addressPin = address.getPinCode().strip();
            if (cleanPin != null && !cleanPin.equals(addressPin)) {
                throw new CartValidationException(
                        HttpStatus.BAD_REQUEST,
                        "SAVED_ADDRESS_PIN_MISMATCH",
                        "Selected delivery PIN does not match the saved address",
                        cartConflictDetail("SAVED_ADDRESS_PIN_MISMATCH", cart, null, null, cleanPin)
                );
            }
            return addressPin;
        }

        if (cleanPin != null) {
            if (!serviceAreaService.isValidPinCodeFormat(cleanPin)) {
                throw new CartValidationException(
                        HttpStatus.BAD_REQUEST,
                        "INVALID_DELIVERY_PIN",
                        "Enter a valid 6-digit Indian PIN code",
                        cartConflictDetail("INVALID_DELIVERY_PIN", cart, null, null, cleanPin)
                );
            }
            return cleanPin;
        }

        if (required) {
            throw new CartValidationException(
                    HttpStatus.BAD_REQUEST,
                    "LOCATION_PIN_REQUIRED",
                    "Select a valid 6-digit delivery PIN code before updating your cart",
                    cartConflictDetail("LOCATION_PIN_REQUIRED", cart, null, null, null)
            );
        }

        return null;
    }

    private void verifyRestaurantServiceability(
            Restaurant restaurant,
            String activePin,
            Cart existingCart) {

        if (restaurant == null || serviceAreaService.findActiveServiceArea(restaurant.getId(), activePin).isEmpty()) {
            String restName = restaurant != null ? restaurant.getName() : "Selected restaurant";
            Long restId = restaurant != null ? restaurant.getId() : null;
            throw new CartValidationException(
                    HttpStatus.CONFLICT,
                    "LOCATION_NOT_SERVICEABLE",
                    restName + " does not deliver to PIN " + activePin + ".",
                    cartConflictDetail(
                            "LOCATION_NOT_SERVICEABLE",
                            existingCart,
                            restId,
                            restName,
                            activePin
                    )
            );
        }
    }

    private CartConflictResponse cartConflictDetail(
            String reasonCode,
            Cart existingCart,
            Long requestedRestaurantId,
            String requestedRestaurantName,
            String deliveryPinCode) {

        Long currentId = existingCart != null && existingCart.getRestaurant() != null
                ? existingCart.getRestaurant().getId()
                : null;
        String currentName = existingCart != null && existingCart.getRestaurant() != null
                ? existingCart.getRestaurant().getName()
                : null;
        return new CartConflictResponse(
                reasonCode,
                currentId,
                currentName,
                requestedRestaurantId,
                requestedRestaurantName,
                deliveryPinCode
        );
    }

    private void validateQuantityValue(Integer quantity) {
        if (quantity == null || quantity < 1 || quantity > MAX_ITEM_QUANTITY) {
            throw new BadRequestException(
                    "Quantity must be between 1 and " + MAX_ITEM_QUANTITY);
        }
    }

    private void validateFoodItemOrderable(FoodItem foodItem) {
        Restaurant restaurant = foodItem.getRestaurant();
        Category category = foodItem.getCategory();

        if (!Boolean.TRUE.equals(restaurant.getActive())
                || restaurant.getApprovalStatus() != ApprovalStatus.APPROVED) {
            throw new BadRequestException("This restaurant is currently unavailable for ordering");
        }
        if (!Boolean.TRUE.equals(restaurant.getOpen())) {
            throw new BadRequestException(
                    restaurant.getName() + " is currently closed and not accepting items");
        }
        if (!Boolean.TRUE.equals(category.getActive())) {
            throw new BadRequestException(
                    "Food category '" + category.getName() + "' is currently inactive");
        }
        if (!Boolean.TRUE.equals(foodItem.getAvailable())) {
            throw new BadRequestException(
                    foodItem.getName() + " is currently unavailable");
        }
    }

    private User findActiveCustomer(String email) {
        if (email == null || email.isBlank()) {
            throw new AccessDeniedException("Authentication required");
        }
        User user = userRepository.findByEmail(email.trim().toLowerCase(Locale.ROOT))
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!Boolean.TRUE.equals(user.getActive()) || user.getRole() != Role.CUSTOMER) {
            throw new AccessDeniedException("Access denied");
        }
        return user;
    }

    private FoodItem findFoodItemWithDetails(Long foodItemId) {
        if (foodItemId == null || foodItemId <= 0) {
            throw new BadRequestException("Food item ID must be a positive number");
        }
        return foodItemRepository.findById(foodItemId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Food item not found with ID: " + foodItemId));
    }

    private CartItem findOwnedCartItem(Long cartItemId, User customer) {
        CartItem item = cartItemRepository.findById(cartItemId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Cart item not found with ID: " + cartItemId));

        if (!item.getCart().getUser().getId().equals(customer.getId())) {
            throw new AccessDeniedException("You do not have permission to access this cart item");
        }
        return item;
    }

    private CartResponse buildCartResponse(
            Cart cart,
            Map<Long, BigDecimal> knownPrices,
            String activePin) {

        List<CartItem> rawItems = cart.getItems() == null
                ? Collections.emptyList()
                : cart.getItems().stream()
                        .sorted(Comparator.comparing(
                                CartItem::getId,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                        .toList();

        if (rawItems.isEmpty()) {
            return emptyCartResponse(cart.getId(), activePin);
        }

        Restaurant restaurant = cart.getRestaurant();
        Set<String> warnings = new LinkedHashSet<>();

        boolean restaurantActive = restaurant != null && Boolean.TRUE.equals(restaurant.getActive());
        boolean restaurantApproved = restaurant != null
                && restaurant.getApprovalStatus() == ApprovalStatus.APPROVED;
        boolean restaurantOpen = restaurant != null && Boolean.TRUE.equals(restaurant.getOpen());

        if (restaurant == null || !restaurantActive || !restaurantApproved) {
            warnings.add("The restaurant in your cart is currently unavailable or suspended.");
        } else if (!restaurantOpen) {
            warnings.add(restaurant.getName()
                    + " is currently closed. Wait for it to reopen or clear your cart.");
        }

        Optional<RestaurantServiceArea> activeArea = (restaurant != null && activePin != null)
                ? serviceAreaService.findActiveServiceArea(restaurant.getId(), activePin)
                : Optional.empty();
        boolean locationServiceable = activePin != null && activeArea.isPresent();
        String serviceAreaName = activeArea.map(RestaurantServiceArea::getAreaName).orElse(null);

        if (activePin == null) {
            warnings.add("Select a 6-digit delivery PIN code to verify delivery coverage before checkout.");
        } else if (!locationServiceable && restaurant != null) {
            warnings.add(restaurant.getName()
                    + " does not deliver to PIN " + activePin
                    + ". Your cart items are preserved safely.");
        }

        BigDecimal subtotal = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        int totalQuantity = 0;
        boolean allItemsValid = true;
        List<CartItemResponse> itemResponses = new ArrayList<>(rawItems.size());

        for (CartItem ci : rawItems) {
            FoodItem food = ci.getFoodItem();
            Category category = food.getCategory();

            BigDecimal unitPrice = food.getPrice().setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineTotal = unitPrice
                    .multiply(BigDecimal.valueOf(ci.getQuantity()))
                    .setScale(2, RoundingMode.HALF_UP);

            subtotal = subtotal.add(lineTotal);
            totalQuantity += ci.getQuantity();

            BigDecimal known = knownPrices.get(food.getId());
            boolean priceChanged = known != null
                    && known.setScale(2, RoundingMode.HALF_UP).compareTo(unitPrice) != 0;
            BigDecimal previousPrice = priceChanged ? known.setScale(2, RoundingMode.HALF_UP) : null;

            boolean categoryActive = Boolean.TRUE.equals(category.getActive());
            boolean foodAvailable = Boolean.TRUE.equals(food.getAvailable());
            boolean itemValid = restaurantActive && restaurantApproved && restaurantOpen
                    && categoryActive && foodAvailable;

            String itemWarning = null;
            if (!foodAvailable) {
                itemWarning = food.getName() + " is currently unavailable. Remove it before checkout.";
                warnings.add(itemWarning);
                allItemsValid = false;
            } else if (!categoryActive) {
                itemWarning = food.getName() + " belongs to an inactive category ("
                        + category.getName() + ").";
                warnings.add(itemWarning);
                allItemsValid = false;
            } else if (priceChanged) {
                itemWarning = "Price updated for " + food.getName()
                        + " from ₹" + previousPrice.toPlainString()
                        + " to ₹" + unitPrice.toPlainString() + ".";
                warnings.add(itemWarning);
            }

            itemResponses.add(new CartItemResponse(
                    ci.getId(),
                    food.getId(),
                    food.getName(),
                    category.getName(),
                    categoryActive,
                    unitPrice,
                    previousPrice,
                    priceChanged,
                    ci.getQuantity(),
                    lineTotal,
                    foodAvailable,
                    food.getVegetarian(),
                    food.getImageUrl(),
                    itemValid,
                    itemWarning
            ));
        }

        BigDecimal deliveryFee = (restaurant != null && restaurant.getDeliveryFee() != null)
                ? restaurant.getDeliveryFee().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        BigDecimal totalAmount = subtotal.add(deliveryFee).setScale(2, RoundingMode.HALF_UP);

        boolean checkoutReady = restaurantActive
                && restaurantApproved
                && restaurantOpen
                && allItemsValid
                && locationServiceable;

        String incompatibilityReason = null;
        if (!restaurantActive || !restaurantApproved) {
            incompatibilityReason = "RESTAURANT_UNAVAILABLE";
        } else if (!restaurantOpen) {
            incompatibilityReason = "RESTAURANT_CLOSED";
        } else if (!allItemsValid) {
            incompatibilityReason = "ITEMS_UNAVAILABLE";
        } else if (activePin == null) {
            incompatibilityReason = "LOCATION_PIN_REQUIRED";
        } else if (!locationServiceable) {
            incompatibilityReason = "LOCATION_NOT_SERVICEABLE";
        }

        return new CartResponse(
                cart.getId(),
                restaurant != null ? restaurant.getId() : null,
                restaurant != null ? restaurant.getName() : null,
                restaurant != null ? restaurant.getCity() : null,
                restaurant != null ? restaurant.getOpen() : null,
                restaurant != null ? restaurant.getActive() : null,
                restaurant != null && restaurant.getApprovalStatus() != null
                        ? restaurant.getApprovalStatus().name()
                        : null,
                deliveryFee,
                subtotal,
                totalAmount,
                totalQuantity,
                itemResponses.size(),
                false,
                checkoutReady,
                activePin,
                locationServiceable,
                serviceAreaName,
                incompatibilityReason,
                new ArrayList<>(warnings),
                itemResponses
        );
    }

    private CartResponse emptyCartResponse(Long cartId, String activePin) {
        BigDecimal zero = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        return new CartResponse(
                cartId,
                null,
                null,
                null,
                null,
                null,
                null,
                zero,
                zero,
                zero,
                0,
                0,
                true,
                false,
                activePin,
                false,
                null,
                null,
                Collections.emptyList(),
                Collections.emptyList()
        );
    }
}
