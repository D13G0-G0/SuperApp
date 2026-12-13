package com.superapp.api.shared.security;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

@Configuration @EnableWebSecurity
public class SecurityConfig {
    public static final int BCRYPT_STRENGTH = 10;
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(BCRYPT_STRENGTH); }
    @Bean SecretKey jwtKey(@Value("${superapp.jwt.secret:}") String secret) {
        if (secret.isBlank()) { byte[] random = new byte[32]; new SecureRandom().nextBytes(random); LoggerFactory.getLogger(SecurityConfig.class).warn("JWT_SECRET no definido; se generó uno aleatorio"); return new SecretKeySpec(random, "HmacSHA256"); }
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8); if (bytes.length < 32) throw new IllegalStateException("JWT_SECRET debe tener al menos 32 caracteres"); return new SecretKeySpec(bytes, "HmacSHA256");
    }
    @Bean JwtEncoder jwtEncoder(SecretKey key) { return new NimbusJwtEncoder(new ImmutableSecret<>(key)); }
    @Bean JwtDecoder jwtDecoder(SecretKey key) { return NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build(); }
    private JwtAuthenticationConverter jwtConverter() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter(); roles.setAuthoritiesClaimName("roles"); roles.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter(); converter.setJwtGrantedAuthoritiesConverter(roles); return converter;
    }
    /** API JSON: JWT Bearer sin cookies ni sesiones, por lo que CSRF no aplica. */
    @Bean @Order(1) SecurityFilterChain apiSecurity(HttpSecurity http, JsonSecurityErrors jsonErrors) throws Exception {
        http.securityMatcher("/api/**")
          .csrf(csrf -> csrf.disable())
          .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
          .authorizeHttpRequests(auth -> auth
            .requestMatchers("/api/health").permitAll()
            .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
            .requestMatchers(HttpMethod.GET, "/api/listings/mine").hasRole("SELLER")
            .requestMatchers(HttpMethod.GET, "/api/listings", "/api/listings/*", "/api/payments/methods").permitAll()
            .requestMatchers("/api/admin/**").hasRole("ADMIN")
            .requestMatchers(HttpMethod.POST, "/api/listings").hasRole("SELLER")
            .requestMatchers(HttpMethod.PUT, "/api/listings/**").hasRole("SELLER")
            .requestMatchers(HttpMethod.DELETE, "/api/listings/**").hasRole("SELLER")
            .requestMatchers("/api/wallet/**").hasAnyRole("CUSTOMER", "SELLER")
            .requestMatchers("/api/payments/**", "/api/cart/**", "/api/orders/**").hasRole("CUSTOMER")
            .requestMatchers(HttpMethod.POST, "/api/deliveries").hasRole("CUSTOMER")
            .requestMatchers("/api/deliveries/mine").hasRole("CUSTOMER")
            .requestMatchers("/api/deliveries/available", "/api/deliveries/assigned").hasRole("DRIVER")
            .requestMatchers("/api/users/me", "/api/users/me/**").authenticated()
            .requestMatchers("/api/users/**").hasRole("ADMIN")
            .anyRequest().authenticated())
          // 401/403 de la API en JSON: {"error": "..."}
          .exceptionHandling(ex -> ex.authenticationEntryPoint(jsonErrors).accessDeniedHandler(jsonErrors))
          .oauth2ResourceServer(oauth -> oauth
              .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter()))
              .authenticationEntryPoint(jsonErrors)
              .accessDeniedHandler(jsonErrors));
        return http.build();
    }
    /** Web Thymeleaf: autenticación por formulario y sesión; CSRF permanece habilitado. */
    @Bean @Order(2) SecurityFilterChain webSecurity(HttpSecurity http) throws Exception {
        http.authorizeHttpRequests(auth -> auth
            .requestMatchers("/", "/login", "/registro", "/error", "/favicon.ico", "/css/**", "/js/**", "/images/**").permitAll()
            .requestMatchers("/catalogo/mis-publicaciones", "/catalogo/publicar", "/catalogo/*/editar", "/catalogo/*/eliminar").hasRole("SELLER")
            .requestMatchers(HttpMethod.GET, "/catalogo", "/catalogo/{id:[0-9]+}").permitAll()
            .requestMatchers("/carrito/**", "/pago/**", "/compras/**").hasRole("CUSTOMER")
            .requestMatchers("/ventas/**").hasRole("SELLER")
            .requestMatchers("/billetera/**").hasAnyRole("CUSTOMER", "SELLER")
            // B y C: agreguen aquí las reglas de sus rutas (ver docs/guia-vistas-web.md)
            // C: domicilios. Cliente pide, ve y cancela; conductor ve disponibles, acepta, recoge y entrega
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
