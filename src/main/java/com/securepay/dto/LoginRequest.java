package com.securepay.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.securepay.util.InputSanitizer;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Enter a valid email address")
    private String email;

    @NotBlank(message = "Password is required")
    private String password;

    @JsonSetter("email")
    public void setEmail(String email) {
        this.email = InputSanitizer.sanitize(email);
    }
}