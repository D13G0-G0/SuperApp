package com.superapp.api.shared.web;

import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.superapp.api.shared.exception.ForbiddenOperationException;
import com.superapp.api.shared.exception.ResourceNotFoundException;
import com.superapp.api.shared.exception.UnauthorizedException;

/**
 * Errores en las páginas HTML. Solo aplica a controladores marcados con {@link WebView};
 * los {@code @RestController} siguen respondiendo JSON con GlobalExceptionHandler.
 * Los errores que el controlador espera (saldo insuficiente, publicación vendida...) conviene
 * atraparlos en el propio controlador y volver a mostrar el formulario con un mensaje.
 */
@ControllerAdvice(annotations = WebView.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class WebExceptionHandler {

    private static final String ERROR_VIEW = "error/4xx";

    @ExceptionHandler(ResourceNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String notFound(ResourceNotFoundException ex, Model model) {
        return page(model, 404, ex.getMessage());
    }

    @ExceptionHandler(ForbiddenOperationException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String forbidden(ForbiddenOperationException ex, Model model) {
        return page(model, 403, ex.getMessage());
    }

    @ExceptionHandler({ IllegalArgumentException.class, MethodArgumentTypeMismatchException.class })
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String badRequest(Exception ex, Model model) {
        String message = ex instanceof IllegalArgumentException ? ex.getMessage() : "Alguno de los datos enviados no es válido.";
        return page(model, 400, message);
    }

    @ExceptionHandler(UnauthorizedException.class)
    public String unauthorized() {
        return "redirect:/login";
    }

    private static String page(Model model, int status, String message) {
        model.addAllAttributes(WebModelSupport.attributes());
        model.addAttribute("status", status);
        model.addAttribute("message", message);
        return ERROR_VIEW;
    }
}
