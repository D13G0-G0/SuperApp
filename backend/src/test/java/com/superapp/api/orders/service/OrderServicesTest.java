package com.superapp.api.orders.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.superapp.api.catalog.api.ICatalog;
import com.superapp.api.catalog.api.ICatalog.ListingView;
import com.superapp.api.history.api.HistoryType;
import com.superapp.api.history.api.IHistory;
import com.superapp.api.orders.domain.CartItem;
import com.superapp.api.orders.domain.ListingUnavailableException;
import com.superapp.api.orders.domain.Order;
import com.superapp.api.orders.domain.OrderStatus;
import com.superapp.api.orders.repository.CartItemRepository;
import com.superapp.api.orders.repository.OrderRepository;
import com.superapp.api.wallet.api.IWallet;
import com.superapp.api.wallet.api.IWallet.CreditType;

/** Carrito, pago y cambios de estado sin Spring ni base de datos: los otros módulos van como mocks. */
class OrderServicesTest {

    private static final Long BUYER = 1L;
    private static final Long SELLER = 2L;

    private CartItemRepository cart;
    private OrderRepository orders;
    private ICatalog catalog;
    private IWallet wallet;
    private IHistory history;
    private CartService cartService;
    private CheckoutService checkout;
    private OrderService orderService;

    @BeforeEach
    void setUp() {
        cart = mock(CartItemRepository.class);
        orders = mock(OrderRepository.class);
        catalog = mock(ICatalog.class);
        wallet = mock(IWallet.class);
        history = mock(IHistory.class);
        cartService = new CartService(cart, catalog, wallet);
        checkout = new CheckoutService(cart, orders, catalog, wallet, history);
        orderService = new OrderService(orders, wallet, catalog, history);
        when(wallet.balance(any())).thenReturn(new BigDecimal("100000"));
    }

    private static ListingView listing(long id, Long seller, boolean available) {
        return new ListingView(id, "Producto " + id, new BigDecimal("30000"), null, seller, "Vendedor", available);
    }

    // ---------- Carrito ----------

    @Test
    void cannotAddOwnSoldOrMissingListings() {
        when(catalog.find(List.of(10L))).thenReturn(List.of(listing(10, BUYER, true)));
        when(catalog.find(List.of(11L))).thenReturn(List.of(listing(11, SELLER, false)));
        when(catalog.find(List.of(12L))).thenReturn(List.of());

        assertThatThrownBy(() -> cartService.add(BUYER, 10L)).hasMessageContaining("propias");
        assertThatThrownBy(() -> cartService.add(BUYER, 11L)).hasMessageContaining("ya no está disponible");
        assertThatThrownBy(() -> cartService.add(BUYER, 12L)).hasMessageContaining("no encontrada");
        verify(cart, never()).save(any());
    }

    @Test
    void addingTwiceKeepsOneLineAndTheTotalSkipsWhatCannotBeBought() {
        when(catalog.find(List.of(10L))).thenReturn(List.of(listing(10, SELLER, true)));
        when(cart.existsByUserIdAndListingId(BUYER, 10L)).thenReturn(true);
        // En el carrito: una disponible, una vendida, una propia y una que ya no existe
        when(cart.findByUserIdOrderByAddedAtAscIdAsc(BUYER)).thenReturn(List.of(
                new CartItem(BUYER, 10L), new CartItem(BUYER, 11L), new CartItem(BUYER, 13L), new CartItem(BUYER, 99L)));
        when(catalog.find(List.of(10L, 11L, 13L, 99L))).thenReturn(List.of(
                listing(10, SELLER, true), listing(11, SELLER, false), listing(13, BUYER, true)));

        var view = cartService.add(BUYER, 10L);

        verify(cart, never()).save(any());
        assertThat(view.items()).hasSize(3);
        assertThat(view.total()).isEqualByComparingTo("30000");
        assertThat(view.items()).filteredOn(l -> !l.available()).hasSize(2);
    }

    // ---------- Pago ----------

    @Test
    void emptyCartCannotBePaid() {
        when(cart.findByUserIdOrderByAddedAtAscIdAsc(BUYER)).thenReturn(List.of());
        assertThatThrownBy(() -> checkout.checkout(BUYER)).hasMessage("Tu carrito está vacío");
    }

    @Test
    void unavailableListingsLeaveTheCartAndNothingIsCharged() {
        when(cart.findByUserIdOrderByAddedAtAscIdAsc(BUYER)).thenReturn(List.of(
                new CartItem(BUYER, 10L), new CartItem(BUYER, 11L), new CartItem(BUYER, 13L)));
        when(catalog.lockForPurchase(List.of(10L, 11L, 13L))).thenReturn(List.of(
                listing(10, SELLER, true), listing(11, SELLER, false), listing(13, BUYER, true)));

        assertThatThrownBy(() -> checkout.checkout(BUYER))
                .isInstanceOf(ListingUnavailableException.class)
                .hasMessageContaining("Producto 11").hasMessageContaining("Producto 13");
        verify(cart).deleteItems(BUYER, List.of(11L, 13L));
        verify(wallet, never()).debit(any(), any(), anyString(), anyString());
    }

    @Test
    void aListingThatNoLongerExistsIsNamedGenerically() {
        when(cart.findByUserIdOrderByAddedAtAscIdAsc(BUYER)).thenReturn(List.of(new CartItem(BUYER, 99L)));
        when(catalog.lockForPurchase(List.of(99L))).thenReturn(List.of());

        assertThatThrownBy(() -> checkout.checkout(BUYER)).hasMessageContaining("ya no existe");
    }

    @Test
    void summaryNamesTheFirstItemAndCountsTheRest() {
        Order order = new Order(BUYER, SELLER);
        order.addItem(10L, "x".repeat(250), new BigDecimal("1000"));
        assertThat(CheckoutService.summary(order)).hasSize(200);

        Order several = new Order(BUYER, SELLER);
        several.addItem(10L, "Bicicleta", new BigDecimal("1000"));
        several.addItem(11L, "Casco", new BigDecimal("1000"));
        several.addItem(12L, "Luces", new BigDecimal("1000"));
        assertThat(CheckoutService.summary(several)).isEqualTo("Bicicleta y 2 más");
    }

    // ---------- Cancelar ----------

    @Test
    void cancellingRefundsTheBuyerAndSaysWhoCancelled() {
        Order byBuyer = paidOrder();
        when(orders.findForUpdate(5L)).thenReturn(Optional.of(byBuyer));
        orderService.changeStatus(BUYER, 5L, OrderStatus.CANCELLED);

        verify(wallet).credit(eq(BUYER), eq(CreditType.REFUND), eq(new BigDecimal("30000")), anyString(), anyString());
        verify(catalog).release(List.of(10L));
        verify(history).record(eq(BUYER), eq(HistoryType.PURCHASE), anyString(),
                org.mockito.ArgumentMatchers.startsWith("Lo cancelaste tú"), any(), anyString());

        Order bySeller = paidOrder();
        when(orders.findForUpdate(6L)).thenReturn(Optional.of(bySeller));
        orderService.changeStatus(SELLER, 6L, OrderStatus.CANCELLED);

        verify(history).record(eq(BUYER), eq(HistoryType.PURCHASE), anyString(),
                org.mockito.ArgumentMatchers.startsWith("Lo canceló el vendedor"), any(), anyString());
        verify(history).record(eq(SELLER), eq(HistoryType.SALE), anyString(),
                org.mockito.ArgumentMatchers.startsWith("Lo cancelaste tú"), isNull(), anyString());
    }

    @Test
    void outsidersDoNotLearnTheOrderExists() {
        when(orders.findForUpdate(5L)).thenReturn(Optional.of(paidOrder()));
        assertThatThrownBy(() -> orderService.changeStatus(77L, 5L, OrderStatus.CANCELLED))
                .hasMessage("Pedido no encontrado");
    }

    private static Order paidOrder() {
        Order order = new Order(BUYER, SELLER);
        order.addItem(10L, "Bicicleta", new BigDecimal("30000"));
        return order;
    }
}
