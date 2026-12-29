package com.quickbite.dto.checkout;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request payload for retrying a failed simulated UPI payment on an existing unpaid order.
 */
public record RetryPaymentRequest(

        @Size(max = 64, message = "Payment request ID must not exceed 64 characters")
        String paymentRequestId,

        @Pattern(
                regexp = "^(|SUCCESS|FAILURE)$",
                message = "Simulation outcome must be SUCCESS or FAILURE"
        )
        String simulateOutcome
) {
    public RetryPaymentRequest(String simulateOutcome) {
        this(null, simulateOutcome);
    }
}
