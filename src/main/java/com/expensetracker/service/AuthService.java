package com.expensetracker.service;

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
import com.expensetracker.util.SecurityUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final UserMapper userMapper;

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalize(request.getEmail());

        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyExistsException();
        }

        User user = User.builder()
                .fullName(request.getFullName().trim())
                .email(email)
                .password(passwordEncoder.encode(request.getPassword()))
                .build();

        try {
            user = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException ex) {
            // eyni anda iki qeydiyyat: DB unique constraint tutdu
            throw new EmailAlreadyExistsException();
        }

        log.info("User registered, id={}", user.getId());
        return buildAuthResponse(user);
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        // email və ya parol səhv olsa eyni mesaj: hansının yanlış olduğunu açıqlamırıq
        User user = userRepository.findByEmail(normalize(request.getEmail()))
                .filter(u -> passwordEncoder.matches(request.getPassword(), u.getPassword()))
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        log.info("User logged in, id={}", user.getId());
        return buildAuthResponse(user);
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public AuthResponse refresh(RefreshTokenRequest request) {
        User user = refreshTokenService.verifyAndRevoke(request.getRefreshToken());
        return buildAuthResponse(user);
    }

    @Transactional
    public void logout(RefreshTokenRequest request) {
        refreshTokenService.revoke(request.getRefreshToken());
    }

    @Transactional(readOnly = true)
    public UserResponse getCurrentUser() {
        User user = userRepository.findById(SecurityUtils.getCurrentUserId())
                .orElseThrow(() -> new UnauthorizedException("User no longer exists"));
        return userMapper.toResponse(user);
    }

    private AuthResponse buildAuthResponse(User user) {
        return new AuthResponse(
                jwtService.generateAccessToken(user),
                refreshTokenService.create(user),
                "Bearer",
                jwtService.getAccessExpirationSeconds(),
                userMapper.toResponse(user));
    }

    private String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}