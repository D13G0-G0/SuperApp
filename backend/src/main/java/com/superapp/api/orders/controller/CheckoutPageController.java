package com.superapp.api.orders.controller;

import java.math.BigDecimal;
import java.util.Locale;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.superapp.api.orders.domain.ListingUnavailableException;
import com.superapp.api.orders.dto.CartResponse;
import com.superapp.api.orders.dto.CheckoutResponse;
import com.superapp.api.orders.service.CartService;
import com.superapp.api.orders.service.CheckoutService;
import com.superapp.api.shared.security.CurrentUser;
import com.superapp.api.shared.web.WebView;
import com.superapp.api.wallet.domain.InsufficientBalanceException;

import lombok.RequiredArgsConstructor;

/**
 * Pantalla de pago: resumen del carrito + saldo de la billetera y confirmación.
 * Los dos errores esperados se muestran sin perder al usuario:
 * saldo insuficiente (se queda en la pantalla de pago) y publicación ya vendida (vuelve al carrito).
 */
@WebView
@RequiredArgsConstructor
@RequestMapping("/pago")
public class CheckoutPageController {

    private static final Locale PESOS = Locale.forLanguageTag("es-CO");

    private final CartService cartService;
    private final CheckoutService checkoutService;
    private final CurrentUser currentUser;

    @GetMapping
    public String summary(Model model, RedirectAttributes redirect) {
        CartResponse cart = cartService.view(currentUser.id());
        if (cart.items().isEmpty()) {
            redirect.addFlashAttribute("error", "Tu carrito está vacío.");
            return "redirect:/carrito";
        }
        model.addAttribute("cart", cart);
        return "orders/checkout";
    }

    @PostMapping
    public String pay(Model model, RedirectAttributes redirect) {
        Long userId = currentUser.id();
        try {
            CheckoutResponse result = checkoutService.checkout(userId);
            redirect.addFlashAttribute("success", "¡Compra realizada! Pagaste $" + pesos(result.charged())
                    + ". Te quedan $" + pesos(result.balance()) + " en tu billetera.");
            return "redirect:/compras";
        } catch (InsufficientBalanceException ex) {
            // La transacción se deshizo: no se cobró nada y el carrito sigue igual.
            model.addAttribute("error", "No te alcanza el saldo: tienes $" + pesos(ex.getBalance())
                    + " y necesitas $" + pesos(ex.getRequested()) + ". Recarga tu billetera y vuelve a intentarlo.");
            model.addAttribute("cart", cartService.view(userId));
            return "orders/checkout";
        } catch (ListingUnavailableException ex) {
            // Alguien se la ganó: ya salió del carrito y no se cobró nada.
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/carrito";
        } catch (IllegalArgumentException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
            return "redirect:/carrito";
        }
    }

    private static String pesos(BigDecimal amount) {
        return String.format(PESOS, "%,.0f", amount);
    }
}
