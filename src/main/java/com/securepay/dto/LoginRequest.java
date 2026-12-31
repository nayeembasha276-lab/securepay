package com.securepay.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.securepay.util.InputSanitizer;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class LoginRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Enter a valid email address")
    @Schema(description = "Registered account email address.",
            example = "alex@example.com",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String email;

    @NotBlank(message = "Password is required")
    @Schema(description = "Account password.", example = "ExamplePassword123",
            writeOnly = true, requiredMode = Schema.RequiredMode.REQUIRED)
    private String password;

    @JsonSetter("email")
    public void setEmail(String email) {
        this.email = InputSanitizer.sanitize(email);
    }
}