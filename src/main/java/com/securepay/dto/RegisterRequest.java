package com.securepay.dto;

import com.fasterxml.jackson.annotation.JsonSetter;
import com.securepay.util.InputSanitizer;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
public class RegisterRequest {

    @NotBlank(message = "Full name is required")
    @Schema(description = "Name displayed on the SecurePay account.",
            example = "Alex Morgan", requiredMode = Schema.RequiredMode.REQUIRED)
    private String fullName;

    @NotBlank(message = "Email is required")
    @Email(message = "Enter a valid email address")
    @Schema(description = "Unique account email address.",
            example = "alex@example.com",
            requiredMode = Schema.RequiredMode.REQUIRED)
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 8, message = "Password must contain at least 8 characters")
    @Schema(description = "Account password; at least eight characters.",
            example = "ExamplePassword123", writeOnly = true,
            minLength = 8, requiredMode = Schema.RequiredMode.REQUIRED)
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