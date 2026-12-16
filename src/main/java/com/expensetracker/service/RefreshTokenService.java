package com.expensetracker.service;

import com.expensetracker.dao.entity.RefreshToken;
import com.expensetracker.dao.entity.User;
import com.expensetracker.dao.repository.RefreshTokenRepository;
import com.expensetracker.exception.UnauthorizedException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshTokenService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final RefreshTokenRepository repository;

    @Value("${app.jwt.refresh-token-expiration-ms}")
    private long refreshExpirationMs;

    /** Yeni token yaradır. İstifadəçiyə xam token qaytarılır, DB-də yalnız hash-i qalır. */
    @Transactional
    public String create(User user) {
        byte[] bytes = new byte[48];
        RANDOM.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        repository.save(RefreshToken.builder()
                .token(hash(rawToken))
                .user(user)
                .expiryDate(LocalDateTime.now().plus(Duration.ofMillis(refreshExpirationMs)))
                .build());

        return rawToken;
    }

    /** Tokeni yoxlayır, ləğv edir (rotation) və sahibini qaytarır. */
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public User verifyAndRevoke(String rawToken) {
        RefreshToken token = repository.findByToken(hash(rawToken))
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        if (token.isRevoked()) {
            // Ləğv olunmuş token yenidən istifadə olunub: şübhəli hal, bütün sessiyaları bağla
            log.warn("Revoked refresh token reuse detected, userId={}", token.getUser().getId());
            repository.revokeAllByUserId(token.getUser().getId());
            throw new UnauthorizedException("Refresh token has been revoked");
        }

        if (token.getExpiryDate().isBefore(LocalDateTime.now())) {
            throw new UnauthorizedException("Refresh token has expired");
        }

        token.setRevoked(true);
        return token.getUser();
    }

    @Transactional
    public void revoke(String rawToken) {
        repository.findByToken(hash(rawToken)).ifPresent(t -> t.setRevoked(true));
    }

    private String hash(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(rawToken.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}