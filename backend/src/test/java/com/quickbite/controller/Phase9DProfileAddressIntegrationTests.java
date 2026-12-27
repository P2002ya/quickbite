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
import com.quickbite.service.ProfileService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Phase9DProfileAddressIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CustomerAddressRepository customerAddressRepository;

    @Autowired
    private RestaurantRepository restaurantRepository;

    @Autowired
    private RestaurantServiceAreaRepository serviceAreaRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private FoodItemRepository foodItemRepository;

    @Autowired
    private ProfileService profileService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private User saveUser(String name, String prefix, Role role, boolean active) {
        User u = new User(
                name,
                prefix + "-" + UUID.randomUUID() + "@example.com",
                passwordEncoder.encode("QuickBite123"),
                "9822012345",
                "FC Road, Pune",
                role
        );
        u.setActive(active);
        return userRepository.saveAndFlush(u);
    }

    private long extractId(String json) {
        return Long.parseLong(json.replaceAll(".*\"id\":(\\d+).*", "$1"));
    }

    @Test
    @Transactional
    void profileRetrievalUpdateAndValidationWorkCorrectly() throws Exception {
        User cust = saveUser("Aarav Customer", "p9d-prof", Role.CUSTOMER, true);

        // 1. Customer profile retrieval (registered email read-only)
        mockMvc.perform(get("/api/profile")
                        .with(user(cust.getEmail()).roles("CUSTOMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value(cust.getEmail()))
                .andExpect(jsonPath("$.data.fullName").value("Aarav Customer"))
                .andExpect(jsonPath("$.data.role").value("CUSTOMER"));

        // 2. Valid account update via PATCH /api/profile
        mockMvc.perform(patch("/api/profile")
                        .with(user(cust.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "fullName": "Aarav Updated",
                                    "phone": "9876501234"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fullName").value("Aarav Updated"))
                .andExpect(jsonPath("$.data.phone").value("9876501234"))
                .andExpect(jsonPath("$.data.email").value(cust.getEmail()));

        // 3. Invalid account update rejected
        mockMvc.perform(patch("/api/profile")
                        .with(user(cust.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "fullName": "A",
                                    "phone": "123"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.fullName").exists())
                .andExpect(jsonPath("$.data.phone").exists());

        // 18. Legacy PUT /api/profile synchronizes default address + users.address/pin_code
        mockMvc.perform(put("/api/profile")
                        .with(user(cust.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "fullName": "Aarav LegacySync",
                                    "phone": "9876501234",
                                    "address": "Lane 5, Koregaon Park",
                                    "pinCode": "411001"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.address").value("Lane 5, Koregaon Park"))
                .andExpect(jsonPath("$.data.pinCode").value("411001"));

        List<CustomerAddress> syncedAddresses =
                customerAddressRepository.findByUser_IdOrderByDefaultAddressDescUpdatedAtDesc(cust.getId());
        assertThat(syncedAddresses).hasSize(1);
        assertThat(syncedAddresses.get(0).getPinCode()).isEqualTo("411001");
        assertThat(syncedAddresses.get(0).getDefaultAddress()).isTrue();
        assertThat(syncedAddresses.get(0).getDeliveryComplete()).isTrue();
    }

    @Test
    @Transactional
    void addressCrudLabelsValidationDefaultRulesLegacyCompletionAndUncoveredPinWork() throws Exception {
        User cust = saveUser("Meera Customer", "p9d-crud", Role.CUSTOMER, true);

        // 7. Invalid label rejected
        mockMvc.perform(post("/api/profile/addresses")
                        .with(user(cust.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "label": "VACATION",
                                    "recipientName": "Meera",
                                    "phone": "9876543210",
                                    "addressLine": "Flat 10, Shivaji Nagar",
                                    "pinCode": "411004"
                                }
                                """))
                .andExpect(status().isBadRequest());

        // 8 & 9. Missing mandatory fields and invalid PIN rejected
        mockMvc.perform(post("/api/profile/addresses")
                        .with(user(cust.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "label": "HOME",
                                    "recipientName": "",
                                    "phone": "9876543210",
                                    "addressLine": "Flat",
                                    "pinCode": "0123"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.recipientName").exists())
                .andExpect(jsonPath("$.data.pinCode").exists());

        // 4 & 6. First complete address (HOME) automatically becomes default + syncs users table
        String homeRes = mockMvc.perform(post("/api/profile/addresses")
                        .with(user(cust.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "label": "HOME",
                                    "recipientName": "Meera Home",
                                    "phone": "9876543210",
                                    "addressLine": "22 Deccan Gymkhana",
                                    "landmark": "Near Goodluck",
                                    "city": "Pune",
                                    "pinCode": "411004",
                                    "defaultAddress": false
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.label").value("HOME"))
                .andExpect(jsonPath("$.data.defaultAddress").value(true))
                .andExpect(jsonPath("$.data.deliveryComplete").value(true))
                .andReturn()
                .getResponse()
                .getContentAsString();
        long homeId = extractId(homeRes);

        // 5 & 6. Second address (WORK) is non-default unless requested
        String workRes = mockMvc.perform(post("/api/profile/addresses")
                        .with(user(cust.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "label": "WORK",
                                    "recipientName": "Meera Office",
                                    "phone": "9822098765",
                                    "addressLine": "14 Carter Road, Bandra West",
                                    "city": "Mumbai",
                                    "pinCode": "400050",
                                    "defaultAddress": false
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.label").value("WORK"))
                .andExpect(jsonPath("$.data.defaultAddress").value(false))
                .andReturn()
                .getResponse()
                .getContentAsString();
        long workId = extractId(workRes);

        // 25 & 6. Valid address (OTHER) with PIN outside QuickBite service coverage saves cleanly as deliveryComplete=true
        String remoteRes = mockMvc.perform(post("/api/profile/addresses")
                        .with(user(cust.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "label": "OTHER",
                                    "recipientName": "Meera Remote",
                                    "phone": "9822098765",
                                    "addressLine": "88 Residency Road, Civil Lines",
                                    "city": "Jaipur",
                                    "pinCode": "302001",
                                    "defaultAddress": false
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.label").value("OTHER"))
                .andExpect(jsonPath("$.data.pinCode").value("302001"))
                .andExpect(jsonPath("$.data.deliveryComplete").value(true))
                .andReturn()
                .getResponse()
                .getContentAsString();
        long remoteId = extractId(remoteRes);

        // 12 & 13. Switch default from HOME to WORK -> updates legacy users.pin_code & users.address
        mockMvc.perform(patch("/api/profile/addresses/{id}/default", workId)
                        .with(user(cust.getEmail()).roles("CUSTOMER"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.defaultAddress").value(true));

        User refreshedAfterWorkDefault = userRepository.findById(cust.getId()).orElseThrow();
        assertThat(refreshedAfterWorkDefault.getPinCode()).isEqualTo("400050");
        assertThat(refreshedAfterWorkDefault.getAddress()).isEqualTo("14 Carter Road, Bandra West");

        // 10. Update OTHER address fields cleanly
        mockMvc.perform(put("/api/profile/addresses/{id}", remoteId)
                        .with(user(cust.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "label": "OTHER",
                                    "recipientName": "Meera Parents",
                                    "phone": "9822098765",
                                    "addressLine": "90 MI Road, Central",
                                    "city": "Jaipur",
                                    "pinCode": "302001",
                                    "defaultAddress": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.recipientName").value("Meera Parents"));

        // 11. Complete a legacy missing-PIN address & verify deliveryComplete flips to true
        CustomerAddress legacyMissingPin = customerAddressRepository.saveAndFlush(new CustomerAddress(
                cust, AddressLabel.HOME, cust.getFullName(), cust.getPhone(),
                "Old Wada Without PIN", null, false));

        mockMvc.perform(patch("/api/profile/addresses/{id}/default", legacyMissingPin.getId())
                        .with(user(cust.getEmail()).roles("CUSTOMER"))
                        .with(csrf()))
                .andExpect(status().isBadRequest());

        mockMvc.perform(put("/api/profile/addresses/{id}", legacyMissingPin.getId())
                        .with(user(cust.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "label": "HOME",
                                    "recipientName": "Meera Legacy",
                                    "phone": "9822012345",
                                    "addressLine": "Old Wada Restored, Sadashiv Peth",
                                    "city": "Pune",
                                    "pinCode": "411030",
                                    "defaultAddress": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pinCode").value("411030"))
                .andExpect(jsonPath("$.data.deliveryComplete").value(true));

        // 15. Delete non-default address (remoteId) -> WORK remains default
        mockMvc.perform(delete("/api/profile/addresses/{id}", remoteId)
                        .with(user(cust.getEmail()).roles("CUSTOMER"))
                        .with(csrf()))
                .andExpect(status().isOk());

        assertThat(customerAddressRepository.findByUser_IdAndDefaultAddressTrue(cust.getId()))
                .isPresent()
                .get()
                .extracting(CustomerAddress::getId)
                .isEqualTo(workId);

        // 16. Delete current default address (workId) -> most recently updated complete remaining address becomes default
        mockMvc.perform(delete("/api/profile/addresses/{id}", workId)
                        .with(user(cust.getEmail()).roles("CUSTOMER"))
                        .with(csrf()))
                .andExpect(status().isOk());

        CustomerAddress replacementDefault =
                customerAddressRepository.findByUser_IdAndDefaultAddressTrue(cust.getId()).orElseThrow();
        assertThat(replacementDefault.getDeliveryComplete()).isTrue();

        // 17. Delete remaining addresses -> deleting final address leaves no default & clears legacy address/pin
        mockMvc.perform(delete("/api/profile/addresses/{id}", homeId)
                        .with(user(cust.getEmail()).roles("CUSTOMER"))
                        .with(csrf()))
                .andExpect(status().isOk());

        mockMvc.perform(delete("/api/profile/addresses/{id}", legacyMissingPin.getId())
                        .with(user(cust.getEmail()).roles("CUSTOMER"))
                        .with(csrf()))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/profile/addresses")
                        .with(user(cust.getEmail()).roles("CUSTOMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(0)));

        User afterDeleteAll = userRepository.findById(cust.getId()).orElseThrow();
        assertThat(afterDeleteAll.getAddress()).isNull();
        assertThat(afterDeleteAll.getPinCode()).isNull();
    }

    @Test
    @Transactional
    void crossCustomerIdorProtectionRoleRestrictionsAndCartIntegrationWork() throws Exception {
        User custA = saveUser("Cust A", "p9d-idor-a", Role.CUSTOMER, true);
        User custB = saveUser("Cust B", "p9d-idor-b", Role.CUSTOMER, true);
        User owner = saveUser("Owner User", "p9d-owner", Role.RESTAURANT_OWNER, true);
        User suspended = saveUser("Suspended Cust", "p9d-susp", Role.CUSTOMER, false);

        CustomerAddress addrB = new CustomerAddress(
                custB, AddressLabel.HOME, custB.getFullName(), custB.getPhone(),
                "Secret Address B", "400050", true);
        addrB.setCity("Mumbai");
        addrB = customerAddressRepository.saveAndFlush(addrB);

        // 19, 20, 21, 22. Cross-customer IDOR guards
        mockMvc.perform(get("/api/profile/addresses")
                        .with(user(custA.getEmail()).roles("CUSTOMER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[*].addressLine", not(hasItem("Secret Address B"))));

        mockMvc.perform(put("/api/profile/addresses/{id}", addrB.getId())
                        .with(user(custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "label": "HOME",
                                    "recipientName": "Attacker",
                                    "phone": "9876543210",
                                    "addressLine": "Tampered Address",
                                    "pinCode": "411004"
                                }
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/profile/addresses/{id}/default", addrB.getId())
                        .with(user(custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf()))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/profile/addresses/{id}", addrB.getId())
                        .with(user(custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf()))
                .andExpect(status().isForbidden());

        // 23 & 24. Unauthenticated, owner, and suspended customer denied
        mockMvc.perform(get("/api/profile/addresses")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/profile/addresses")
                        .with(user(owner.getEmail()).roles("RESTAURANT_OWNER")))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/profile/addresses")
                        .with(user(suspended.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "label": "HOME",
                                    "recipientName": "Suspended",
                                    "phone": "9876543210",
                                    "addressLine": "Blocked Address",
                                    "pinCode": "411004"
                                }
                                """))
                .andExpect(status().isUnauthorized());

        // 26. Integration with Cart Guardian using newly saved Customer A address
        String savedJson = mockMvc.perform(post("/api/profile/addresses")
                        .with(user(custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "label": "HOME",
                                    "recipientName": "Cust A",
                                    "phone": "9822012345",
                                    "addressLine": "Deccan Corner",
                                    "city": "Pune",
                                    "pinCode": "411004",
                                    "defaultAddress": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();
        long addrAId = extractId(savedJson);

        Restaurant puneKitchen = new Restaurant(
                "P9D Pune Kitchen", "Poha & Thalipeeth", "Maharashtrian",
                "FC Road", "Pune", "9822033333");
        puneKitchen.setOwner(owner);
        puneKitchen.setPinCode("411004");
        puneKitchen.setApprovalStatus(ApprovalStatus.APPROVED);
        puneKitchen.setActive(true);
        puneKitchen.setOpen(true);
        puneKitchen = restaurantRepository.saveAndFlush(puneKitchen);
        serviceAreaRepository.saveAndFlush(new RestaurantServiceArea(puneKitchen, "411004", "Deccan"));

        Category cat = categoryRepository.saveAndFlush(
                new Category("P9D-Cat-" + UUID.randomUUID(), "Test"));
        FoodItem dish = foodItemRepository.saveAndFlush(new FoodItem(
                puneKitchen, cat, "Sabudana Khichdi", "Fasting classic",
                new BigDecimal("85.00"), true, true, null));

        mockMvc.perform(post("/api/cart/items")
                        .with(user(custA.getEmail()).roles("CUSTOMER"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "foodItemId": %d,
                                    "quantity": 1,
                                    "deliveryAddressId": %d
                                }
                                """.formatted(dish.getId(), addrAId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deliveryPinCode").value("411004"))
                .andExpect(jsonPath("$.data.locationServiceable").value(true));
    }

    @Test
    void concurrentDefaultAddressSwitchesMaintainExactlyOneDefault() throws Exception {
        // Real committed rows across separate transactions so MySQL row locks & generated default_marker interact
        User cust = saveUser("Concurrent Customer", "p9d-conc", Role.CUSTOMER, true);
        CustomerAddress a1 = customerAddressRepository.saveAndFlush(new CustomerAddress(
                cust, AddressLabel.HOME, cust.getFullName(), cust.getPhone(),
                "Addr 1 Pune", "411004", true));
        CustomerAddress a2 = customerAddressRepository.saveAndFlush(new CustomerAddress(
                cust, AddressLabel.WORK, cust.getFullName(), cust.getPhone(),
                "Addr 2 Mumbai", "400050", false));
        CustomerAddress a3 = customerAddressRepository.saveAndFlush(new CustomerAddress(
                cust, AddressLabel.OTHER, cust.getFullName(), cust.getPhone(),
                "Addr 3 Bengaluru", "560001", false));

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch go = new CountDownLatch(1);
        try {
            Callable<Void> task1 = () -> {
                ready.countDown();
                go.await();
                profileService.setDefaultAddress(cust.getEmail(), a2.getId());
                return null;
            };
            Callable<Void> task2 = () -> {
                ready.countDown();
                go.await();
                profileService.setDefaultAddress(cust.getEmail(), a3.getId());
                return null;
            };
            Future<Void> f1 = pool.submit(task1);
            Future<Void> f2 = pool.submit(task2);
            ready.await();
            go.countDown();
            f1.get();
            f2.get();

            List<CustomerAddress> finalAddresses =
                    customerAddressRepository.findByUser_IdOrderByDefaultAddressDescUpdatedAtDesc(cust.getId());
            long defaultCount = finalAddresses.stream()
                    .filter(a -> Boolean.TRUE.equals(a.getDefaultAddress()))
                    .count();
            assertThat(defaultCount).isEqualTo(1L);
            assertThat(a1.getId()).isNotNull();
        } finally {
            pool.shutdownNow();
            customerAddressRepository.deleteAllById(List.of(a1.getId(), a2.getId(), a3.getId()));
            userRepository.deleteById(cust.getId());
        }
    }
}
