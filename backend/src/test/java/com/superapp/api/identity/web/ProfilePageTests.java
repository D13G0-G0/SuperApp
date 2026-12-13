package com.superapp.api.identity.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import com.superapp.api.identity.repository.UserRepository;

/** Perfil: datos de la cuenta y dirección de envío. felipe (V14) es el cliente sin dirección. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ProfilePageTests {

    private static final String FELIPE = "felipe@demo.superapp.test";
    private static final String DANIELA = "daniela@demo.superapp.test";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserDetailsService users;

    @Autowired
    private UserRepository userRepository;

    private RequestPostProcessor as(String email) {
        return user(users.loadUserByUsername(email));
    }

    @Test
    void showsAccountAndAsksForAddressWhenMissing() throws Exception {
        mvc.perform(get("/perfil").with(as(FELIPE)))
                .andExpect(status().isOk())
                .andExpect(view().name("identity/profile"))
                .andExpect(content().string(containsString(FELIPE)))
                .andExpect(content().string(containsString("Todavía no tienes dirección")));
    }

    @Test
    void savedAddressLetsTheCustomerOrderDeliveries() throws Exception {
        mvc.perform(post("/perfil").with(as(FELIPE)).with(csrf())
                        .param("addressLine", "  Calle 72 # 10-34 ").param("city", "Bogotá")
                        .param("state", "Cundinamarca").param("postalCode", "").param("country", "Colombia"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/perfil"))
                .andExpect(flash().attribute("success", "Guardamos tu dirección de envío."));

        var felipe = userRepository.findByEmailIgnoreCase(FELIPE).orElseThrow();
        assertThat(felipe.getShippingAddressLine()).isEqualTo("Calle 72 # 10-34");
        assertThat(felipe.getShippingCity()).isEqualTo("Bogotá");

        // Con la dirección guardada, el formulario de domicilios ya no muestra el aviso
        mvc.perform(get("/domicilios/nuevo").with(as(FELIPE)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("deliveryAddress", containsString("Calle 72 # 10-34")));
    }

    @Test
    void addressAndCityAreRequired() throws Exception {
        mvc.perform(post("/perfil").with(as(FELIPE)).with(csrf())
                        .param("addressLine", " ").param("city", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("identity/profile"))
                .andExpect(model().attributeHasFieldErrors("address", "addressLine", "city"));

        assertThat(userRepository.findByEmailIgnoreCase(FELIPE).orElseThrow().getShippingAddressLine()).isNullOrEmpty();
    }

    @Test
    void tooLongValuesAreRejected() throws Exception {
        mvc.perform(post("/perfil").with(as(DANIELA)).with(csrf())
                        .param("addressLine", "Calle 1").param("city", "Bogotá").param("postalCode", "1".repeat(21)))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("address", "postalCode"));
    }

    @Test
    void needsSessionAndCsrf() throws Exception {
        mvc.perform(get("/perfil"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));
        mvc.perform(post("/perfil").with(as(FELIPE)).param("addressLine", "Calle 1").param("city", "Bogotá"))
                .andExpect(status().isForbidden());
    }
}
