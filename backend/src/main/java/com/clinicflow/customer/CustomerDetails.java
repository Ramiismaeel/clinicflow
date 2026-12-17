package com.clinicflow.customer;

import com.clinicflow.auth.EmailNormalizer;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** What a guest enters about themselves when booking. */
public record CustomerDetails(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @Size(max = 30) String phone) {

    /** Runs before validation: surrounding spaces are dropped, and a blank phone means none. */
    public CustomerDetails {
        name = name == null ? null : name.strip();
        email = EmailNormalizer.normalize(email);
        phone = phone == null || phone.isBlank() ? null : phone.strip();
    }
}
