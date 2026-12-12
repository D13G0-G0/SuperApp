package com.superapp.api.history.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import com.superapp.api.history.api.HistoryType;
import com.superapp.api.history.dto.HistoryEventResponse;

/** Vista de historial (C): compras, ventas, billetera y domicilios con filtro por tipo y fecha (datos demo V14/V15). */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class HistoryPageTests {

    private static final String ANDRES = "andres@demo.superapp.test";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserDetailsService users;

    private RequestPostProcessor as(String email) {
        return user(users.loadUserByUsername(email));
    }

    @SuppressWarnings("unchecked")
    private List<HistoryEventResponse> events(String query) throws Exception {
        return (List<HistoryEventResponse>) mvc.perform(get("/historial" + query).with(as(ANDRES)))
                .andExpect(status().isOk())
                .andExpect(view().name("history/index"))
                .andReturn().getModelAndView().getModel().get("events");
    }

    @Test
    void showsEverythingOfTheUserNewestFirst() throws Exception {
        List<HistoryEventResponse> all = events("");
        assertThat(all).extracting(HistoryEventResponse::type)
                .contains(HistoryType.PURCHASE, HistoryType.WALLET, HistoryType.DELIVERY);
        assertThat(all).isSortedAccordingTo((a, b) -> b.createdAt().compareTo(a.createdAt()));
    }

    @Test
    void filtersByType() throws Exception {
        assertThat(events("?type=DELIVERY")).isNotEmpty().allMatch(e -> e.type() == HistoryType.DELIVERY);
        assertThat(events("?type=wallet")).isNotEmpty().allMatch(e -> e.type() == HistoryType.WALLET);
    }

    @Test
    void filtersByDateRange() throws Exception {
        List<HistoryEventResponse> november = events("?from=2026-11-01&to=2026-11-30");
        assertThat(november).isNotEmpty().allMatch(e -> !e.createdAt().toLocalDate().isBefore(LocalDate.of(2026, 11, 1))
                && !e.createdAt().toLocalDate().isAfter(LocalDate.of(2026, 11, 30)));
        assertThat(events("?type=PURCHASE&from=2026-12-01&to=2026-12-31"))
                .isNotEmpty().allMatch(e -> e.type() == HistoryType.PURCHASE && e.createdAt().getMonthValue() == 12);
    }

    @Test
    void reversedDatesShowAWarningInsteadOfAnErrorPage() throws Exception {
        mvc.perform(get("/historial?from=2026-12-31&to=2026-12-01").with(as(ANDRES)))
                .andExpect(status().isOk())
                .andExpect(model().attribute("error", "La fecha \"desde\" no puede ser posterior a la fecha \"hasta\""));
        mvc.perform(get("/historial?type=VIAJES").with(as(ANDRES)))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("error"));
    }

    @Test
    void purchasesAreMoneyOutAndTopUpsMoneyIn() throws Exception {
        // Regla de IHistory: − salió de la billetera, + entró. V15 corrige los datos demo para que la cumplan.
        assertThat(events("?type=PURCHASE")).filteredOn(e -> e.title().startsWith("Compraste"))
                .isNotEmpty().allMatch(e -> e.amount().compareTo(BigDecimal.ZERO) < 0);
        assertThat(events("?type=WALLET")).allMatch(e -> e.amount().compareTo(BigDecimal.ZERO) > 0);

        mvc.perform(get("/historial?type=PURCHASE&from=2026-11-01&to=2026-11-30").with(as(ANDRES)))
                .andExpect(content().string(containsString("−$250.000")))
                .andExpect(content().string(not(containsString("+$250.000"))));
    }

    @Test
    void requiresLoginAndShowsTheLinkToEveryRole() throws Exception {
        mvc.perform(get("/historial")).andExpect(redirectedUrl("/login"));
        mvc.perform(get("/catalogo").with(as("daniela@demo.superapp.test")))
                .andExpect(content().string(containsString("href=\"/historial\"")));
        mvc.perform(get("/catalogo")).andExpect(content().string(not(containsString("href=\"/historial\""))));
    }
}
