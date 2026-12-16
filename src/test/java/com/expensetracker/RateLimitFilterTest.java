package com.expensetracker;

import com.expensetracker.config.SecurityConfig;
import com.expensetracker.controller.AuthController;
import com.expensetracker.controller.TransactionController;
import com.expensetracker.dao.entity.User;
import com.expensetracker.ratelimit.RateLimiterService;
import com.expensetracker.security.JwtService;
import com.expensetracker.security.RestAuthenticationEntryPoint;
import com.expensetracker.service.AuthService;
import com.expensetracker.service.TransactionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = {TransactionController.class, AuthController.class})
@Import({SecurityConfig.class, JwtService.class, RestAuthenticationEntryPoint.class, RateLimiterService.class})
@TestPropertySource(properties = {
        "app.jwt.secret=test-secret-key-at-least-32-characters-long!!",
        "app.jwt.access-token-expiration-ms=60000",
        "app.rate-limit.api.capacity=3",
        "app.rate-limit.auth.capacity=2"
})
class RateLimitFilterTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private TransactionService transactionService;
    @MockitoBean
    private AuthService authService;

    // Spring context testlər arasında paylaşılır, ona görə hər testdə ayrı istifadəçi ID-si işlədilir
    private String bearer(long userId) {
        return "Bearer " + jwtService.generateAccessToken(
                User.builder().id(userId).email("user" + userId + "@example.com").build());
    }

    @Test
    void apiCallsOverTheLimit_return429WithRetryAfter() throws Exception {
        String token = bearer(101);

        for (int i = 0; i < 3; i++) {
            mockMvc.perform(get("/api/transactions").header("Authorization", token))
                    .andExpect(status().isOk())
                    .andExpect(header().string("X-RateLimit-Limit", "3"));
        }

        mockMvc.perform(get("/api/transactions").header("Authorization", token))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(header().string("X-RateLimit-Remaining", "0"))
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void limitIsTrackedPerUser() throws Exception {
        String heavyUser = bearer(201);
        String otherUser = bearer(202);

        for (int i = 0; i < 3; i++) {
            mockMvc.perform(get("/api/transactions").header("Authorization", heavyUser))
                    .andExpect(status().isOk());
        }
        mockMvc.perform(get("/api/transactions").header("Authorization", heavyUser))
                .andExpect(status().isTooManyRequests());

        mockMvc.perform(get("/api/transactions").header("Authorization", otherUser))
                .andExpect(status().isOk());
    }

    @Test
    void authEndpoints_areLimitedByIp() throws Exception {
        String body = "{\"email\":\"a@example.com\",\"password\":\"x\"}";

        for (int i = 0; i < 2; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isOk());
        }

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"));
    }
}