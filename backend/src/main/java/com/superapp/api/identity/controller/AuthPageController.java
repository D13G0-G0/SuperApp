package com.superapp.api.identity.controller;

import java.util.EnumSet;
import java.util.Set;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import com.superapp.api.identity.domain.Role;
import com.superapp.api.identity.dto.RegisterRequest;
import com.superapp.api.identity.service.AuthService;
import com.superapp.api.shared.exception.DuplicateResourceException;
import com.superapp.api.shared.web.WebView;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Login y registro por formulario. El registro nunca ofrece (ni acepta) el rol ADMIN. */
@WebView
@RequiredArgsConstructor
public class AuthPageController {

    private static final Set<Role> SELF_SERVICE_ROLES = EnumSet.of(Role.CUSTOMER, Role.SELLER, Role.DRIVER);

    private final AuthService authService;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository contextRepository = new HttpSessionSecurityContextRepository();

    @GetMapping("/login")
    public String login() {
        return "auth/login";
    }

    @GetMapping("/registro")
    public String registerForm(Model model) {
        model.addAttribute("registerRequest", new RegisterRequest("", "", "", Set.of(Role.CUSTOMER)));
        model.addAttribute("availableRoles", SELF_SERVICE_ROLES);
        return "auth/register";
    }

    @PostMapping("/registro")
    public String register(@Valid @ModelAttribute RegisterRequest registerRequest, BindingResult result,
                           Model model, HttpServletRequest request, HttpServletResponse response) {
        model.addAttribute("availableRoles", SELF_SERVICE_ROLES);
        if (registerRequest.roles() != null && registerRequest.roles().contains(Role.ADMIN)) {
            result.rejectValue("roles", "invalid", "No puedes registrarte como administrador");
        }
        if (result.hasErrors()) {
            return "auth/register";
        }
        try {
            authService.register(registerRequest);
        } catch (DuplicateResourceException | IllegalArgumentException ex) {
            model.addAttribute("error", ex.getMessage());
            return "auth/register";
        }

        // Inicia sesión automáticamente tras registrarse
        var authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(registerRequest.email().trim(), registerRequest.password()));
        if (request.getSession(false) != null) {
            request.changeSessionId(); // evita la fijación de sesión
        }
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        contextRepository.saveContext(context, request, response);
        return "redirect:/catalogo";
    }
}
