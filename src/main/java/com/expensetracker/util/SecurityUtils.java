package com.expensetracker.util;

import com.expensetracker.exception.UnauthorizedException;
import com.expensetracker.security.AuthUser;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static AuthUser getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AuthUser user)) {
            throw new UnauthorizedException("Authentication required");
        }
        return user;
    }

    public static Long getCurrentUserId() {
        return getCurrentUser().id();
    }
}