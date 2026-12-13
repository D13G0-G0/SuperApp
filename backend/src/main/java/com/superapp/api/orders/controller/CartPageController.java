package com.superapp.api.orders.controller;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.superapp.api.orders.service.CartService;
import com.superapp.api.shared.security.CurrentUser;
import com.superapp.api.shared.web.WebView;

import lombok.RequiredArgsConstructor;

/** Vistas del carrito del comprador (rol CUSTOMER, ver SecurityConfig: /carrito/**). */
@WebView
@RequiredArgsConstructor
@RequestMapping("/carrito")
public class CartPageController {

    private final CartService cartService;
    private final CurrentUser currentUser;

    @GetMapping
    public String cart(Model model) {
        model.addAttribute("cart", cartService.view(currentUser.id()));
        return "orders/cart";
    }

    @PostMapping("/agregar/{listingId}")
    public String add(@PathVariable Long listingId, RedirectAttributes redirect) {
        try {
            cartService.add(currentUser.id(), listingId);
        } catch (IllegalArgumentException ex) {
            // Publicación propia o que ya no está disponible: se vuelve al detalle con el mensaje
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/catalogo/" + listingId;
        }
        redirect.addFlashAttribute("success", "Agregamos el producto a tu carrito.");
        return "redirect:/carrito";
    }

    @PostMapping("/quitar/{listingId}")
    public String remove(@PathVariable Long listingId, RedirectAttributes redirect) {
        cartService.remove(currentUser.id(), listingId);
        redirect.addFlashAttribute("success", "Quitamos el producto de tu carrito.");
        return "redirect:/carrito";
    }
}
