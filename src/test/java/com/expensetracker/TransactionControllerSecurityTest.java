package com.expensetracker;

import com.expensetracker.config.SecurityConfig;
import com.expensetracker.controller.TransactionController;
import com.expensetracker.dao.entity.User;
import com.expensetracker.ratelimit.RateLimiterService;
import com.expensetracker.security.JwtService;
import com.expensetracker.security.RestAuthenticationEntryPoint;
import com.expensetracker.service.TransactionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TransactionController.class)
@Import({SecurityConfig.class, JwtService.class, RestAuthenticationEntryPoint.class, RateLimiterService.class})
@TestPropertySource(properties = {
        "app.jwt.secret",
        "app.jwt.access-token-expiration-ms"
})
class TransactionControllerSecurityTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;

    @MockitoBean private TransactionService transactionService;

    private String validToken() {
        return "Bearer " + jwtService.generateAccessToken(
                User.builder().id(1L).email("samir@example.com").build());
    }

    @Test
    void request_withoutToken_returns401Json() throws Exception {
        mockMvc.perform(get("/api/transactions"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void request_withGarbageToken_returns401() throws Exception {
        mockMvc.perform(get("/api/transactions").header("Authorization", "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void request_withValidToken_returns200() throws Exception {
        when(transactionService.getAll(any(), any(), any(), any())).thenReturn(List.of());

        mockMvc.perform(get("/api/transactions").header("Authorization", validToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    void createWithEmptyBody_returns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/transactions")
                        .header("Authorization", validToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.data.type").exists())
                .andExpect(jsonPath("$.data.amount").exists());
    }

    @Test
    void createWithUnknownEnumValue_returns400() throws Exception {
        mockMvc.perform(post("/api/transactions")
                        .header("Authorization", validToken())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"type\":\"WRONG\",\"category\":\"FOOD\",\"amount\":10,\"date\":\"2026-01-01\"}"))
                .andExpect(status().isBadRequest());
    }
}