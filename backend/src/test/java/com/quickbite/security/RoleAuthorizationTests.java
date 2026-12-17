
package com.quickbite.security;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import org.springframework.security.test.context.support.WithMockUser;

import org.springframework.test.web.servlet.MockMvc;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Import(RoleAuthorizationTests.TestAccessController.class)
class RoleAuthorizationTests {

    @Autowired
    private MockMvc mockMvc;

    // Test-only controller.
    // These endpoints are not part of production code.

    @RestController
    static class TestAccessController {

        @GetMapping("/api/restaurants/test-access")
        public String publicAccess() {

            return "Public access granted";
        }

        @GetMapping("/api/customer/test-access")
        public String customerAccess() {

            return "Customer access granted";
        }

        @GetMapping("/api/admin/test-access")
        public String adminAccess() {

            return "Admin access granted";
        }

        @GetMapping("/api/owner/test-access")
        public String ownerAccess() {

            return "Owner access granted";
        }

        @GetMapping("/api/unknown/test-access")
        public String unknownAccess() {

            return "Unknown access granted";
        }
    }

    @Test
    void shouldAllowGuestToAccessPublicEndpoint()
            throws Exception {

        mockMvc.perform(
                get("/api/restaurants/test-access")
        )
                .andExpect(status().isOk())

                .andExpect(content().string(
                        "Public access granted"
                ));
    }

    @Test
    void shouldRejectGuestFromCustomerEndpoint()
            throws Exception {

        mockMvc.perform(
                get("/api/customer/test-access")
        )
                .andExpect(status().isUnauthorized())

                .andExpect(jsonPath("$.success")
                        .value(false))

                .andExpect(jsonPath("$.status")
                        .value(401));
    }

    @Test
    void shouldRejectGuestFromAdminEndpoint()
            throws Exception {

        mockMvc.perform(
                get("/api/admin/test-access")
        )
                .andExpect(status().isUnauthorized())

                .andExpect(jsonPath("$.status")
                        .value(401));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void shouldAllowCustomerToAccessCustomerEndpoint()
            throws Exception {

        mockMvc.perform(
                get("/api/customer/test-access")
        )
                .andExpect(status().isOk())

                .andExpect(content().string(
                        "Customer access granted"
                ));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void shouldRejectCustomerFromAdminEndpoint()
            throws Exception {

        mockMvc.perform(
                get("/api/admin/test-access")
        )
                .andExpect(status().isForbidden())

                .andExpect(jsonPath("$.success")
                        .value(false))

                .andExpect(jsonPath("$.status")
                        .value(403))

                .andExpect(jsonPath("$.message")
                        .value("Access denied"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldAllowAdminToAccessAdminEndpoint()
            throws Exception {

        mockMvc.perform(
                get("/api/admin/test-access")
        )
                .andExpect(status().isOk())

                .andExpect(content().string(
                        "Admin access granted"
                ));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldRejectAdminFromCustomerEndpoint()
            throws Exception {

        mockMvc.perform(
                get("/api/customer/test-access")
        )
                .andExpect(status().isForbidden())

                .andExpect(jsonPath("$.status")
                        .value(403));
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void shouldRejectCustomerFromOwnerEndpoint()
            throws Exception {

        mockMvc.perform(
                get("/api/owner/test-access")
        )
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "RESTAURANT_OWNER")
    void shouldAllowOwnerToAccessOwnerEndpoint()
            throws Exception {

        mockMvc.perform(
                get("/api/owner/test-access")
        )
                .andExpect(status().isOk())
                .andExpect(content().string("Owner access granted"));
    }

    @Test
    @WithMockUser(roles = "RESTAURANT_OWNER")
    void shouldRejectOwnerFromCustomerAndAdminEndpoints()
            throws Exception {

        mockMvc.perform(get("/api/customer/test-access"))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/test-access"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldRejectAdminFromOwnerEndpoint()
            throws Exception {

        mockMvc.perform(get("/api/owner/test-access"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void shouldAllowCustomerToAccessPublicEndpoint()
            throws Exception {

        mockMvc.perform(
                get("/api/restaurants/test-access")
        )
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldAllowAdminToAccessPublicEndpoint()
            throws Exception {

        mockMvc.perform(
                get("/api/restaurants/test-access")
        )
                .andExpect(status().isOk());
    }

    @Test
    @WithMockUser(roles = "CUSTOMER")
    void shouldDenyCustomerAccessToUnlistedEndpoint()
            throws Exception {

        mockMvc.perform(
                get("/api/unknown/test-access")
        )
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void shouldDenyAdminAccessToUnlistedEndpoint()
            throws Exception {

        mockMvc.perform(
                get("/api/unknown/test-access")
        )
                .andExpect(status().isForbidden());
    }

    @Test
    void shouldDenyGuestAccessToUnlistedEndpoint()
            throws Exception {

        mockMvc.perform(
                get("/api/unknown/test-access")
        )
                .andExpect(status().isUnauthorized());
    }
}
