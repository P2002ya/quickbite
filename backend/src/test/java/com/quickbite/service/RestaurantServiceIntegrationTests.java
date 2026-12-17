
package com.quickbite.service;

import com.quickbite.dto.restaurant.RestaurantRequest;
import com.quickbite.dto.restaurant.RestaurantResponse;
import com.quickbite.dto.restaurant.RestaurantStatusRequest;
import com.quickbite.entity.ApprovalStatus;
import com.quickbite.entity.Restaurant;
import com.quickbite.exception.BadRequestException;
import com.quickbite.exception.ResourceNotFoundException;
import com.quickbite.repository.RestaurantRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class RestaurantServiceIntegrationTests {

    @Autowired
    private RestaurantService restaurantService;

    @Autowired
    private RestaurantRepository restaurantRepository;

    private String uniqueName(String suffix) {
        return "QB-" + UUID.randomUUID() + " " + suffix;
    }

    private RestaurantRequest request(
            String name,
            String city,
            String cuisine) {

        return new RestaurantRequest(
                name,
                "Test restaurant description",
                cuisine,
                "123 Test Road",
                city,
                "9876543210"
        );
    }

    @Test
    void shouldCreateRestaurantWithDefaults() {

        RestaurantResponse created =
                restaurantService.createRestaurant(
                        request(
                                "  " + uniqueName("Kitchen") + "  ",
                                "  Pune  ",
                                "  Indian  "
                        )
                );

        assertThat(created.id()).isPositive();
        assertThat(created.name()).doesNotStartWith(" ");
        assertThat(created.city()).isEqualTo("Pune");
        assertThat(created.cuisineType()).isEqualTo("Indian");
        assertThat(created.open()).isTrue();

        assertThat(created.rating())
                .isEqualByComparingTo(BigDecimal.ZERO);

        assertThat(created.createdAt()).isNotNull();

        assertThat(restaurantRepository.findById(created.id()))
                .isPresent();
    }

    @Test
    void shouldUpdateDetailsWithoutChangingRatingOrStatus() {

        RestaurantResponse created =
                restaurantService.createRestaurant(
                        request(uniqueName("Original"), "Pune", "Indian")
                );

        Restaurant entity = restaurantRepository
                .findById(created.id())
                .orElseThrow();

        entity.setRating(new BigDecimal("4.50"));
        entity.setOpen(false);

        restaurantRepository.saveAndFlush(entity);

        RestaurantResponse updated =
                restaurantService.updateRestaurant(
                        created.id(),
                        request(
                                uniqueName("Updated"),
                                "Mumbai",
                                "Chinese"
                        )
                );

        assertThat(updated.city()).isEqualTo("Mumbai");
        assertThat(updated.cuisineType()).isEqualTo("Chinese");
        assertThat(updated.open()).isFalse();

        assertThat(updated.rating())
                .isEqualByComparingTo("4.50");
    }

    @Test
    void shouldOpenAndCloseRestaurant() {

        RestaurantResponse created =
                restaurantService.createRestaurant(
                        request(uniqueName("Cafe"), "Pune", "Cafe")
                );

        RestaurantResponse closed =
                restaurantService.updateRestaurantStatus(
                        created.id(),
                        new RestaurantStatusRequest(false)
                );

        assertThat(closed.open()).isFalse();

        RestaurantResponse reopened =
                restaurantService.updateRestaurantStatus(
                        created.id(),
                        new RestaurantStatusRequest(true)
                );

        assertThat(reopened.open()).isTrue();
    }

    @Test
    void shouldSearchWithCombinedFilters() {

        String prefix = "QB-" + UUID.randomUUID();

        RestaurantResponse matching =
                restaurantService.createRestaurant(
                        request(prefix + " Spice Kitchen", "Pune", "Chinese")
                );

        RestaurantResponse wrongCity =
                restaurantService.createRestaurant(
                        request(prefix + " Spice Mumbai", "Mumbai", "Chinese")
                );

        RestaurantResponse wrongCuisine =
                restaurantService.createRestaurant(
                        request(prefix + " Spice Indian", "Pune", "Indian")
                );

        RestaurantResponse closed =
                restaurantService.createRestaurant(
                        request(prefix + " Spice Closed", "Pune", "Chinese")
                );

        restaurantService.updateRestaurantStatus(
                closed.id(),
                new RestaurantStatusRequest(false)
        );

        List<Long> results = restaurantService
                .searchRestaurants(
                        (prefix + " SPICE").toUpperCase(Locale.ROOT),
                        "pUnE",
                        "cHiNeSe"
                )
                .stream()
                .map(RestaurantResponse::id)
                .toList();

        assertThat(results).contains(matching.id());

        assertThat(results).doesNotContain(
                wrongCity.id(),
                wrongCuisine.id(),
                closed.id()
        );
    }

    @Test
    void shouldSearchUsingOptionalFilters() {

        String name = uniqueName("Special Bistro");

        RestaurantResponse created =
                restaurantService.createRestaurant(
                        request(name, "Pune", "Continental")
                );

        assertThat(restaurantService.searchRestaurants(
                name, null, null))
                .extracting(RestaurantResponse::id)
                .contains(created.id());

        assertThat(restaurantService.searchRestaurants(
                null, "pune", null))
                .extracting(RestaurantResponse::id)
                .contains(created.id());

        assertThat(restaurantService.searchRestaurants(
                null, null, "continental"))
                .extracting(RestaurantResponse::id)
                .contains(created.id());
    }

    @Test
    void shouldHideClosedRestaurantsFromPublicList() {

        RestaurantResponse created =
                restaurantService.createRestaurant(
                        request(uniqueName("Closed"), "Pune", "Indian")
                );

        restaurantService.updateRestaurantStatus(
                created.id(),
                new RestaurantStatusRequest(false)
        );

        assertThat(restaurantService.getOpenRestaurants())
                .extracting(RestaurantResponse::id)
                .doesNotContain(created.id());

        assertThat(restaurantService.getRestaurantById(
                created.id()).open())
                .isFalse();

        assertThat(restaurantService.getAllRestaurants())
                .extracting(RestaurantResponse::id)
                .contains(created.id());
    }

    @Test
    void shouldRejectInvalidRestaurantDetails() {

        assertThatThrownBy(() ->
                restaurantService.createRestaurant(
                        request("   ", "Pune", "Indian")
                ))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Restaurant name");

        RestaurantRequest invalidPhone =
                new RestaurantRequest(
                        uniqueName("Cafe"),
                        "Description",
                        "Indian",
                        "Test Road",
                        "Pune",
                        "INVALID"
                );

        assertThatThrownBy(() ->
                restaurantService.createRestaurant(invalidPhone))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("contact number");
    }

    @Test
    void shouldRejectInvalidStatusAndMissingRestaurant() {

        RestaurantResponse created =
                restaurantService.createRestaurant(
                        request(uniqueName("Cafe"), "Pune", "Indian")
                );

        assertThatThrownBy(() ->
                restaurantService.updateRestaurantStatus(
                        created.id(),
                        new RestaurantStatusRequest(null)
                ))
                .isInstanceOf(BadRequestException.class);

        assertThatThrownBy(() ->
                restaurantService.getRestaurantById(-1L))
                .isInstanceOf(BadRequestException.class);

        assertThatThrownBy(() ->
                restaurantService.getRestaurantById(Long.MAX_VALUE))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void shouldExcludePendingRejectedAndSuspendedFromPublicQueries() {
        Restaurant pending = new Restaurant(
                uniqueName("Pending"), "Desc", "Indian", "Road", "Pune", "9876543210");
        pending = restaurantRepository.saveAndFlush(pending);

        Restaurant suspended = new Restaurant(
                uniqueName("Suspended"), "Desc", "Indian", "Road", "Pune", "9876543210");
        suspended.setApprovalStatus(ApprovalStatus.APPROVED);
        suspended.setActive(false);
        suspended = restaurantRepository.saveAndFlush(suspended);

        assertThat(restaurantService.getOpenRestaurants())
                .extracting(RestaurantResponse::id)
                .doesNotContain(pending.getId(), suspended.getId());

        Long pendingId = pending.getId();
        assertThatThrownBy(() -> restaurantService.getPublicRestaurantById(pendingId))
                .isInstanceOf(ResourceNotFoundException.class);

        Long suspendedId = suspended.getId();
        assertThatThrownBy(() -> restaurantService.getPublicRestaurantById(suspendedId))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
