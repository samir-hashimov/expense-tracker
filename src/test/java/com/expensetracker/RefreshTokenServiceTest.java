package com.expensetracker;

import com.expensetracker.dao.entity.RefreshToken;
import com.expensetracker.dao.entity.User;
import com.expensetracker.dao.repository.RefreshTokenRepository;
import com.expensetracker.exception.UnauthorizedException;
import com.expensetracker.service.RefreshTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock private RefreshTokenRepository repository;

    @InjectMocks private RefreshTokenService service;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(service, "refreshExpirationMs", 60_000L);
    }

    @Test
    void create_storesOnlyTheHash_notTheRawToken() {
        User user = User.builder().id(1L).build();

        String rawToken = service.create(user);

        ArgumentCaptor<RefreshToken> captor = ArgumentCaptor.forClass(RefreshToken.class);
        verify(repository).save(captor.capture());
        RefreshToken saved = captor.getValue();

        assertNotEquals(rawToken, saved.getToken());
        assertEquals(64, saved.getToken().length());   // SHA-256 hex
        assertSame(user, saved.getUser());
        assertFalse(saved.isRevoked());
        assertTrue(saved.getExpiryDate().isAfter(LocalDateTime.now()));
    }

    @Test
    void verifyAndRevoke_withUnknownToken_throwsUnauthorized() {
        when(repository.findByToken(anyString())).thenReturn(Optional.empty());

        assertThrows(UnauthorizedException.class, () -> service.verifyAndRevoke("unknown"));
    }

    @Test
    void verifyAndRevoke_withValidToken_revokesItAndReturnsOwner() {
        User user = User.builder().id(1L).build();
        RefreshToken token = RefreshToken.builder()
                .user(user).revoked(false).expiryDate(LocalDateTime.now().plusDays(1)).build();
        when(repository.findByToken(anyString())).thenReturn(Optional.of(token));

        User result = service.verifyAndRevoke("valid");

        assertSame(user, result);
        assertTrue(token.isRevoked());
    }

    @Test
    void verifyAndRevoke_withExpiredToken_throwsAndDoesNotRevokeSessions() {
        RefreshToken token = RefreshToken.builder()
                .user(User.builder().id(1L).build())
                .revoked(false).expiryDate(LocalDateTime.now().minusMinutes(1)).build();
        when(repository.findByToken(anyString())).thenReturn(Optional.of(token));

        assertThrows(UnauthorizedException.class, () -> service.verifyAndRevoke("expired"));

        assertFalse(token.isRevoked());
        verify(repository, never()).revokeAllByUserId(any());
    }

    @Test
    void verifyAndRevoke_withReusedToken_revokesAllUserSessions() {
        RefreshToken token = RefreshToken.builder()
                .user(User.builder().id(5L).build())
                .revoked(true).expiryDate(LocalDateTime.now().plusDays(1)).build();
        when(repository.findByToken(anyString())).thenReturn(Optional.of(token));

        assertThrows(UnauthorizedException.class, () -> service.verifyAndRevoke("reused"));

        verify(repository).revokeAllByUserId(5L);
    }
}