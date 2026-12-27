package com.quickbite.controller;

import com.quickbite.entity.AddressLabel;
import com.quickbite.entity.ApprovalStatus;
import com.quickbite.entity.Cart;
import com.quickbite.entity.Category;
import com.quickbite.entity.CustomerAddress;
import com.quickbite.entity.FoodItem;
import com.quickbite.entity.Restaurant;
import com.quickbite.entity.RestaurantServiceArea;
import com.quickbite.entity.Role;
import com.quickbite.entity.User;
import com.quickbite.repository.CartRepository;
import com.quickbite.repository.CategoryRepository;
import com.quickbite.repository.CustomerAddressRepository;
import com.quickbite.repository.FoodItemRepository;
import com.quickbite.repository.RestaurantRepository;
import com.quickbite.repository.RestaurantServiceAreaRepository;
import com.quickbite.repository.UserRepository;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class Phase9CCartServiceabilityIntegrationTests {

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

    @Autowired
    private CartRepository cartRepository;

    @Autowired
    private EntityManager entityManager;

    private record Fixture(
            User custA,
            User custB,
            Restaurant puneRest,
            Restaurant mumbaiRest,
            RestaurantServiceArea puneArea,
            FoodItem puneDish,
            FoodItem puneUnavailableDish,
            FoodItem mumbaiDish,
            CustomerAddress custACompletePune,
            CustomerAddress custAIncomplete,
            CustomerAddress custBMumbai
    ) {}

    private Fixture createFixture() {
        User custA = userRepository.saveAndFlush(new User(
                "Pune Customer", "p9c-a-" + UUID.randomUUID() + "@example.com", "hash",
                "9822011111", "Deccan, Pune", Role.CUSTOMER));
        User custB = userRepository.saveAndFlush(new User(
                "Mumbai Customer", "p9c-b-" + UUID.randomUUID() + "@example.com", "hash",
                "9822022222", "Bandra, Mumbai", Role.CUSTOMER));
        User ownerP = userRepository.saveAndFlush(new User(
                "Owner P", "p9c-op-" + UUID.randomUUID() + "@example.com", "hash",
                "9822033333", "Pune", Role.RESTAURANT_OWNER));
        User ownerM = userRepository.saveAndFlush(new User(
                "Owner M", "p9c-om-" + UUID.randomUUID() + "@example.com", "hash",
                "9822044444", "Mumbai", Role.RESTAURANT_OWNER));

        Restaurant puneRest = new Restaurant(
                "Pune Tiffin House", "Authentic Maharashtrian", "Maharashtrian",
                "Deccan", "Pune", "9822033333");
        puneRest.setOwner(ownerP);
        puneRest.setPinCode("411004");
        puneRest.setDeliveryFee(new BigDecimal("20.00"));
        puneRest.setApprovalStatus(ApprovalStatus.APPROVED);
        puneRest.setActive(true);
        puneRest.setOpen(true);
        puneRest = restaurantRepository.saveAndFlush(puneRest);
        RestaurantServiceArea puneArea = serviceAreaRepository.saveAndFlush(
                new RestaurantServiceArea(puneRest, "411004", "Deccan Gymkhana"));

        Restaurant mumbaiRest = new Restaurant(
                "Bandra Pizza Point", "Fresh woodfired pizza", "Italian",
                "Bandra West", "Mumbai", "9822044444");
        mumbaiRest.setOwner(ownerM);
        mumbaiRest.setPinCode("400050");
        mumbaiRest.setDeliveryFee(new BigDecimal("30.00"));
        mumbaiRest.setApprovalStatus(ApprovalStatus.APPROVED);
        mumbaiRest.setActive(true);
        mumbaiRest.setOpen(true);
        mumbaiRest = restaurantRepository.saveAndFlush(mumbaiRest);
        serviceAreaRepository.saveAndFlush(
                new RestaurantServiceArea(mumbaiRest, "400050", "Bandra West"));

        Category cat = categoryRepository.saveAndFlush(
                new Category("P9C-" + UUID.randomUUID(), "Test category"));

        FoodItem puneDish = foodItemRepository.saveAndFlush(new FoodItem(
                puneRest, cat, "Kanda Poha", "Warm poha",
                new BigDecimal("60.00"), true, true, null));
        FoodItem puneUnavailable = foodItemRepository.saveAndFlush(new FoodItem(
                puneRest, cat, "Sold Out Sabudana", "Unavailable",
                new BigDecimal("70.00"), false, true, null));
        FoodItem mumbaiDish = foodItemRepository.saveAndFlush(new FoodItem(
                mumbaiRest, cat, "Margherita Pizza", "Hand tossed",
                new BigDecimal("240.00"), true, true, null));

        CustomerAddress custACompletePune = new CustomerAddress(
                custA, AddressLabel.HOME, custA.getFullName(), custA.getPhone(),
                "12 FC Road", "411004", true);
        custACompletePune.setCity("Pune");
        custACompletePune = customerAddressRepository.saveAndFlush(custACompletePune);

        CustomerAddress custAIncomplete = customerAddressRepository.saveAndFlush(new CustomerAddress(
                custA, AddressLabel.WORK, custA.getFullName(), custA.getPhone(),
                "Legacy No-PIN Office", null, false));

        CustomerAddress custBMumbai = new CustomerAddress(
                custB, AddressLabel.HOME, custB.getFullName(), custB.getPhone(),
                "44 Pali Hill", "400050", true);
        custBMumbai.setCity("Mumbai");
        custBMumbai = customerAddressRepository.saveAndFlush(custBMumbai);

        return new Fixture(
                custA, custB, puneRest, mumbaiRest, puneArea,
                puneDish, puneUnavailable, mumbaiDish,
                custACompletePune, custAIncomplete, custBMumbai
        );
    }

    private long extractCartItemId(String json) {
        return Long.parseLong(json.replaceAll(".*\"items\":\\[\\{\"id\":(\\d+).*", "$1"));
    }

    @Test
    void serviceablePuneAndMumbaiAdditionsSucceedWhileCrossCityAndUnsupportedPinsFail() throws Exception {
        Fixture f = createFixture();

        // 1. Valid Pune PIN + Pune kitchen succeeds
        mockMvc.perform(post("/api/cart/items")
                        .with(user(f.custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 1,
                                    "deliveryPinCode": "411004"
                                }
                                """.formatted(f.puneDish.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.locationServiceable").value(true))
                .andExpect(jsonPath("$.data.deliveryPinCode").value("411004"))
                .andExpect(jsonPath("$.data.serviceAreaName").value("Deccan Gymkhana"))
                .andExpect(jsonPath("$.data.checkoutReady").value(true));

        // 2. Valid Mumbai PIN + Mumbai kitchen succeeds for customer B
        mockMvc.perform(post("/api/cart/items")
                        .with(user(f.custB.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 1,
                                    "deliveryPinCode": "400050"
                                }
                                """.formatted(f.mumbaiDish.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.locationServiceable").value(true))
                .andExpect(jsonPath("$.data.checkoutReady").value(true));

        // 3. Pune PIN attempting to add Mumbai food -> 409 LOCATION_NOT_SERVICEABLE
        mockMvc.perform(post("/api/cart/items")
                        .with(user(f.custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 1,
                                    "deliveryPinCode": "411004"
                                }
                                """.formatted(f.mumbaiDish.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.data.reasonCode").value("LOCATION_NOT_SERVICEABLE"))
                .andExpect(jsonPath("$.data.deliveryPinCode").value("411004"));

        // 4. Mumbai PIN attempting to add Pune food -> 409 LOCATION_NOT_SERVICEABLE
        mockMvc.perform(post("/api/cart/items")
                        .with(user(f.custB.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 1,
                                    "deliveryPinCode": "400050"
                                }
                                """.formatted(f.puneDish.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.data.reasonCode").value("LOCATION_NOT_SERVICEABLE"));

        // 5. Missing PIN -> 400 LOCATION_PIN_REQUIRED
        mockMvc.perform(post("/api/cart/items")
                        .with(user(f.custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 1
                                }
                                """.formatted(f.puneDish.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.reasonCode").value("LOCATION_PIN_REQUIRED"));

        // 6. Invalid PIN -> 400 INVALID_DELIVERY_PIN
        mockMvc.perform(post("/api/cart/items")
                        .with(user(f.custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 1,
                                    "deliveryPinCode": "0123"
                                }
                                """.formatted(f.puneDish.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.reasonCode").value("INVALID_DELIVERY_PIN"));

        // 7. Unsupported PIN 999999 -> 409 LOCATION_NOT_SERVICEABLE
        mockMvc.perform(post("/api/cart/items")
                        .with(user(f.custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 1,
                                    "deliveryPinCode": "999999"
                                }
                                """.formatted(f.puneDish.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.data.reasonCode").value("LOCATION_NOT_SERVICEABLE"));
    }

    @Test
    void inactiveServiceAreaClosedSuspendedRestaurantAndUnavailableDishAreRejected() throws Exception {
        Fixture f = createFixture();

        // 11. Unavailable food item
        mockMvc.perform(post("/api/cart/items")
                        .with(user(f.custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 1,
                                    "deliveryPinCode": "411004"
                                }
                                """.formatted(f.puneUnavailableDish.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("unavailable")));

        // 8. Inactive service area record
        f.puneArea.setActive(false);
        serviceAreaRepository.saveAndFlush(f.puneArea);

        mockMvc.perform(post("/api/cart/items")
                        .with(user(f.custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 1,
                                    "deliveryPinCode": "411004"
                                }
                                """.formatted(f.puneDish.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.data.reasonCode").value("LOCATION_NOT_SERVICEABLE"));

        // Re-enable service area, test 9. Closed restaurant
        f.puneArea.setActive(true);
        serviceAreaRepository.saveAndFlush(f.puneArea);
        f.puneRest.setOpen(false);
        restaurantRepository.saveAndFlush(f.puneRest);

        mockMvc.perform(post("/api/cart/items")
                        .with(user(f.custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 1,
                                    "deliveryPinCode": "411004"
                                }
                                """.formatted(f.puneDish.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("closed")));

        // 10. Suspended restaurant
        f.puneRest.setOpen(true);
        f.puneRest.setActive(false);
        restaurantRepository.saveAndFlush(f.puneRest);

        mockMvc.perform(post("/api/cart/items")
                        .with(user(f.custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 1,
                                    "deliveryPinCode": "411004"
                                }
                                """.formatted(f.puneDish.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("unavailable")));
    }

    @Test
    void incompatibleCartBlocksIncreasesAndInvalidReplaceWhileAllowingReduceRemoveClearAndValidReplace() throws Exception {
        Fixture f = createFixture();

        // Add Pune dish x2 under Pune PIN 411004
        String addedJson = mockMvc.perform(post("/api/cart/items")
                        .with(user(f.custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 2,
                                    "deliveryPinCode": "411004"
                                }
                                """.formatted(f.puneDish.getId())))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        long cartItemId = extractCartItemId(addedJson);

        // Customer switches location to Mumbai 400050 -> Pune cart preserved but checkoutReady=false
        mockMvc.perform(post("/api/cart/validate")
                        .with(user(f.custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "deliveryPinCode": "400050"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.empty").value(false))
                .andExpect(jsonPath("$.data.itemCount").value(2))
                .andExpect(jsonPath("$.data.locationServiceable").value(false))
                .andExpect(jsonPath("$.data.incompatibilityReason").value("LOCATION_NOT_SERVICEABLE"))
                .andExpect(jsonPath("$.data.checkoutReady").value(false))
                .andExpect(jsonPath("$.data.warnings", hasItem(containsString("400050"))));

        // Location alternatives include Bandra Pizza Point's Margherita Pizza
        mockMvc.perform(get("/api/cart/location-alternatives")
                        .param("pinCode", "400050")
                        .with(user(f.custA.getEmail()).roles("CUSTOMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].id", hasItem(f.mumbaiDish.getId().intValue())));

        // 12. Quantity increase under incompatible Mumbai PIN is rejected (qty stays 2)
        mockMvc.perform(put("/api/cart/items/{id}", cartItemId)
                        .with(user(f.custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "quantity": 3,
                                    "deliveryPinCode": "400050"
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.data.reasonCode").value("LOCATION_NOT_SERVICEABLE"));

        // 13. Quantity reduction on incompatible cart succeeds (2 -> 1)
        mockMvc.perform(put("/api/cart/items/{id}", cartItemId)
                        .with(user(f.custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "quantity": 1,
                                    "deliveryPinCode": "400050"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.itemCount").value(1))
                .andExpect(jsonPath("$.data.locationServiceable").value(false))
                .andExpect(jsonPath("$.data.checkoutReady").value(false));

        // 16. Invalid replacement (unserviceable restaurant for active PIN 999999 with replaceCart=true)
        //     must fail and PRESERVE existing Pune cart intact
        mockMvc.perform(post("/api/cart/items")
                        .with(user(f.custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 1,
                                    "replaceCart": true,
                                    "deliveryPinCode": "999999"
                                }
                                """.formatted(f.mumbaiDish.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.data.reasonCode").value("LOCATION_NOT_SERVICEABLE"));

        mockMvc.perform(get("/api/cart")
                        .param("pinCode", "411004")
                        .with(user(f.custA.getEmail()).roles("CUSTOMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.restaurantId").value(f.puneRest.getId()))
                .andExpect(jsonPath("$.data.itemCount").value(1))
                .andExpect(jsonPath("$.data.checkoutReady").value(true));

        // 17. Valid confirmed replacement to Bandra Pizza Point under Mumbai PIN 400050 succeeds
        mockMvc.perform(post("/api/cart/items")
                        .with(user(f.custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 2,
                                    "replaceCart": true,
                                    "deliveryPinCode": "400050"
                                }
                                """.formatted(f.mumbaiDish.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.restaurantId").value(f.mumbaiRest.getId()))
                .andExpect(jsonPath("$.data.items", hasSize(1)))
                .andExpect(jsonPath("$.data.locationServiceable").value(true))
                .andExpect(jsonPath("$.data.checkoutReady").value(true));

        // 14. Removing item while location is now Pune 411004 (incompatible with Mumbai cart) works
        String mumbaiCartJson = mockMvc.perform(get("/api/cart")
                        .param("pinCode", "400050")
                        .with(user(f.custA.getEmail()).roles("CUSTOMER")))
                .andReturn()
                .getResponse()
                .getContentAsString();
        long mumbaiItemId = extractCartItemId(mumbaiCartJson);

        mockMvc.perform(delete("/api/cart/items/{id}", mumbaiItemId)
                        .param("pinCode", "411004")
                        .with(user(f.custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.empty").value(true));

        // 15. Re-add Mumbai item and verify clearing incompatible cart under Pune PIN succeeds
        mockMvc.perform(post("/api/cart/items")
                        .with(user(f.custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 1,
                                    "deliveryPinCode": "400050"
                                }
                                """.formatted(f.mumbaiDish.getId())))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/cart")
                        .param("pinCode", "411004")
                        .with(user(f.custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.empty").value(true));
    }

    @Test
    void savedAddressOwnershipCompletenessAndBypassAttemptsAreEnforced() throws Exception {
        Fixture f = createFixture();

        // Valid complete saved address belonging to custA works
        mockMvc.perform(post("/api/cart/items")
                        .with(user(f.custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 1,
                                    "deliveryAddressId": %d,
                                    "deliveryPinCode": "411004"
                                }
                                """.formatted(f.puneDish.getId(), f.custACompletePune.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.locationServiceable").value(true));

        // 18a. Mismatched deliveryPinCode vs saved address PIN is rejected
        mockMvc.perform(post("/api/cart/items")
                        .with(user(f.custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 1,
                                    "deliveryAddressId": %d,
                                    "deliveryPinCode": "400050"
                                }
                                """.formatted(f.mumbaiDish.getId(), f.custACompletePune.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.reasonCode").value("SAVED_ADDRESS_PIN_MISMATCH"));

        // 18b. Incomplete legacy saved address cannot establish delivery eligibility
        mockMvc.perform(post("/api/cart/items")
                        .with(user(f.custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 1,
                                    "deliveryAddressId": %d
                                }
                                """.formatted(f.puneDish.getId(), f.custAIncomplete.getId())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.reasonCode").value("INCOMPLETE_SAVED_ADDRESS"));

        // 19. Unauthorized saved-address identifier belonging to Customer B is rejected with 403
        mockMvc.perform(post("/api/cart/items")
                        .with(user(f.custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 1,
                                    "deliveryAddressId": %d
                                }
                                """.formatted(f.mumbaiDish.getId(), f.custBMumbai.getId())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.data.reasonCode").value("UNAUTHORIZED_SAVED_ADDRESS"));
    }

    @Test
    void staleCartVersionTriggersOptimisticLockingProtection() throws Exception {
        Fixture f = createFixture();

        mockMvc.perform(post("/api/cart/items")
                        .with(user(f.custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 1,
                                    "deliveryPinCode": "411004"
                                }
                                """.formatted(f.puneDish.getId())))
                .andExpect(status().isOk());

        Cart staleSnapshot = cartRepository.findDetailedByUserId(f.custA.getId()).orElseThrow();
        entityManager.detach(staleSnapshot);

        // Simulate a concurrent transaction incrementing cart version in DB
        entityManager.createQuery("UPDATE Cart c SET c.version = c.version + 1 WHERE c.id = :id")
                .setParameter("id", staleSnapshot.getId())
                .executeUpdate();
        entityManager.clear();

        // Saving detached snapshot with stale @Version fails optimistically without silent overwrite
        staleSnapshot.setRestaurant(null);
        assertThrows(
                ObjectOptimisticLockingFailureException.class,
                () -> cartRepository.saveAndFlush(staleSnapshot)
        );
    }
}
