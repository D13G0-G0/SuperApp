package com.superapp.api.shared.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import com.superapp.api.shared.exception.UnauthorizedException;

@Component public class SessionCurrentUser implements CurrentUser {
    @Override public Long id() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof SessionUser user) return user.id();
        throw new UnauthorizedException("Debes iniciar sesión");
    }
}
