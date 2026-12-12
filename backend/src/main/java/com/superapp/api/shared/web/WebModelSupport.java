package com.superapp.api.shared.web;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import com.superapp.api.shared.security.SessionUser;

/**
 * Datos de la sesión que el layout necesita para armar la navegación.
 * Se agregan solos al modelo de TODAS las páginas (ver {@link WebModelInterceptor}):
 * authenticated, roles, isCustomer, isSeller, isDriver, isAdmin y currentUserId.
 */
public final class WebModelSupport {

    private WebModelSupport() {
    }

    public static Map<String, Object> attributes() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean authenticated = auth != null && auth.isAuthenticated()
                && !(auth instanceof AnonymousAuthenticationToken);
        Set<String> roles = authenticated
                ? auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).collect(Collectors.toSet())
                : Set.of();

        Map<String, Object> attributes = new HashMap<>();
        attributes.put("authenticated", authenticated);
        attributes.put("roles", roles);
        attributes.put("isCustomer", roles.contains("ROLE_CUSTOMER"));
        attributes.put("isSeller", roles.contains("ROLE_SELLER"));
        attributes.put("isDriver", roles.contains("ROLE_DRIVER"));
        attributes.put("isAdmin", roles.contains("ROLE_ADMIN"));
        attributes.put("currentUserId",
                authenticated && auth.getPrincipal() instanceof SessionUser user ? user.id() : null);
        return attributes;
    }
}
