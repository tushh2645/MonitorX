package com.monitorx.backend.service;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;

@Service
public class CurrentUserService {

    public Long getCurrentUserId() {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (!(authentication instanceof JwtAuthenticationToken jwtAuth)
                || !authentication.isAuthenticated()) {

            throw new IllegalStateException(
                    "Authenticated user information not available.");
        }

        String userId = jwtAuth.getToken().getSubject();

        try {
            Long id = Long.parseLong(userId);

            if (id <= 0) {
                throw new IllegalStateException(
                        "Invalid authenticated user ID.");
            }

            return id;

        } catch (NumberFormatException | NullPointerException exception) {
            throw new IllegalStateException(
                    "Invalid authenticated user information.");
        }
    }
}