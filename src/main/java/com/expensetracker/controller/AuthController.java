package com.expensetracker.controller;

import com.expensetracker.dto.request.LoginRequest;
import com.expensetracker.dto.request.RefreshTokenRequest;
import com.expensetracker.dto.request.RegisterRequest;
import com.expensetracker.dto.response.ApiResult;
import com.expensetracker.dto.response.AuthResponse;
import com.expensetracker.dto.response.UserResponse;
import com.expensetracker.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
@Tag(name = "Auth", description = "Qeydiyyat, giriş və token idarəsi")
public class AuthController {

    private final AuthService service;

    @PostMapping("/register")
    @Operation(summary = "Qeydiyyat", description = "Yeni istifadəçi yaradır və token cütü qaytarır")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Qeydiyyat uğurlu"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation xətası"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Email artıq mövcuddur")
    })
    public ResponseEntity<ApiResult<AuthResponse>> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResult.success("Registered successfully", service.register(request)));
    }

    @PostMapping("/login")
    @Operation(summary = "Giriş", description = "Email və parol ilə giriş, access və refresh token qaytarır")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Giriş uğurlu"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Validation xətası"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Email və ya parol yanlışdır")
    })
    public ResponseEntity<ApiResult<AuthResponse>> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(ApiResult.success("Logged in successfully", service.login(request)));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Tokeni yenilə",
            description = "Refresh token ilə yeni token cütü alır. Köhnə refresh token ləğv olunur.")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Yeniləndi"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Refresh token yanlış, bitmiş və ya ləğv olunub")
    })
    public ResponseEntity<ApiResult<AuthResponse>> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return ResponseEntity.ok(ApiResult.success("Token refreshed successfully", service.refresh(request)));
    }

    @PostMapping("/logout")
    @Operation(summary = "Çıxış", description = "Verilən refresh token-i ləğv edir")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Çıxış edildi")
    })
    public ResponseEntity<ApiResult<Void>> logout(@Valid @RequestBody RefreshTokenRequest request) {
        service.logout(request);
        return ResponseEntity.ok(ApiResult.success("Logged out successfully"));
    }

    @GetMapping("/me")
    @Operation(summary = "Cari istifadəçi", description = "Access token sahibinin məlumatları")
    @ApiResponses({
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Uğurlu"),
            @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "401", description = "Token yoxdur və ya yanlışdır")
    })
    public ResponseEntity<ApiResult<UserResponse>> me() {
        return ResponseEntity.ok(ApiResult.success("Current user fetched successfully", service.getCurrentUser()));
    }
}