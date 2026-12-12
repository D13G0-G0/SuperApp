package com.superapp.api.history.web;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.superapp.api.history.api.HistoryType;
import com.superapp.api.history.dto.HistoryEventResponse;
import com.superapp.api.history.service.HistoryService;
import com.superapp.api.shared.security.CurrentUser;
import com.superapp.api.shared.web.WebView;

import lombok.RequiredArgsConstructor;

/**
 * Historial unificado (FR-08) en la web: compras, ventas, billetera y domicilios del usuario con sesión
 * (cualquier rol), con filtro por tipo y por rango de fechas.
 */
@WebView
@RequiredArgsConstructor
@RequestMapping("/historial")
public class HistoryPageController {

    private final HistoryService history;
    private final CurrentUser currentUser;

    @GetMapping
    public String index(@RequestParam(required = false) String type,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                        Model model) {
        List<HistoryEventResponse> events = List.of();
        try {
            events = history.search(currentUser.id(), type, from, to);
        } catch (IllegalArgumentException ex) {
            // Fechas al revés o un tipo que no existe: se avisa en la misma página sin perder los filtros
            model.addAttribute("error", ex.getMessage());
        }
        model.addAttribute("events", events);
        model.addAttribute("types", HistoryType.values());
        model.addAttribute("type", type == null ? "" : type);
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("filtered", (type != null && !type.isBlank()) || from != null || to != null);
        return "history/index";
    }
}
