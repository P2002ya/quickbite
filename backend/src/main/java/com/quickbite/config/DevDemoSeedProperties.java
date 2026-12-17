package com.quickbite.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Optional local-only properties for development demo seeding.
 * Keep values in ignored application-local.properties or environment variables; never commit passwords.
 */
@ConfigurationProperties(prefix = "quickbite.demo-seed")
public class DevDemoSeedProperties {

    private boolean enabled = false;
    private String customerEmail = "aarav.customer@demo.quickbite.local";
    private String customerPassword = "";
    private String ownerEmail = "meera.owner@demo.quickbite.local";
    private String ownerPassword = "";
    private String adminEmail = "kabir.admin@demo.quickbite.local";
    private String adminPassword = "";

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public void setCustomerEmail(String customerEmail) {
        this.customerEmail = customerEmail;
    }

    public String getCustomerPassword() {
        return customerPassword;
    }

    public void setCustomerPassword(String customerPassword) {
        this.customerPassword = customerPassword;
    }

    public String getOwnerEmail() {
        return ownerEmail;
    }

    public void setOwnerEmail(String ownerEmail) {
        this.ownerEmail = ownerEmail;
    }

    public String getOwnerPassword() {
        return ownerPassword;
    }

    public void setOwnerPassword(String ownerPassword) {
        this.ownerPassword = ownerPassword;
    }

    public String getAdminEmail() {
        return adminEmail;
    }

    public void setAdminEmail(String adminEmail) {
        this.adminEmail = adminEmail;
    }

    public String getAdminPassword() {
        return adminPassword;
    }

    public void setAdminPassword(String adminPassword) {
        this.adminPassword = adminPassword;
    }
}
