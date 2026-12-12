package com.superapp.api.catalog.web;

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

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import com.superapp.api.catalog.domain.Listing;
import com.superapp.api.catalog.domain.ListingStatus;
import com.superapp.api.catalog.dto.ListingResponse;
import com.superapp.api.catalog.repository.ListingRepository;
import com.superapp.api.identity.repository.UserRepository;

/** Vistas del catálogo (A) probadas por la web: búsqueda, detalle y gestión del vendedor con sesión y CSRF. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CatalogPageTests {

    private static final String SELLER = "vendedor@superapp.test";
    private static final String OTHER_SELLER = "laura@demo.superapp.test";
    private static final String CUSTOMER = "andres@demo.superapp.test";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserDetailsService users;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ListingRepository listings;

    private RequestPostProcessor as(String email) {
        return user(users.loadUserByUsername(email));
    }

    private Listing firstPublishedOf(String email) {
        Long sellerId = userRepository.findByEmailIgnoreCase(email).orElseThrow().getId();
        return listings.findBySellerIdAndStatusNotOrderByCreatedAtDesc(sellerId, ListingStatus.DELETED).stream()
                .filter(l -> l.getStatus() == ListingStatus.PUBLISHED).findFirst().orElseThrow();
    }

    private static MockHttpServletRequestBuilder listingForm(MockHttpServletRequestBuilder request, String title) {
        return request.param("title", title).param("description", "Usado, en buen estado")
                .param("price", "35000").param("category", "Libros").param("imageUrl", "https://example.com/libro.jpg");
    }

    @SuppressWarnings("unchecked")
    private List<ListingResponse> results(String query) throws Exception {
        return (List<ListingResponse>) mvc.perform(get("/catalogo" + query))
                .andExpect(status().isOk()).andExpect(view().name("catalog/index"))
                .andReturn().getModelAndView().getModel().get("listings");
    }

    @Test
    void anyoneCanBrowseAndFilterTheCatalog() throws Exception {
        assertThat(results("")).isNotEmpty();
        assertThat(results("?maxPrice=50000")).allMatch(l -> l.price().intValue() <= 50000);
        mvc.perform(get("/")).andExpect(redirectedUrl("/catalogo"));
    }

    @Test
    void minPriceAboveMaxIsExplained() throws Exception {
        mvc.perform(get("/catalogo?minPrice=900&maxPrice=100"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("error", "El precio mínimo no puede ser mayor que el máximo."));
    }

    @Test
    void detailPageAndMissingListing() throws Exception {
        Listing listing = firstPublishedOf(SELLER);
        mvc.perform(get("/catalogo/" + listing.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(listing.getTitle())));
        mvc.perform(get("/catalogo/999999")).andExpect(status().isNotFound());
    }

    @Test
    void sellerPublishesEditsAndDeletes() throws Exception {
        mvc.perform(get("/catalogo/publicar").with(as(SELLER))).andExpect(status().isOk());
        mvc.perform(listingForm(post("/catalogo/publicar"), "Libro de cálculo").with(as(SELLER)).with(csrf()))
                .andExpect(redirectedUrl("/catalogo/mis-publicaciones"))
                .andExpect(flash().attributeExists("success"));
        Listing created = listings.findAll().stream().filter(l -> l.getTitle().equals("Libro de cálculo"))
                .findFirst().orElseThrow();

        mvc.perform(get("/catalogo/mis-publicaciones").with(as(SELLER)))
                .andExpect(content().string(containsString("Libro de cálculo")));
        mvc.perform(get("/catalogo/" + created.getId() + "/editar").with(as(SELLER))).andExpect(status().isOk());
        mvc.perform(listingForm(post("/catalogo/" + created.getId() + "/editar"), "Libro de cálculo, Stewart")
                        .with(as(SELLER)).with(csrf()))
                .andExpect(redirectedUrl("/catalogo/mis-publicaciones"));
        assertThat(listings.findById(created.getId()).orElseThrow().getTitle()).isEqualTo("Libro de cálculo, Stewart");

        mvc.perform(post("/catalogo/" + created.getId() + "/eliminar").with(as(SELLER)).with(csrf()))
                .andExpect(redirectedUrl("/catalogo/mis-publicaciones"))
                .andExpect(flash().attribute("success", "Publicación eliminada."));
    }

    @Test
    void invalidListingShowsTheErrorOfEachField() throws Exception {
        mvc.perform(post("/catalogo/publicar").with(as(SELLER)).with(csrf())
                        .param("title", "").param("price", "-1").param("imageUrl", "no-es-un-enlace"))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("listingRequest", "title", "price", "imageUrl"));
    }

    @Test
    void onlyTheOwnerCanEdit() throws Exception {
        Listing notMine = firstPublishedOf(SELLER);
        mvc.perform(get("/catalogo/" + notMine.getId() + "/editar").with(as(OTHER_SELLER)))
                .andExpect(status().isForbidden());
    }

    @Test
    void customersWithoutSellerRoleCannotPublish() throws Exception {
        mvc.perform(get("/catalogo/publicar").with(as(CUSTOMER))).andExpect(status().isForbidden());
        mvc.perform(get("/catalogo/publicar")).andExpect(redirectedUrl("/login"));
        mvc.perform(listingForm(post("/catalogo/publicar"), "Sin token").with(as(SELLER)))
                .andExpect(status().isForbidden());
    }
}
