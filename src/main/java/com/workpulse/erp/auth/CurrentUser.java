package com.workpulse.erp.auth;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Small helper so service classes (like stock movement audit ledgers or scheduled jobs)
 * can record who triggered an action without coupling domain code to servlet requests.
 */
public final class CurrentUser {

    private CurrentUser() {
    }

    public static String email() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return "system";
        }
        String name = authentication.getName();
        if (name == null || name.isBlank() || "anonymousUser".equalsIgnoreCase(name)) {
            return "system";
        }
        return name;
    }
}
