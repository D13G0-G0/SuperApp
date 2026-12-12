package com.superapp.api.logistics.web;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Optional;

import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.superapp.api.logistics.domain.DeliveryStatus;
import com.superapp.api.logistics.domain.RouteFee;
import com.superapp.api.logistics.dto.DeliveryResponse;
import com.superapp.api.logistics.dto.DeliveryStatusRequest;
import com.superapp.api.logistics.service.DeliveryService;
import com.superapp.api.shared.exception.ForbiddenOperationException;
import com.superapp.api.shared.security.CurrentUser;
import com.superapp.api.shared.web.WebView;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Vistas de domicilios (logística).
 * Cliente: pedir un domicilio viendo antes la tarifa según la ruta, ver sus pedidos y cancelar.
 * Conductor: pedidos disponibles con ganancia y km, aceptar, recoger y entregar.
 */
@WebView
@RequiredArgsConstructor
@RequestMapping("/domicilios")
public class DeliveryPageController {

    private static final String FORM_VIEW = "logistics/form";
    private static final String QUOTE_ACTION = "quote";
    private static final Locale CO = Locale.forLanguageTag("es-CO");

    private final DeliveryService deliveries;
    private final CurrentUser currentUser;

    // ---------- Cliente ----------

    @GetMapping
    public String mine(Model model) {
        model.addAttribute("deliveries", deliveries.byCustomer(currentUser.id()));
        return "logistics/mine";
    }

    @GetMapping("/nuevo")
    public String form(Model model) {
        model.addAttribute("deliveryForm", DeliveryForm.empty());
        return showForm(model);
    }

    /** Un solo formulario con dos botones: "Ver tarifa" (action=quote) y "Pedir domicilio". */
    @PostMapping("/nuevo")
    public String create(@Valid @ModelAttribute DeliveryForm deliveryForm, BindingResult result,
                         @RequestParam(required = false) String action,
                         Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            return showForm(model);
        }
        try {
            if (QUOTE_ACTION.equals(action)) {
                model.addAttribute("quote", deliveries.quote(currentUser.id(), deliveryForm.pickupAddress()));
                return showForm(model);
            }
            DeliveryResponse created = deliveries.create(currentUser.id(), deliveryForm.toRequest());
            redirect.addFlashAttribute("success", createdMessage(created));
            return "redirect:/domicilios";
        } catch (IllegalArgumentException | ForbiddenOperationException ex) {
            // Sin dirección guardada, sin rol de cliente...: se muestra el mensaje sin perder lo escrito
            model.addAttribute("error", ex.getMessage());
            return showForm(model);
        }
    }

    @PostMapping("/{id}/cancelar")
    public String cancel(@PathVariable Long id, RedirectAttributes redirect) {
        return changeStatus(id, DeliveryStatus.CANCELLED, "Cancelaste el domicilio " + id + ".",
                "redirect:/domicilios", redirect);
    }

    // ---------- Conductor ----------

    @GetMapping("/disponibles")
    public String available(Model model) {
        model.addAttribute("deliveries", deliveries.available());
        return "logistics/available";
    }

    @GetMapping("/mis-entregas")
    public String assigned(Model model) {
        model.addAttribute("deliveries", deliveries.byDriver(currentUser.id()));
        return "logistics/assigned";
    }

    @PostMapping("/{id}/aceptar")
    public String accept(@PathVariable Long id, RedirectAttributes redirect) {
        String back = changeStatus(id, DeliveryStatus.ACCEPTED, "Aceptaste la entrega " + id + ". Ve a recogerla.",
                "redirect:/domicilios/mis-entregas", redirect);
        // Si otro conductor la tomó primero, se vuelve a la lista de disponibles con el aviso
        return redirect.getFlashAttributes().containsKey("error") ? "redirect:/domicilios/disponibles" : back;
    }

    @PostMapping("/{id}/recogido")
    public String pickedUp(@PathVariable Long id, RedirectAttributes redirect) {
        return changeStatus(id, DeliveryStatus.PICKED_UP, "Marcaste la entrega " + id + " como recogida.",
                "redirect:/domicilios/mis-entregas", redirect);
    }

    @PostMapping("/{id}/entregado")
    public String delivered(@PathVariable Long id, RedirectAttributes redirect) {
        return changeStatus(id, DeliveryStatus.DELIVERED, "Entregaste el pedido " + id + ".",
                "redirect:/domicilios/mis-entregas", redirect);
    }

    // ---------- Apoyo ----------

    /** Transiciones no válidas (ya tomado, ya entregado, de otro conductor) se avisan en la misma lista. */
    private String changeStatus(Long id, DeliveryStatus next, String okMessage, String target,
                                RedirectAttributes redirect) {
        try {
            deliveries.changeStatus(currentUser.id(), id, new DeliveryStatusRequest(next));
            redirect.addFlashAttribute("success", okMessage);
        } catch (IllegalArgumentException | ForbiddenOperationException ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return target;
    }

    private String showForm(Model model) {
        Optional<String> address = deliveries.deliveryAddress(currentUser.id());
        model.addAttribute("deliveryAddress", address.orElse(null));
        model.addAttribute("minFee", RouteFee.MIN_FEE);
        return FORM_VIEW;
    }

    private static String createdMessage(DeliveryResponse d) {
        String fee = money(d.deliveryFee());
        return d.distanceKm() == null
                ? "Pediste el domicilio " + d.id() + ". No pudimos ubicar la dirección en el mapa, así que se cobra la tarifa mínima: " + fee + "."
                : "Pediste el domicilio " + d.id() + ". Tarifa según la ruta (" + km(d.distanceKm()) + " km): " + fee + ".";
    }

    private static String money(BigDecimal value) {
        return "$" + String.format(CO, "%,d", value.toBigInteger());
    }

    private static String km(BigDecimal value) {
        return String.format(CO, "%.1f", value);
    }
}
