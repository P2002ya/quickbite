package com.quickbite.controller;

import com.quickbite.entity.AddressLabel;
import com.quickbite.entity.ApprovalStatus;
import com.quickbite.entity.Category;
import com.quickbite.entity.CustomerAddress;
import com.quickbite.entity.FoodItem;
import com.quickbite.entity.Restaurant;
import com.quickbite.entity.RestaurantServiceArea;
import com.quickbite.entity.Role;
import com.quickbite.entity.User;
import com.quickbite.repository.CategoryRepository;
import com.quickbite.repository.CustomerAddressRepository;
import com.quickbite.repository.FoodItemRepository;
import com.quickbite.repository.RestaurantRepository;
import com.quickbite.repository.RestaurantServiceAreaRepository;
import com.quickbite.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class Phase9BLocationDiscoveryIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RestaurantRepository restaurantRepository;

    @Autowired
    private RestaurantServiceAreaRepository serviceAreaRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private FoodItemRepository foodItemRepository;

    @Autowired
    private CustomerAddressRepository customerAddressRepository;

    @Test
    void customerAddressesEndpointReturnsOnlyOwnedAddressesIncludingIncompleteLegacyFlag() throws Exception {
        User custA = userRepository.saveAndFlush(new User(
                "Pune Customer", "pune-" + UUID.randomUUID() + "@example.com", "hash",
                "9822011111", "FC Road, Pune", Role.CUSTOMER));
        User custB = userRepository.saveAndFlush(new User(
                "Mumbai Customer", "mumbai-" + UUID.randomUUID() + "@example.com", "hash",
                "9822022222", "Bandra, Mumbai", Role.CUSTOMER));

        CustomerAddress completeDefault = new CustomerAddress(
                custA, AddressLabel.HOME, custA.getFullName(), custA.getPhone(),
                "Flat 101, Deccan Gymkhana", "411004", true);
        completeDefault.setCity("Pune");
        customerAddressRepository.saveAndFlush(completeDefault);

        CustomerAddress incompleteLegacy = new CustomerAddress(
                custA, AddressLabel.WORK, custA.getFullName(), custA.getPhone(),
                "Old Street Address Without PIN", null, false);
        customerAddressRepository.saveAndFlush(incompleteLegacy);

        CustomerAddress otherAddress = new CustomerAddress(
                custB, AddressLabel.HOME, custB.getFullName(), custB.getPhone(),
                "Carter Road, Bandra", "400050", true);
        customerAddressRepository.saveAndFlush(otherAddress);

        mockMvc.perform(get("/api/profile/addresses")
                        .with(user(custA.getEmail()).roles("CUSTOMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].pinCode").value("411004"))
                .andExpect(jsonPath("$.data[0].defaultAddress").value(true))
                .andExpect(jsonPath("$.data[0].deliveryComplete").value(true))
                .andExpect(jsonPath("$.data[1].deliveryComplete").value(false))
                .andExpect(jsonPath("$.data[*].addressLine", not(hasItem("Carter Road, Bandra"))));
    }

    @Test
    void nonCustomerCannotAccessCustomerSavedAddresses() throws Exception {
        mockMvc.perform(get("/api/profile/addresses"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/profile/addresses")
                        .with(user("owner@example.com").roles("RESTAURANT_OWNER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void locationDiscoveryIsolatesPuneAndMumbaiRestaurantsAndFoodsAndRejectsInvalidPin() throws Exception {
        User ownerPune = userRepository.saveAndFlush(new User(
                "Owner P", "ownerp-" + UUID.randomUUID() + "@example.com", "hash",
                "9822033333", "Pune", Role.RESTAURANT_OWNER));
        User ownerMumbai = userRepository.saveAndFlush(new User(
                "Owner M", "ownerm-" + UUID.randomUUID() + "@example.com", "hash",
                "9822044444", "Mumbai", Role.RESTAURANT_OWNER));

        Restaurant puneKitchen = new Restaurant(
                "Pune Poha Kitchen", "Authentic breakfast", "Maharashtrian",
                "Deccan", "Pune", "9822033333");
        puneKitchen.setOwner(ownerPune);
        puneKitchen.setPinCode("411004");
        puneKitchen.setApprovalStatus(ApprovalStatus.APPROVED);
        puneKitchen.setOpen(true);
        puneKitchen.setActive(true);
        puneKitchen = restaurantRepository.saveAndFlush(puneKitchen);
        serviceAreaRepository.saveAndFlush(new RestaurantServiceArea(puneKitchen, "411004", "Deccan"));

        Restaurant mumbaiKitchen = new Restaurant(
                "Mumbai Slice Point", "Fresh pizza", "Italian",
                "Bandra", "Mumbai", "9822044444");
        mumbaiKitchen.setOwner(ownerMumbai);
        mumbaiKitchen.setPinCode("400050");
        mumbaiKitchen.setApprovalStatus(ApprovalStatus.APPROVED);
        mumbaiKitchen.setOpen(true);
        mumbaiKitchen.setActive(true);
        mumbaiKitchen = restaurantRepository.saveAndFlush(mumbaiKitchen);
        serviceAreaRepository.saveAndFlush(new RestaurantServiceArea(mumbaiKitchen, "400050", "Bandra West"));

        Category cat = categoryRepository.saveAndFlush(
                new Category("LocationTest-" + UUID.randomUUID(), "Test"));
        foodItemRepository.saveAndFlush(new FoodItem(
                puneKitchen, cat, "Pune Special Poha", "Warm poha",
                new BigDecimal("60.00"), true, true, null));
        foodItemRepository.saveAndFlush(new FoodItem(
                mumbaiKitchen, cat, "Mumbai Classic Pizza", "Cheesy pizza",
                new BigDecimal("220.00"), true, true, null));

        // Pune PIN 411004 returns Pune kitchen & food, excludes Mumbai
        mockMvc.perform(get("/api/restaurants/search").param("pinCode", "411004"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].name", hasItem("Pune Poha Kitchen")))
                .andExpect(jsonPath("$.data[*].name", not(hasItem("Mumbai Slice Point"))));

        mockMvc.perform(get("/api/food-items/search").param("pinCode", "411004"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].name", hasItem("Pune Special Poha")))
                .andExpect(jsonPath("$.data[*].name", not(hasItem("Mumbai Classic Pizza"))));

        // Unsupported PIN returns empty list cleanly
        mockMvc.perform(get("/api/restaurants/search").param("pinCode", "999999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());

        // Invalid PIN format rejected with 400
        mockMvc.perform(get("/api/restaurants/search").param("pinCode", "0123"))
                .andExpect(status().isBadRequest());
    }
}
