package com.superapp.api.orders.controller;

import java.util.Map;

import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.superapp.api.orders.domain.OrderStatus;
import com.superapp.api.orders.service.OrderService;
import com.superapp.api.shared.security.CurrentUser;
import com.superapp.api.shared.web.WebView;

import lombok.RequiredArgsConstructor;

/**
 * "Mis compras" (CUSTOMER) y "Mis ventas" (SELLER) con los botones de cambio de estado.
 * La máquina de estados y quién puede hacer cada cambio los decide OrderService; la pantalla
 * solo muestra los botones que trae nextStatuses y, si aun así llega un cambio inválido, muestra el mensaje.
 */
@WebView
@RequiredArgsConstructor
public class OrderPageController {

    private static final Map<OrderStatus, String> STATUS_LABELS = Map.of(
            OrderStatus.PAID, "Pagado",
            OrderStatus.SHIPPED, "Enviado",
            OrderStatus.DELIVERED, "Entregado",
            OrderStatus.CANCELLED, "Cancelado");

    private static final Map<OrderStatus, String> ACTION_LABELS = Map.of(
            OrderStatus.SHIPPED, "Marcar como enviado",
            OrderStatus.DELIVERED, "Confirmar entrega",
            OrderStatus.CANCELLED, "Cancelar pedido");

    private final OrderService orderService;
    private final CurrentUser currentUser;

    /** Textos de los estados para las plantillas (statusLabels y actionLabels). */
    @ModelAttribute("statusLabels")
    Map<OrderStatus, String> statusLabels() {
        return STATUS_LABELS;
    }

    @ModelAttribute("actionLabels")
    Map<OrderStatus, String> actionLabels() {
        return ACTION_LABELS;
    }

    // ---------- Compras (comprador) ----------

    @GetMapping("/compras")
    public String purchases(Model model) {
        model.addAttribute("orders", orderService.purchases(currentUser.id()));
        return "orders/purchases";
    }

    @PostMapping("/compras/{orderId}/estado")
    public String changePurchase(@PathVariable Long orderId, @RequestParam OrderStatus status,
                                 RedirectAttributes redirect) {
        String success = status == OrderStatus.DELIVERED
                ? "Confirmaste la entrega del pedido #" + orderId + ". Ya le pagamos al vendedor."
                : "Cancelaste el pedido #" + orderId + ". Te devolvimos el dinero a tu billetera.";
        change(orderId, status, success, redirect);
        return "redirect:/compras";
    }

    // ---------- Ventas (vendedor) ----------

    @GetMapping("/ventas")
    public String sales(Model model) {
        model.addAttribute("orders", orderService.sales(currentUser.id()));
        return "orders/sales";
    }

    @PostMapping("/ventas/{orderId}/estado")
    public String changeSale(@PathVariable Long orderId, @RequestParam OrderStatus status,
                             RedirectAttributes redirect) {
        String success = status == OrderStatus.SHIPPED
                ? "Marcaste el pedido #" + orderId + " como enviado."
                : "Cancelaste el pedido #" + orderId + ". Reembolsamos al comprador y tu publicación volvió a la venta.";
        change(orderId, status, success, redirect);
        return "redirect:/ventas";
    }

    private void change(Long orderId, OrderStatus status, String success, RedirectAttributes redirect) {
        try {
            orderService.changeStatus(currentUser.id(), orderId, status);
            redirect.addFlashAttribute("success", success);
        } catch (IllegalArgumentException ex) {
            // Transición no permitida (por ejemplo, el pedido ya cambió de estado en otra pantalla)
            redirect.addFlashAttribute("error", ex.getMessage());
        }
    }
}
