
package com.quickbite.security;

import com.quickbite.config.SecurityConfig;

import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordEncoderTests {

    private final PasswordEncoder passwordEncoder =
            new SecurityConfig().passwordEncoder();

    private static final String TEST_PASSWORD =
            "QuickBiteTest123";

    @Test
    void shouldHashPasswordInsteadOfStoringPlainText() {

        String encodedPassword =
                passwordEncoder.encode(TEST_PASSWORD);

        assertThat(encodedPassword)
                .isNotEqualTo(TEST_PASSWORD)
                .hasSize(60);
    }

    @Test
    void shouldMatchCorrectPassword() {

        String encodedPassword =
                passwordEncoder.encode(TEST_PASSWORD);

        assertThat(
                passwordEncoder.matches(
                        TEST_PASSWORD,
                        encodedPassword
                )
        ).isTrue();
    }

    @Test
    void shouldRejectIncorrectPassword() {

        String encodedPassword =
                passwordEncoder.encode(TEST_PASSWORD);

        assertThat(
                passwordEncoder.matches(
                        "IncorrectPassword123",
                        encodedPassword
                )
        ).isFalse();
    }

    @Test
    void shouldGenerateDifferentHashesForSamePassword() {

        String firstHash =
                passwordEncoder.encode(TEST_PASSWORD);

        String secondHash =
                passwordEncoder.encode(TEST_PASSWORD);

        assertThat(firstHash)
                .isNotEqualTo(secondHash);

        assertThat(
                passwordEncoder.matches(
                        TEST_PASSWORD,
                        firstHash
                )
        ).isTrue();

        assertThat(
                passwordEncoder.matches(
                        TEST_PASSWORD,
                        secondHash
                )
        ).isTrue();
    }

    @Test
    void shouldUseBCryptWithConfiguredCostFactor() {

        String encodedPassword =
                passwordEncoder.encode(TEST_PASSWORD);

        assertThat(encodedPassword)
                .startsWith("$2a$10$");
    }
}
