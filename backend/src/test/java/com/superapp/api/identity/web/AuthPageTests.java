package com.superapp.api.identity.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.logout;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.superapp.api.identity.domain.Role;
import com.superapp.api.identity.repository.UserRepository;

/** Login y registro por formulario (sesión + BCrypt + CSRF), versión web de AuthSecurityTests. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthPageTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository users;

    @Test
    void loginAndRegisterPagesArePublic() throws Exception {
        mvc.perform(get("/login")).andExpect(status().isOk());
        mvc.perform(get("/registro")).andExpect(status().isOk())
                .andExpect(model().attributeExists("registerRequest", "availableRoles"));
    }

    @Test
    void loginWithTheRightPasswordStartsASession() throws Exception {
        mvc.perform(formLogin("/login").user("cliente@superapp.test").password("Demo1234"))
                .andExpect(redirectedUrl("/catalogo"))
                .andExpect(authenticated().withRoles("CUSTOMER"));
    }

    @Test
    void wrongPasswordGoesBackToLoginWithAnError() throws Exception {
        mvc.perform(formLogin("/login").user("cliente@superapp.test").password("otra-clave"))
                .andExpect(redirectedUrl("/login?error"))
                .andExpect(unauthenticated());
    }

    @Test
    void logoutEndsTheSession() throws Exception {
        mvc.perform(logout("/logout")).andExpect(redirectedUrl("/login?logout"));
    }

    @Test
    void registeringCreatesTheAccountWithAHashedPasswordAndLogsIn() throws Exception {
        mvc.perform(post("/registro").with(csrf())
                        .param("fullName", "Ana Nueva").param("email", "ana.nueva@superapp.test")
                        .param("password", "ClaveSegura1").param("roles", "CUSTOMER", "SELLER"))
                .andExpect(redirectedUrl("/catalogo"))
                .andExpect(authenticated().withUsername("ana.nueva@superapp.test"));

        var user = users.findByEmailIgnoreCase("ana.nueva@superapp.test").orElseThrow();
        assertThat(user.getRoles()).containsExactlyInAnyOrder(Role.CUSTOMER, Role.SELLER);
        assertThat(user.getPasswordHash()).startsWith("$2").isNotEqualTo("ClaveSegura1");
    }

    @Test
    void nobodyCanRegisterAsAdmin() throws Exception {
        mvc.perform(post("/registro").with(csrf())
                        .param("fullName", "Intruso").param("email", "intruso@superapp.test")
                        .param("password", "ClaveSegura1").param("roles", "ADMIN"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("registerRequest", "roles"));
        assertThat(users.existsByEmailIgnoreCase("intruso@superapp.test")).isFalse();
    }

    @Test
    void duplicateEmailAndInvalidDataAreExplained() throws Exception {
        mvc.perform(post("/registro").with(csrf())
                        .param("fullName", "Otro").param("email", "cliente@superapp.test")
                        .param("password", "ClaveSegura1").param("roles", "CUSTOMER"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("error"));
        mvc.perform(post("/registro").with(csrf())
                        .param("fullName", "").param("email", "no-es-correo").param("password", "corta"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("registerRequest", "fullName", "email", "password", "roles"));
    }

    @Test
    void registerWithoutCsrfTokenIsRejected() throws Exception {
        mvc.perform(post("/registro").param("fullName", "X").param("email", "x@superapp.test")
                        .param("password", "ClaveSegura1").param("roles", "CUSTOMER"))
                .andExpect(status().isForbidden());
    }
}
