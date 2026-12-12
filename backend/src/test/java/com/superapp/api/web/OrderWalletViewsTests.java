package com.superapp.api.web;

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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import com.jayway.jsonpath.JsonPath;
import com.superapp.api.catalog.api.ICatalog;
import com.superapp.api.identity.repository.UserRepository;
import com.superapp.api.orders.service.OrderService;
import com.superapp.api.shared.security.SessionUser;
import com.superapp.api.wallet.api.IWallet;
import com.superapp.api.wallet.api.IWallet.CreditType;

/**
 * Vistas web de carrito, pago, billetera, compras y ventas (persona B): permisos por rol,
 * mensajes de error esperados y el recorrido completo compra → envío → entrega.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional // cada prueba deshace lo que crea
class OrderWalletViewsTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository users;

    @Autowired
    private IWallet wallet;

    @Autowired
    private ICatalog catalog;

    @Autowired
    private OrderService orders;

    private RequestPostProcessor customer;
    private RequestPostProcessor seller;
    private RequestPostProcessor driver;
    private Long buyerId;
    private Long sellerId;
    private long listingId;

    @BeforeEach
    void setUp() throws Exception {
        buyerId = users.findByEmailIgnoreCase("cliente@superapp.test").orElseThrow().getId();
        sellerId = users.findByEmailIgnoreCase("vendedor@superapp.test").orElseThrow().getId();
        Long driverId = users.findByEmailIgnoreCase("conductor@superapp.test").orElseThrow().getId();
        customer = session(buyerId, "cliente@superapp.test", "CUSTOMER");
        seller = session(sellerId, "vendedor@superapp.test", "SELLER");
        driver = session(driverId, "conductor@superapp.test", "DRIVER");
        List<Integer> ids = JsonPath.read(mvc.perform(get("/api/listings")).andReturn().getResponse()
                .getContentAsString(), "$[*].id");
        listingId = ids.get(0);
    }

    private static RequestPostProcessor session(Long id, String email, String role) {
        return user(new SessionUser(id, email, "x", List.of(new SimpleGrantedAuthority("ROLE_" + role))));
    }

    private void fund(String amount) {
        wallet.credit(buyerId, CreditType.REFUND, new BigDecimal(amount), "Saldo de prueba", "TEST");
    }

    private void addToCart() throws Exception {
        mvc.perform(post("/carrito/agregar/" + listingId).with(customer).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/carrito"));
    }

    // ---------- Permisos por rol ----------

    @Test
    void anonymousIsSentToLogin() throws Exception {
        mvc.perform(get("/carrito")).andExpect(status().is3xxRedirection()).andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/billetera")).andExpect(status().is3xxRedirection());
    }

    @Test
    void pureSellerSeesWalletAndSalesButNotPurchases() throws Exception {
        mvc.perform(get("/billetera").with(seller)).andExpect(status().isOk()).andExpect(view().name("wallet/index"));
        mvc.perform(get("/billetera/resumen").with(seller)).andExpect(status().isOk());
        mvc.perform(get("/ventas").with(seller)).andExpect(status().isOk()).andExpect(view().name("orders/sales"));
        mvc.perform(get("/compras").with(seller)).andExpect(status().isForbidden());
        mvc.perform(get("/carrito").with(seller)).andExpect(status().isForbidden());
    }

    @Test
    void customerSeesPurchasesButNotSales() throws Exception {
        mvc.perform(get("/ventas").with(customer)).andExpect(status().isForbidden());
        mvc.perform(get("/compras").with(customer)).andExpect(status().isOk()).andExpect(view().name("orders/purchases"));
        mvc.perform(get("/billetera").with(customer)).andExpect(status().isOk());
    }

    @Test
    void driverHasNoAccessToMoneyViews() throws Exception {
        mvc.perform(get("/billetera").with(driver)).andExpect(status().isForbidden());
        mvc.perform(get("/carrito").with(driver)).andExpect(status().isForbidden());
    }

    // ---------- Carrito y pago ----------

    @Test
    void emptyCartAndEmptyCheckoutRedirect() throws Exception {
        mvc.perform(get("/carrito").with(customer)).andExpect(status().isOk()).andExpect(view().name("orders/cart"))
                .andExpect(content().string(containsString("Tu carrito está vacío")));
        mvc.perform(get("/pago").with(customer)).andExpect(redirectedUrl("/carrito"))
                .andExpect(flash().attributeExists("error"));
    }

    @Test
    void addAndRemoveFromCart() throws Exception {
        addToCart();
        mvc.perform(get("/carrito").with(customer)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Total a pagar")));
        mvc.perform(post("/carrito/quitar/" + listingId).with(customer).with(csrf()))
                .andExpect(redirectedUrl("/carrito")).andExpect(flash().attributeExists("success"));
    }

    @Test
    void sellerRoleCannotUseCart() throws Exception {
        // Un vendedor puro no tiene rol CUSTOMER: el carrito le está prohibido
        mvc.perform(post("/carrito/agregar/" + listingId).with(seller).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void payWithoutBalanceShowsInsufficientBalanceMessage() throws Exception {
        addToCart();
        mvc.perform(get("/pago").with(customer)).andExpect(status().isOk()).andExpect(view().name("orders/checkout"));
        mvc.perform(post("/pago").with(customer).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(view().name("orders/checkout"))
                .andExpect(model().attribute("error", containsString("No te alcanza el saldo")));
    }

    @Test
    void payWithSoldListingGoesBackToCartWithMessage() throws Exception {
        addToCart();
        fund("10000000");
        catalog.markSold(List.of(listingId)); // otra persona se la ganó
        mvc.perform(post("/pago").with(customer).with(csrf()))
                .andExpect(redirectedUrl("/carrito"))
                .andExpect(flash().attribute("error", containsString("ya no está disponible")));
        assertThat(wallet.balance(buyerId)).isEqualByComparingTo("10000000"); // no se cobró nada
    }

    // ---------- Compra completa: pagar, enviar, confirmar ----------

    @Test
    void fullFlowPayShipDeliver() throws Exception {
        fund("10000000");
        addToCart();
        mvc.perform(post("/pago").with(customer).with(csrf()))
                .andExpect(redirectedUrl("/compras")).andExpect(flash().attributeExists("success"));

        mvc.perform(get("/compras").with(customer)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Cancelar pedido")));
        mvc.perform(get("/ventas").with(seller)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Marcar como enviado")));

        Long orderId = orders.purchases(buyerId).get(0).id();
        BigDecimal total = orders.purchases(buyerId).get(0).total();

        // El comprador no puede marcarlo como enviado: mensaje de error, no página rota
        mvc.perform(post("/compras/" + orderId + "/estado").param("status", "SHIPPED").with(customer).with(csrf()))
                .andExpect(redirectedUrl("/compras")).andExpect(flash().attributeExists("error"));

        mvc.perform(post("/ventas/" + orderId + "/estado").param("status", "SHIPPED").with(seller).with(csrf()))
                .andExpect(redirectedUrl("/ventas")).andExpect(flash().attributeExists("success"));
        mvc.perform(get("/compras").with(customer)).andExpect(content().string(containsString("Confirmar entrega")));

        mvc.perform(post("/compras/" + orderId + "/estado").param("status", "DELIVERED").with(customer).with(csrf()))
                .andExpect(redirectedUrl("/compras")).andExpect(flash().attributeExists("success"));
        assertThat(wallet.balance(sellerId)).isEqualByComparingTo(total);

        mvc.perform(get("/billetera").with(seller)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Venta")));
    }

    @Test
    void buyerCancelsAndGetsRefund() throws Exception {
        fund("10000000");
        addToCart();
        mvc.perform(post("/pago").with(customer).with(csrf())).andExpect(redirectedUrl("/compras"));
        Long orderId = orders.purchases(buyerId).get(0).id();
        mvc.perform(post("/compras/" + orderId + "/estado").param("status", "CANCELLED").with(customer).with(csrf()))
                .andExpect(redirectedUrl("/compras")).andExpect(flash().attributeExists("success"));
        assertThat(wallet.balance(buyerId)).isEqualByComparingTo("10000000");
        // Una persona ajena al pedido no lo ve ni lo cambia
        mvc.perform(post("/ventas/" + orderId + "/estado").param("status", "CANCELLED")
                .with(session(sellerId + 1000, "otro@superapp.test", "SELLER")).with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void changingStatusToUnknownValueIsBadRequest() throws Exception {
        mvc.perform(post("/compras/1/estado").param("status", "NADA").with(customer).with(csrf()))
                .andExpect(status().isBadRequest());
    }

    // ---------- Billetera ----------

    @Test
    void topUpAddsBalance() throws Exception {
        mvc.perform(get("/billetera/recargar").with(customer)).andExpect(status().isOk())
                .andExpect(view().name("wallet/top-up"));
        mvc.perform(post("/billetera/recargar").param("method", "PAYPAL").param("amount", "50000")
                        .with(customer).with(csrf()))
                .andExpect(redirectedUrl("/billetera")).andExpect(flash().attributeExists("success"));
        assertThat(wallet.balance(buyerId)).isEqualByComparingTo("50000");
        mvc.perform(get("/billetera").with(customer)).andExpect(content().string(containsString("Recarga")));
    }

    @Test
    void topUpShowsValidationAndLimitErrors() throws Exception {
        mvc.perform(post("/billetera/recargar").param("method", "STRIPE").param("amount", "500")
                        .with(customer).with(csrf()))
                .andExpect(status().isOk()).andExpect(view().name("wallet/top-up"))
                .andExpect(model().attributeHasFieldErrors("topUpRequest", "amount"));
        mvc.perform(post("/billetera/recargar").param("amount", "5000").with(customer).with(csrf()))
                .andExpect(status().isOk()).andExpect(model().attributeHasFieldErrors("topUpRequest", "method"));
        mvc.perform(post("/billetera/recargar").param("method", "STRIPE").param("amount", "5000001")
                        .with(customer).with(csrf()))
                .andExpect(status().isOk()).andExpect(view().name("wallet/top-up"))
                .andExpect(model().attribute("error", containsString("máxima")));
    }

    @Test
    void monthlyStatementShowsSelectedMonth() throws Exception {
        mvc.perform(get("/billetera/resumen").with(customer)).andExpect(status().isOk())
                .andExpect(view().name("wallet/monthly"));
        mvc.perform(get("/billetera/resumen").param("mes", "2026-11").with(customer))
                .andExpect(status().isOk()).andExpect(model().attribute("monthValue", "2026-11"))
                .andExpect(model().attribute("previousMonth", "2026-10"))
                .andExpect(model().attribute("nextMonth", "2026-12"));
        mvc.perform(get("/billetera/resumen").param("mes", "abc").with(customer)).andExpect(status().isBadRequest());
    }
}
