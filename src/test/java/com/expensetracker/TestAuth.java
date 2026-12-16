package com.expensetracker;

import com.expensetracker.security.AuthUser;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

public final class TestAuth {

    private TestAuth() {
    }

    public static void loginAs(long userId) {
        var auth = new UsernamePasswordAuthenticationToken(
                new AuthUser(userId, "user" + userId + "@example.com"), null, List.of());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    public static void clear() {
        SecurityContextHolder.clearContext();
    }
}