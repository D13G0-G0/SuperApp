package com.superapp.api.catalog.controller;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.superapp.api.catalog.dto.ListingRequest;
import com.superapp.api.catalog.dto.ListingResponse;
import com.superapp.api.catalog.service.ListingService;
import com.superapp.api.shared.exception.ForbiddenOperationException;
import com.superapp.api.shared.security.CurrentUser;
import com.superapp.api.shared.web.WebView;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Vistas del catálogo: búsqueda, detalle y gestión de publicaciones del vendedor. */
@WebView
@RequiredArgsConstructor
@RequestMapping("/catalogo")
public class CatalogPageController {

    private static final BigDecimal NO_MIN = BigDecimal.ZERO;
    private static final BigDecimal NO_MAX = new BigDecimal("999999999");
    private static final String FORM_VIEW = "catalog/form";

    private final ListingService listings;
    private final CurrentUser currentUser;

    @GetMapping
    public String index(@RequestParam(required = false) String keyword,
                        @RequestParam(required = false) String category,
                        @RequestParam(required = false) BigDecimal minPrice,
                        @RequestParam(required = false) BigDecimal maxPrice,
                        Model model) {
        BigDecimal min = minPrice == null ? NO_MIN : minPrice;
        BigDecimal max = maxPrice == null ? NO_MAX : maxPrice;

        List<ListingResponse> results = List.of();
        if (min.compareTo(max) > 0) {
            model.addAttribute("error", "El precio mínimo no puede ser mayor que el máximo.");
        } else {
            results = listings.search(blankIfNull(keyword), blankIfNull(category), min, max);
        }

        model.addAttribute("listings", results);
        // Se devuelven tal cual los escribió la persona (vacíos si no usó el filtro)
        model.addAttribute("keyword", keyword);
        model.addAttribute("category", category);
        model.addAttribute("minPrice", minPrice);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("filtered", hasText(keyword) || hasText(category) || minPrice != null || maxPrice != null);
        return "catalog/index";
    }

    @GetMapping("/{id}")
    public String detail(@PathVariable Long id, Model model) {
        model.addAttribute("listing", listings.getListing(id));
        return "catalog/detail";
    }

    @GetMapping("/mis-publicaciones")
    public String mine(Model model) {
        model.addAttribute("listings", listings.mine(currentUser.id()));
        return "catalog/mine";
    }

    @GetMapping("/publicar")
    public String createForm(Model model) {
        model.addAttribute("listingRequest", new ListingRequest("", "", null, "", ""));
        model.addAttribute("editing", false);
        return FORM_VIEW;
    }

    @PostMapping("/publicar")
    public String create(@Valid @ModelAttribute ListingRequest listingRequest, BindingResult result,
                         Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("editing", false);
            return FORM_VIEW;
        }
        listings.createListing(currentUser.id(), listingRequest);
        redirect.addFlashAttribute("success", "Tu producto ya está publicado.");
        return "redirect:/catalogo/mis-publicaciones";
    }

    @GetMapping("/{id}/editar")
    public String editForm(@PathVariable Long id, Model model) {
        ListingResponse listing = listings.getListing(id);
        if (!listing.sellerId().equals(currentUser.id())) {
            throw new ForbiddenOperationException("Solo el dueño puede modificar esta publicación.");
        }
        model.addAttribute("listingRequest", new ListingRequest(listing.title(), listing.description(),
                listing.price(), listing.category(), listing.imageUrl()));
        model.addAttribute("listingId", id);
        model.addAttribute("editing", true);
        return FORM_VIEW;
    }

    @PostMapping("/{id}/editar")
    public String edit(@PathVariable Long id, @Valid @ModelAttribute ListingRequest listingRequest,
                       BindingResult result, Model model, RedirectAttributes redirect) {
        model.addAttribute("listingId", id);
        model.addAttribute("editing", true);
        if (result.hasErrors()) {
            return FORM_VIEW;
        }
        try {
            listings.updateListing(currentUser.id(), id, listingRequest);
        } catch (IllegalArgumentException ex) {
            // Por ejemplo, una publicación ya vendida: se muestra el mensaje sin perder lo escrito
            model.addAttribute("error", ex.getMessage());
            return FORM_VIEW;
        }
        redirect.addFlashAttribute("success", "Cambios guardados.");
        return "redirect:/catalogo/mis-publicaciones";
    }

    @PostMapping("/{id}/eliminar")
    public String delete(@PathVariable Long id, RedirectAttributes redirect) {
        boolean logical = listings.deleteListing(currentUser.id(), id);
        redirect.addFlashAttribute("success", logical
                ? "La publicación se retiró del catálogo (tiene pedidos asociados)."
                : "Publicación eliminada.");
        return "redirect:/catalogo/mis-publicaciones";
    }

    private static String blankIfNull(String value) {
        return value == null ? "" : value;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
