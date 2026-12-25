package com.quickbite.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.regex.Pattern;

/**
 * Customer saved delivery address with label, serviceability PIN, and default selection.
 * Migrated legacy records missing a PIN are marked deliveryComplete = false until updated.
 */
@Entity
@Table(name = "customer_addresses")
public class CustomerAddress {

    private static final Pattern VALID_PIN_PATTERN = Pattern.compile("^[1-9][0-9]{5}$");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "label", nullable = false, length = 20)
    private AddressLabel label = AddressLabel.HOME;

    @Column(name = "recipient_name", nullable = false, length = 100)
    private String recipientName;

    @Column(name = "phone", nullable = false, length = 20)
    private String phone;

    @Column(name = "address_line", nullable = false, length = 500)
    private String addressLine;

    @Column(name = "landmark", length = 150)
    private String landmark;

    @Column(name = "city", length = 100)
    private String city;

    @Column(name = "pin_code", length = 10)
    private String pinCode;

    @Column(name = "is_default", nullable = false)
    private Boolean defaultAddress = false;

    @Column(name = "is_delivery_complete", nullable = false)
    private Boolean deliveryComplete = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    public CustomerAddress() {
    }

    public CustomerAddress(
            User user,
            AddressLabel label,
            String recipientName,
            String phone,
            String addressLine,
            String pinCode,
            boolean defaultAddress) {
        this.user = user;
        this.label = label != null ? label : AddressLabel.HOME;
        this.recipientName = recipientName;
        this.phone = phone;
        this.addressLine = addressLine;
        this.pinCode = pinCode;
        this.defaultAddress = defaultAddress;
        this.deliveryComplete = pinCode != null && VALID_PIN_PATTERN.matcher(pinCode).matches();
    }

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        this.createdAt = now;
        this.updatedAt = now;
        if (this.label == null) {
            this.label = AddressLabel.HOME;
        }
        if (this.defaultAddress == null) {
            this.defaultAddress = false;
        }
        if (this.deliveryComplete == null) {
            this.deliveryComplete = this.pinCode != null && VALID_PIN_PATTERN.matcher(this.pinCode).matches();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public AddressLabel getLabel() {
        return label;
    }

    public void setLabel(AddressLabel label) {
        this.label = label;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public void setRecipientName(String recipientName) {
        this.recipientName = recipientName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAddressLine() {
        return addressLine;
    }

    public void setAddressLine(String addressLine) {
        this.addressLine = addressLine;
    }

    public String getLandmark() {
        return landmark;
    }

    public void setLandmark(String landmark) {
        this.landmark = landmark;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getPinCode() {
        return pinCode;
    }

    public void setPinCode(String pinCode) {
        this.pinCode = pinCode;
    }

    public Boolean getDefaultAddress() {
        return defaultAddress;
    }

    public void setDefaultAddress(Boolean defaultAddress) {
        this.defaultAddress = defaultAddress;
    }

    public Boolean getDeliveryComplete() {
        return deliveryComplete;
    }

    public void setDeliveryComplete(Boolean deliveryComplete) {
        this.deliveryComplete = deliveryComplete;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
