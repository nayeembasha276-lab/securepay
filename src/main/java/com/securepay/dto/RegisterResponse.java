package com.securepay.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

@Data
@Builder
@Schema(description = "Newly created SecurePay account.")
public class RegisterResponse {

    @Schema(description = "Unique account ID.", example = "7")
    private Long id;
    @Schema(description = "Account holder's display name.",
            example = "Alex Morgan")
    private String fullName;
    @Schema(description = "Account email address.",
            example = "alex@example.com")
    private String email;
    @Schema(description = "Registration result.", example = "User registered successfully")
    private String message;
}