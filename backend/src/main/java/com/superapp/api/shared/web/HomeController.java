package com.superapp.api.shared.web;

import org.springframework.web.bind.annotation.GetMapping;

/** La portada es el catálogo. */
@WebView
public class HomeController {

    @GetMapping("/")
    public String home() {
        return "redirect:/catalogo";
    }
}
