package com.securepay.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.securepay.util.InputSanitizer;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequest {

    @NotBlank(message = "Full name is required")
    private String fullName;

    @NotBlank(message = "Email is required")
    @Email(message = "Enter a valid email address")
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must contain at least 8 characters")
    private String password;

    @JsonSetter("fullName")
    public void setFullName(String fullName) {
        this.fullName = InputSanitizer.sanitize(fullName);
    }

    @JsonSetter("email")
    public void setEmail(String email) {
        this.email = InputSanitizer.sanitize(email);
    }
}