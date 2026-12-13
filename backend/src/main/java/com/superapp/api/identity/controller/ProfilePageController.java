package com.superapp.api.identity.controller;

import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.superapp.api.identity.dto.ShippingAddressRequest;
import com.superapp.api.identity.dto.UserResponse;
import com.superapp.api.identity.service.UserService;
import com.superapp.api.shared.security.CurrentUser;
import com.superapp.api.shared.web.WebView;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Perfil de cualquier usuario con sesión: sus datos, sus roles y la dirección de envío.
 * Sin dirección no se pueden pedir domicilios, así que aquí la agrega (caso de felipe en los datos demo).
 */
@WebView
@RequiredArgsConstructor
@RequestMapping("/perfil")
public class ProfilePageController {

    private static final String VIEW = "identity/profile";

    private final UserService users;
    private final CurrentUser currentUser;

    @GetMapping
    public String profile(Model model) {
        UserResponse me = users.getUser(currentUser.id());
        model.addAttribute("address", new ShippingAddressRequest(
                me.addressLine(), me.city(), me.state(), me.postalCode(), me.country()));
        return show(me, model);
    }

    @PostMapping
    public String saveAddress(@Valid @ModelAttribute("address") ShippingAddressRequest address, BindingResult result,
                              Model model, RedirectAttributes redirect) {
        // Dirección y ciudad son las que usa el domicilio para calcular la ruta
        if (isBlank(address.addressLine())) {
            result.rejectValue("addressLine", "required", "Escribe la dirección");
        }
        if (isBlank(address.city())) {
            result.rejectValue("city", "required", "Escribe la ciudad");
        }
        if (result.hasErrors()) {
            return show(users.getUser(currentUser.id()), model);
        }
        users.updateShippingAddress(currentUser.id(), new ShippingAddressRequest(
                address.addressLine().strip(), address.city().strip(), strip(address.state()),
                strip(address.postalCode()), strip(address.country())));
        redirect.addFlashAttribute("success", "Guardamos tu dirección de envío.");
        return "redirect:/perfil";
    }

    private String show(UserResponse me, Model model) {
        model.addAttribute("me", me);
        return VIEW;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static String strip(String value) {
        return value == null ? "" : value.strip();
    }
}
