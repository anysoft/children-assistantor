package com.familygrowth.system.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ContactRequest(
        @Size(max = 32) @Pattern(regexp = "^$|^[+]?[0-9][0-9 -]{4,29}[0-9]$") String phone,
        @Size(max = 128) @Email String email) {
    public ContactRequest {
        phone = phone == null ? null : phone.strip();
        email = email == null ? null : email.strip();
    }
}
