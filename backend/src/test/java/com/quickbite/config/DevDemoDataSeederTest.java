package com.quickbite.config;

import com.quickbite.entity.ApprovalStatus;
import com.quickbite.entity.Category;
import com.quickbite.entity.FoodItem;
import com.quickbite.entity.Restaurant;
import com.quickbite.entity.Role;
import com.quickbite.entity.User;
import com.quickbite.repository.CategoryRepository;
import com.quickbite.repository.CouponRepository;
import com.quickbite.repository.FoodItemRepository;
import com.quickbite.repository.RestaurantRepository;
import com.quickbite.repository.RestaurantServiceAreaRepository;
import com.quickbite.repository.ReviewRepository;
import com.quickbite.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DevDemoDataSeederTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RestaurantRepository restaurantRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private FoodItemRepository foodItemRepository;
    @Mock
    private RestaurantServiceAreaRepository serviceAreaRepository;
    @Mock
    private CouponRepository couponRepository;
    @Mock
    private ReviewRepository reviewRepository;
    @Mock
    private PasswordEncoder passwordEncoder;

    @Test
    void runPreservesExistingAccountsFixesBrokenDemoImageAndResetsUnbackedRating() {
        DevDemoSeedProperties props = new DevDemoSeedProperties();
        props.setEnabled(true);

        User owner = new User("Meera", "meera.owner@demo.quickbite.local", "hash", "9822011002", "Pune", Role.RESTAURANT_OWNER);
        owner.setId(341L);

        Restaurant ownerRest = new Restaurant("Deccan Darbar Kitchen", "desc", "Indian", "Addr", "Pune", "9822011002");
        ownerRest.setId(174L);
        ownerRest.setOwner(owner);
        ownerRest.setApprovalStatus(ApprovalStatus.APPROVED);
        ownerRest.setRating(new BigDecimal("4.60"));

        Category tandoor = new Category("Tandoor & Kebabs", "desc");
        tandoor.setId(88L);
        FoodItem malaiBroccoli = new FoodItem(
                ownerRest, tandoor, "Malai Broccoli Tandoor", "desc",
                new BigDecimal("195.00"), true, true, "/images/food/malai-broccoli.jpg");

        when(userRepository.findByEmail("meera.owner@demo.quickbite.local")).thenReturn(Optional.of(owner));
        lenient().when(userRepository.findByEmail("aarav.customer@demo.quickbite.local")).thenReturn(Optional.empty());
        lenient().when(userRepository.findByEmail("kabir.admin@demo.quickbite.local")).thenReturn(Optional.empty());

        when(restaurantRepository.findByOwner_Id(341L)).thenReturn(Optional.of(ownerRest));
        when(restaurantRepository.findAll()).thenReturn(List.of(ownerRest));
        when(restaurantRepository.saveAndFlush(any(Restaurant.class))).thenAnswer(inv -> inv.getArgument(0));
        when(reviewRepository.countByRestaurant_Id(174L)).thenReturn(0L);

        lenient().when(categoryRepository.findByNameIgnoreCase(anyString()))
                .thenAnswer(inv -> Optional.of(new Category(inv.getArgument(0), "desc")));
        lenient().when(serviceAreaRepository.findByRestaurant_IdAndPinCode(anyLong(), anyString()))
                .thenReturn(Optional.empty());
        lenient().when(serviceAreaRepository.saveAndFlush(any())).thenAnswer(inv -> inv.getArgument(0));

        lenient().when(foodItemRepository.findByRestaurant_IdAndNameIgnoreCase(anyLong(), anyString()))
                .thenReturn(Optional.empty());
        when(foodItemRepository.findByRestaurant_IdAndNameIgnoreCase(174L, "Malai Broccoli Tandoor"))
                .thenReturn(Optional.of(malaiBroccoli));
        lenient().when(foodItemRepository.saveAndFlush(any(FoodItem.class))).thenAnswer(inv -> inv.getArgument(0));

        lenient().when(couponRepository.existsByCodeIgnoreCase(anyString())).thenReturn(true);

        DevDemoDataSeeder seeder = new DevDemoDataSeeder(
                props,
                userRepository,
                restaurantRepository,
                categoryRepository,
                foodItemRepository,
                serviceAreaRepository,
                couponRepository,
                reviewRepository,
                passwordEncoder
        );

        seeder.run();

        assertThat(ownerRest.getRating()).isEqualByComparingTo("0.00");
        assertThat(malaiBroccoli.getImageUrl()).isEqualTo("/images/food/dish-placeholder.svg");
        verify(passwordEncoder, never()).encode(anyString());
    }
}
