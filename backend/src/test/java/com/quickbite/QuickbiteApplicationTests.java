package com.quickbite;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class QuickbiteApplicationTests {

    @Autowired
    private EntityManager entityManager;

    @Test
    void contextLoads() {
        assertThat(entityManager).isNotNull();
    }

    @Test
    void verifyTestsUseIsolatedTestDatabase() {
        String activeDatabase = (String) entityManager
                .createNativeQuery("SELECT DATABASE()")
                .getSingleResult();

        assertThat(activeDatabase).isEqualToIgnoringCase("quickbite_test_db");
    }

    @Test
    void verifySixteenTablesAndEntityMetamodel() {
        Set<String> expectedTables = Set.of(
            "users",
            "restaurants",
            "categories",
            "food_items",
            "cart",
            "cart_items",
            "orders",
            "order_items",
            "restaurant_service_areas",
            "order_status_history",
            "favorites",
            "reviews",
            "coupons",
            "coupon_redemptions",
            "customer_addresses",
            "password_reset_tokens"
        );

        @SuppressWarnings("unchecked")
        List<String> actualTables = entityManager.createNativeQuery(
            "SELECT TABLE_NAME FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA = DATABASE()"
        ).getResultList();

        Set<String> actualTableSet = actualTables.stream()
            .map(String::toLowerCase)
            .collect(Collectors.toSet());

        assertThat(actualTableSet).containsExactlyInAnyOrderElementsOf(expectedTables);
        assertThat(entityManager.getMetamodel().getEntities()).hasSize(16);
    }

    @Test
    void verifyUniqueAndForeignKeyConstraintsExist() {
        @SuppressWarnings("unchecked")
        List<String> constraints = entityManager.createNativeQuery(
            "SELECT CONSTRAINT_NAME FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS " +
            "WHERE TABLE_SCHEMA = DATABASE() AND CONSTRAINT_TYPE IN ('UNIQUE', 'FOREIGN KEY')"
        ).getResultList();

        Set<String> constraintSet = constraints.stream()
            .map(String::toLowerCase)
            .collect(Collectors.toSet());

        assertThat(constraintSet).contains(
            "uk_users_email",
            "uk_restaurants_owner_id",
            "uk_categories_name",
            "uk_cart_user_id",
            "uk_cart_items_cart_food",
            "uk_orders_user_checkout_req",
            "uk_restaurant_service_area",
            "uk_favorites_user_restaurant",
            "uk_reviews_order_id",
            "uk_coupons_code",
            "uk_coupon_redemptions_order_id",
            "uk_coupon_redemptions_coupon_user",
            "uk_customer_addresses_user_default",
            "uk_password_reset_tokens_hash",
            "fk_restaurants_owner",
            "fk_restaurants_reviewed_by",
            "fk_food_items_restaurant",
            "fk_food_items_category",
            "fk_cart_user",
            "fk_cart_restaurant",
            "fk_cart_items_cart",
            "fk_cart_items_food_item",
            "fk_orders_user",
            "fk_orders_restaurant",
            "fk_order_items_order",
            "fk_order_items_food_item",
            "fk_service_areas_restaurant",
            "fk_order_status_history_order",
            "fk_order_status_history_user",
            "fk_favorites_user",
            "fk_favorites_restaurant",
            "fk_reviews_user",
            "fk_reviews_restaurant",
            "fk_reviews_order",
            "fk_coupon_redemptions_coupon",
            "fk_coupon_redemptions_user",
            "fk_coupon_redemptions_order",
            "fk_customer_addresses_user",
            "fk_password_reset_tokens_user"
        );
    }
}
