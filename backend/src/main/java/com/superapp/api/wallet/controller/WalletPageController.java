package com.superapp.api.wallet.controller;

import java.time.YearMonth;
import java.util.Locale;
import java.util.Map;

import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.superapp.api.shared.security.CurrentUser;
import com.superapp.api.shared.web.WebView;
import com.superapp.api.wallet.dto.TopUpRequest;
import com.superapp.api.wallet.dto.TopUpResponse;
import com.superapp.api.wallet.payment.PaymentMethod;
import com.superapp.api.wallet.service.WalletService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Billetera: saldo y movimientos, recarga simulada y resumen mensual.
 * Pueden entrar CUSTOMER y SELLER (un vendedor puro recibe dinero por sus ventas), ver SecurityConfig.
 */
@WebView
@RequiredArgsConstructor
@RequestMapping("/billetera")
public class WalletPageController {

    private static final Locale PESOS = Locale.forLanguageTag("es-CO");
    private static final String TOP_UP_VIEW = "wallet/top-up";

    private static final Map<PaymentMethod, String> METHOD_LABELS = Map.of(
            PaymentMethod.STRIPE, "Tarjeta (Stripe)",
            PaymentMethod.PAYPAL, "PayPal",
            PaymentMethod.CRYPTO, "Criptomonedas");

    private final WalletService walletService;
    private final CurrentUser currentUser;

    @GetMapping
    public String wallet(Model model) {
        model.addAttribute("wallet", walletService.view(currentUser.id()));
        return "wallet/index";
    }

    @GetMapping("/recargar")
    public String topUpForm(Model model) {
        model.addAttribute("topUpRequest", new TopUpRequest(null, null));
        addMethods(model);
        return TOP_UP_VIEW;
    }

    @PostMapping("/recargar")
    public String topUp(@Valid @ModelAttribute TopUpRequest topUpRequest, BindingResult result,
                        Model model, RedirectAttributes redirect) {
        addMethods(model);
        if (result.hasErrors()) {
            return TOP_UP_VIEW;
        }
        TopUpResponse response;
        try {
            response = walletService.topUp(currentUser.id(), topUpRequest);
        } catch (IllegalArgumentException ex) {
            // Monto sobre el tope o pago rechazado: se muestra el mensaje sin perder lo escrito
            model.addAttribute("error", ex.getMessage());
            return TOP_UP_VIEW;
        }
        redirect.addFlashAttribute("success", "Recarga lista: tu saldo ahora es $"
                + String.format(PESOS, "%,.0f", response.balance()) + ". " + response.message());
        return "redirect:/billetera";
    }

    /** Resumen de un mes. ?mes=2026-12 (sin parámetro: el mes actual). */
    @GetMapping("/resumen")
    public String monthly(@RequestParam(name = "mes", required = false) YearMonth month, Model model) {
        YearMonth shown = month == null ? YearMonth.now() : month;
        model.addAttribute("statement", walletService.monthly(currentUser.id(), shown));
        model.addAttribute("monthValue", shown.toString());
        model.addAttribute("previousMonth", shown.minusMonths(1).toString());
        model.addAttribute("nextMonth", shown.plusMonths(1).toString());
        return "wallet/monthly";
    }

    private void addMethods(Model model) {
        model.addAttribute("methods", PaymentMethod.values());
        model.addAttribute("methodLabels", METHOD_LABELS);
    }
}
