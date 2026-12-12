package com.superapp.api.logistics.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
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

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import com.superapp.api.logistics.domain.DeliveryOrder;
import com.superapp.api.logistics.domain.DeliveryStatus;
import com.superapp.api.logistics.domain.RouteFee;
import com.superapp.api.logistics.dto.DeliveryResponse;
import com.superapp.api.logistics.repository.DeliveryOrderRepository;

/**
 * Vistas de domicilios (C): el cliente pide con la tarifa según la ruta y el conductor acepta, recoge y entrega.
 * Usa las cuentas de los datos demo (V14): andres (cliente con dirección), felipe (cliente sin dirección),
 * daniela (conductora).
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class DeliveryPageTests {

    private static final String ANDRES = "andres@demo.superapp.test";
    private static final String FELIPE = "felipe@demo.superapp.test";
    private static final String DANIELA = "daniela@demo.superapp.test";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserDetailsService users;

    @Autowired
    private DeliveryOrderRepository orders;

    private RequestPostProcessor as(String email) {
        UserDetails details = users.loadUserByUsername(email);
        return user(details);
    }

    private long order(String title, String pickup) throws Exception {
        mvc.perform(post("/domicilios/nuevo").with(as(ANDRES)).with(csrf())
                        .param("title", title).param("pickupAddress", pickup).param("price", "45000")
                        .param("action", "create"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/domicilios"));
        return orders.findAll().stream().filter(o -> o.getTitle().equals(title))
                .findFirst().orElseThrow().getId();
    }

    @Test
    void customerSeesTheFeeByRouteBeforeOrdering() throws Exception {
        // Carrera 30 # 45 → Calle 26 Sur # 68: 71 + 38 = 109 cuadras = 10,9 km → 3.000 + 8.720 = 11.800
        var result = mvc.perform(post("/domicilios/nuevo").with(as(ANDRES)).with(csrf())
                        .param("title", "Libros").param("pickupAddress", "Carrera 30 # 45-03").param("price", "45000")
                        .param("action", "quote"))
                .andExpect(status().isOk())
                .andExpect(view().name("logistics/form"))
                .andExpect(content().string(containsString("$11.800")))
                .andReturn();
        RouteFee.Quote quote = (RouteFee.Quote) result.getModelAndView().getModel().get("quote");
        assertThat(quote.fee()).isEqualByComparingTo("11800");
        assertThat(quote.distanceKm()).isEqualByComparingTo("10.9");
        assertThat(orders.findAll()).noneMatch(o -> o.getTitle().equals("Libros"));
    }

    @Test
    void orderingSavesTheRouteFeeAndShowsItInMyDeliveries() throws Exception {
        long id = order("Libros", "Carrera 30 # 45-03");
        DeliveryOrder saved = orders.findById(id).orElseThrow();
        assertThat(saved.getDeliveryFee()).isEqualByComparingTo("11800");
        assertThat(saved.getDistanceKm()).isEqualByComparingTo("10.9");

        mvc.perform(get("/domicilios").with(as(ANDRES)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Libros")))
                .andExpect(content().string(containsString("10,9 km")));
    }

    @Test
    void addressThatCannotBeLocatedPaysTheMinimumFee() throws Exception {
        long id = order("Regalo", "Centro comercial Plaza de las Américas");
        DeliveryOrder saved = orders.findById(id).orElseThrow();
        assertThat(saved.getDeliveryFee()).isEqualByComparingTo("5000");
        assertThat(saved.getDistanceKm()).isNull();
    }

    @Test
    void customerWithoutAddressCannotOrder() throws Exception {
        mvc.perform(get("/domicilios/nuevo").with(as(FELIPE)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("deliveryAddress", org.hamcrest.Matchers.nullValue()))
                .andExpect(content().string(containsString("primero guarda tu dirección")));

        long before = orders.count();
        mvc.perform(post("/domicilios/nuevo").with(as(FELIPE)).with(csrf())
                        .param("title", "Algo").param("pickupAddress", "Calle 72 # 10-34").param("price", "1000")
                        .param("action", "create"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("error", "Agrega tu dirección de entrega antes de hacer un pedido"));
        assertThat(orders.count()).isEqualTo(before);
    }

    @Test
    void invalidFormShowsTheErrorOfEachField() throws Exception {
        mvc.perform(post("/domicilios/nuevo").with(as(ANDRES)).with(csrf())
                        .param("title", "").param("pickupAddress", "").param("price", "0"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("deliveryForm", "title", "pickupAddress", "price"));
    }

    @Test
    void driverAcceptsPicksUpAndDelivers() throws Exception {
        long id = order("Libros", "Carrera 30 # 45-03");

        mvc.perform(get("/domicilios/disponibles").with(as(DANIELA)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Libros")))
                .andExpect(content().string(containsString("Ganancia")));

        mvc.perform(post("/domicilios/" + id + "/aceptar").with(as(DANIELA)).with(csrf()))
                .andExpect(redirectedUrl("/domicilios/mis-entregas"))
                .andExpect(flash().attributeExists("success"));
        mvc.perform(post("/domicilios/" + id + "/recogido").with(as(DANIELA)).with(csrf()))
                .andExpect(flash().attributeExists("success"));
        mvc.perform(post("/domicilios/" + id + "/entregado").with(as(DANIELA)).with(csrf()))
                .andExpect(flash().attribute("success", "Entregaste el pedido " + id + "."));

        assertThat(orders.findById(id).orElseThrow().getStatus()).isEqualTo(DeliveryStatus.DELIVERED);
    }

    @Test
    void invalidTransitionIsShownAsAWarning() throws Exception {
        long id = order("Libros", "Carrera 30 # 45-03");
        mvc.perform(post("/domicilios/" + id + "/aceptar").with(as(DANIELA)).with(csrf()));

        // Entregar sin haber recogido
        mvc.perform(post("/domicilios/" + id + "/entregado").with(as(DANIELA)).with(csrf()))
                .andExpect(redirectedUrl("/domicilios/mis-entregas"))
                .andExpect(flash().attribute("error", "El pedido debe estar recogido para marcarlo como entregado"));
        // Aceptar uno que ya tiene conductor: vuelve a la lista de disponibles
        mvc.perform(post("/domicilios/" + id + "/aceptar").with(as(DANIELA)).with(csrf()))
                .andExpect(redirectedUrl("/domicilios/disponibles"))
                .andExpect(flash().attribute("error", "Otro conductor ya tomó este pedido"));
        // El cliente ya no puede cancelar
        mvc.perform(post("/domicilios/" + id + "/cancelar").with(as(ANDRES)).with(csrf()))
                .andExpect(flash().attribute("error", "Solo puedes cancelar mientras el pedido espera conductor"));

        assertThat(orders.findById(id).orElseThrow().getStatus()).isEqualTo(DeliveryStatus.ACCEPTED);
    }

    @Test
    void customerCancelsWhileWaitingForDriver() throws Exception {
        long id = order("Libros", "Carrera 30 # 45-03");
        mvc.perform(post("/domicilios/" + id + "/cancelar").with(as(ANDRES)).with(csrf()))
                .andExpect(redirectedUrl("/domicilios"))
                .andExpect(flash().attributeExists("success"));
        assertThat(orders.findById(id).orElseThrow().getStatus()).isEqualTo(DeliveryStatus.CANCELLED);
    }

    @Test
    void eachRoleOnlySeesItsPages() throws Exception {
        mvc.perform(get("/domicilios/disponibles").with(as(ANDRES))).andExpect(status().isForbidden());
        mvc.perform(get("/domicilios/nuevo").with(as(DANIELA))).andExpect(status().isForbidden());
        mvc.perform(get("/domicilios")).andExpect(status().is3xxRedirection());
        // Sin token CSRF el formulario se rechaza
        mvc.perform(post("/domicilios/nuevo").with(as(ANDRES)).param("title", "X")).andExpect(status().isForbidden());
    }

    @Test
    void navigationShowsTheLinksOfEachRole() throws Exception {
        mvc.perform(get("/catalogo").with(as(ANDRES)))
                .andExpect(content().string(containsString("href=\"/domicilios\"")));
        mvc.perform(get("/catalogo").with(as(DANIELA)))
                .andExpect(content().string(containsString("href=\"/domicilios/disponibles\"")))
                .andExpect(content().string(containsString("href=\"/domicilios/mis-entregas\"")));
    }

    @Test
    void myDeliveriesListsOnlyMine() throws Exception {
        order("Libros", "Carrera 30 # 45-03");
        @SuppressWarnings("unchecked")
        List<DeliveryResponse> mine = (List<DeliveryResponse>) mvc.perform(get("/domicilios").with(as(ANDRES)))
                .andReturn().getModelAndView().getModel().get("deliveries");
        assertThat(mine).isNotEmpty().allMatch(d -> d.customerName().equals("Andrés Gómez"));
        mvc.perform(get("/domicilios").with(as(FELIPE)))
                .andExpect(model().attribute("deliveries", hasSize(0)));
    }
}
