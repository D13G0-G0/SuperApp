package com.superapp.api.shared.web;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import org.springframework.core.annotation.AliasFor;
import org.springframework.stereotype.Controller;

/**
 * Marca un controlador que devuelve páginas HTML (Thymeleaf).
 * Funciona como {@code @Controller}, pero además activa el manejo de errores en HTML
 * ({@link WebExceptionHandler}) en lugar del JSON que usan los {@code @RestController}.
 * Todos los controladores de vistas (A, B y C) deben usar esta anotación.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Controller
public @interface WebView {

    @AliasFor(annotation = Controller.class)
    String value() default "";
}
