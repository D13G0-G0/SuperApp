package com.superapp.api.shared.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/** Seguridad de las vistas: formulario de inicio de sesión, sesión HTTP, CSRF y reglas por rol. */
@Configuration @EnableWebSecurity
public class SecurityConfig {
    public static final int BCRYPT_STRENGTH = 10;
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(BCRYPT_STRENGTH); }
    /** Web Thymeleaf: autenticación por formulario y sesión; CSRF habilitado en todos los formularios. */
    @Bean SecurityFilterChain webSecurity(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth
            .requestMatchers("/", "/login", "/registro", "/error", "/favicon.ico", "/css/**", "/js/**", "/images/**").permitAll()
            .requestMatchers("/catalogo/mis-publicaciones", "/catalogo/publicar", "/catalogo/*/editar", "/catalogo/*/eliminar").hasRole("SELLER")
            .requestMatchers(HttpMethod.GET, "/catalogo", "/catalogo/{id:[0-9]+}").permitAll()
            .requestMatchers("/carrito/**", "/pago/**", "/compras/**").hasRole("CUSTOMER")
            .requestMatchers("/ventas/**").hasRole("SELLER")
            .requestMatchers("/billetera/**").hasAnyRole("CUSTOMER", "SELLER")
            // Domicilios: Cliente pide, ve y cancela; conductor ve disponibles, acepta, recoge y entrega
            .requestMatchers("/domicilios/disponibles", "/domicilios/mis-entregas",
                    "/domicilios/*/aceptar", "/domicilios/*/recogido", "/domicilios/*/entregado").hasRole("DRIVER")
            .requestMatchers("/domicilios", "/domicilios/nuevo", "/domicilios/*/cancelar").hasRole("CUSTOMER")
            .anyRequest().authenticated())
          .formLogin(form -> form.loginPage("/login").loginProcessingUrl("/login").defaultSuccessUrl("/catalogo", true).failureUrl("/login?error").permitAll())
          .logout(logout -> logout.logoutSuccessUrl("/login?logout").permitAll())
          .sessionManagement(session -> session.sessionFixation(fixation -> fixation.migrateSession()));
        return http.build();
    }
}
