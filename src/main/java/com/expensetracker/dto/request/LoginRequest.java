package com.expensetracker.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
@Schema(description = "Giriş sorğusu")
public class LoginRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Email format is invalid")
    @Schema(example = "samir@example.com")
    private String email;

    @NotBlank(message = "Password is required")
    @Schema(example = "Password123")
    private String password;
}