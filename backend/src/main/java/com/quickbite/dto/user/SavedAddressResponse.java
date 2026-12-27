package com.quickbite.dto.user;

import com.quickbite.entity.AddressLabel;

/**
 * Customer saved address response used for location selection and profile views.
 */
public record SavedAddressResponse(
        Long id,
        AddressLabel label,
        String recipientName,
        String phone,
        String addressLine,
        String landmark,
        String city,
        String pinCode,
        boolean defaultAddress,
        boolean deliveryComplete
) {
}
