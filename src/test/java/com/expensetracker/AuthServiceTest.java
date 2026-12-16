package com.expensetracker;

import com.expensetracker.dao.entity.User;
import com.expensetracker.dao.repository.UserRepository;
import com.expensetracker.dto.request.LoginRequest;
import com.expensetracker.dto.request.RefreshTokenRequest;
import com.expensetracker.dto.request.RegisterRequest;
import com.expensetracker.dto.response.AuthResponse;
import com.expensetracker.dto.response.UserResponse;
import com.expensetracker.exception.EmailAlreadyExistsException;
import com.expensetracker.exception.UnauthorizedException;
import com.expensetracker.mapper.UserMapper;
import com.expensetracker.security.JwtService;
import com.expensetracker.service.AuthService;
import com.expensetracker.service.RefreshTokenService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtService jwtService;
    @Mock private RefreshTokenService refreshTokenService;
    @Mock private UserMapper userMapper;

    @InjectMocks private AuthService authService;

    private RegisterRequest registerRequest(String email) {
        RegisterRequest request = new RegisterRequest();
        request.setFullName("  Samir Hashimov ");
        request.setEmail(email);
        request.setPassword("Password123");
        return request;
    }

    private LoginRequest loginRequest(String email, String password) {
        LoginRequest request = new LoginRequest();
        request.setEmail(email);
        request.setPassword(password);
        return request;
    }

    private User existingUser() {
        return User.builder().id(1L).fullName("Samir Hashimov")
                .email("samir@example.com").password("hashed").build();
    }

    private void stubTokenIssuing() {
        when(jwtService.generateAccessToken(any(User.class))).thenReturn("access-token");
        when(refreshTokenService.create(any(User.class))).thenReturn("refresh-token");
        when(jwtService.getAccessExpirationSeconds()).thenReturn(900L);
        when(userMapper.toResponse(any(User.class)))
                .thenReturn(new UserResponse(1L, "Samir Hashimov", "samir@example.com", null));
    }

    @Test
    void register_normalizesEmail_hashesPassword_andReturnsTokens() {
        when(userRepository.existsByEmail("samir@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password123")).thenReturn("hashed");
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId(1L);
            return u;
        });
        stubTokenIssuing();

        AuthResponse response = authService.register(registerRequest("  SAMIR@Example.com "));

        assertEquals("access-token", response.accessToken());
        assertEquals("refresh-token", response.refreshToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals(900L, response.expiresIn());

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).saveAndFlush(captor.capture());
        assertEquals("samir@example.com", captor.getValue().getEmail());
        assertEquals("hashed", captor.getValue().getPassword());
        assertEquals("Samir Hashimov", captor.getValue().getFullName());
    }

    @Test
    void register_withExistingEmail_throwsConflict() {
        when(userRepository.existsByEmail("samir@example.com")).thenReturn(true);

        assertThrows(EmailAlreadyExistsException.class,
                () -> authService.register(registerRequest("samir@example.com")));

        verify(userRepository, never()).saveAndFlush(any(User.class));
    }

    @Test
    void register_whenDatabaseRejectsDuplicate_throwsConflict() {
        when(userRepository.existsByEmail("samir@example.com")).thenReturn(false);
        when(passwordEncoder.encode("Password123")).thenReturn("hashed");
        when(userRepository.saveAndFlush(any(User.class)))
                .thenThrow(new DataIntegrityViolationException("uk_users_email"));

        assertThrows(EmailAlreadyExistsException.class,
                () -> authService.register(registerRequest("samir@example.com")));
    }

    @Test
    void login_withCorrectCredentials_returnsTokens() {
        when(userRepository.findByEmail("samir@example.com")).thenReturn(Optional.of(existingUser()));
        when(passwordEncoder.matches("Password123", "hashed")).thenReturn(true);
        stubTokenIssuing();

        AuthResponse response = authService.login(loginRequest("Samir@Example.com", "Password123"));

        assertEquals("access-token", response.accessToken());
        assertEquals("refresh-token", response.refreshToken());
    }

    @Test
    void login_withWrongPassword_throwsUnauthorized() {
        when(userRepository.findByEmail("samir@example.com")).thenReturn(Optional.of(existingUser()));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        UnauthorizedException ex = assertThrows(UnauthorizedException.class,
                () -> authService.login(loginRequest("samir@example.com", "wrong")));

        assertEquals("Invalid email or password", ex.getMessage());
        verifyNoInteractions(jwtService, refreshTokenService);
    }

    @Test
    void login_withUnknownEmail_returnsSameMessageAsWrongPassword() {
        when(userRepository.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        UnauthorizedException ex = assertThrows(UnauthorizedException.class,
                () -> authService.login(loginRequest("nobody@example.com", "Password123")));

        assertEquals("Invalid email or password", ex.getMessage());
    }

    @Test
    void refresh_issuesNewTokenPair() {
        when(refreshTokenService.verifyAndRevoke("old-refresh")).thenReturn(existingUser());
        stubTokenIssuing();

        RefreshTokenRequest request = new RefreshTokenRequest();
        request.setRefreshToken("old-refresh");

        AuthResponse response = authService.refresh(request);

        assertEquals("access-token", response.accessToken());
        assertEquals("refresh-token", response.refreshToken());
    }
}