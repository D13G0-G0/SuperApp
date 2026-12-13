package com.superapp.api.logistics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.superapp.api.catalog.domain.Listing;
import com.superapp.api.catalog.domain.ListingStatus;
import com.superapp.api.catalog.repository.ListingRepository;
import com.superapp.api.history.api.HistoryType;
import com.superapp.api.history.api.IHistory;
import com.superapp.api.identity.domain.Role;
import com.superapp.api.identity.domain.User;
import com.superapp.api.identity.repository.UserRepository;
import com.superapp.api.logistics.domain.DeliveryOrder;
import com.superapp.api.logistics.domain.DeliveryStatus;
import com.superapp.api.logistics.dto.CreateDeliveryRequest;
import com.superapp.api.logistics.dto.DeliveryResponse;
import com.superapp.api.logistics.dto.DeliveryStatusRequest;
import com.superapp.api.logistics.repository.DeliveryOrderRepository;
import com.superapp.api.logistics.service.DeliveryService;
import com.superapp.api.shared.exception.ForbiddenOperationException;
import com.superapp.api.shared.exception.ResourceNotFoundException;

/** Reglas de los domicilios (FR-06, FR-10) sin base de datos: repositorios simulados con Mockito. */
class DeliveryServiceTest {

    private DeliveryOrderRepository orders;
    private UserRepository users;
    private ListingRepository listings;
    private IHistory history;
    private DeliveryService service;

    private User customer;
    private User seller;
    private User driver;
    private User otherDriver;

    @BeforeEach
    void setUp() {
        orders = mock(DeliveryOrderRepository.class);
        users = mock(UserRepository.class);
        listings = mock(ListingRepository.class);
        history = mock(IHistory.class);
        service = new DeliveryService(orders, users, listings, history);

        customer = user(1L, "Calle 45 # 30-12", Role.CUSTOMER);
        seller = user(2L, "Carrera 7 # 72-41", Role.CUSTOMER, Role.SELLER);
        driver = user(3L, null, Role.DRIVER);
        otherDriver = user(4L, null, Role.DRIVER);
        when(orders.save(any(DeliveryOrder.class))).thenAnswer(i -> {
            DeliveryOrder o = i.getArgument(0);
            if (o.getId() == null) {
                o.setId(99L);
            }
            return o;
        });
    }

    private User user(Long id, String address, Role... roles) {
        User u = new User();
        u.setId(id);
        u.setFullName("Usuario " + id);
        u.setRoles(Set.of(roles));
        u.setShippingAddressLine(address);
        u.setShippingCity(address == null ? null : "Bogotá");
        when(users.findById(id)).thenReturn(Optional.of(u));
        return u;
    }

    private Listing listing(ListingStatus status, User owner) {
        Listing l = new Listing();
        l.setId(10L);
        l.setTitle("Silla");
        l.setDescription("Silla de madera");
        l.setPrice(new BigDecimal("50000"));
        l.setStatus(status);
        l.setSeller(owner);
        when(listings.findById(10L)).thenReturn(Optional.of(l));
        return l;
    }

    private static CreateDeliveryRequest free(String title, String pickup, String price) {
        return new CreateDeliveryRequest(null, title, "  ", pickup, price == null ? null : new BigDecimal(price));
    }

    private DeliveryOrder pending() {
        DeliveryOrder o = new DeliveryOrder();
        o.setId(5L);
        o.setTitle("Medicamentos");
        o.setPickupAddress("Calle 45 # 20-10");
        o.setDeliveryAddress("Calle 45 # 30-12, Bogotá");
        o.setCustomer(customer);
        o.setStatus(DeliveryStatus.PENDING);
        o.setTotal(new BigDecimal("30000"));
        o.setDeliveryFee(new BigDecimal("5000"));
        when(orders.findById(5L)).thenReturn(Optional.of(o));
        return o;
    }

    private DeliveryResponse move(User who, DeliveryStatus to) {
        return service.changeStatus(who.getId(), 5L, new DeliveryStatusRequest(to));
    }

    // ---------- crear ----------

    @Test
    void catalogOrderPicksUpAtTheSellerAndChargesByRoute() {
        listing(ListingStatus.PUBLISHED, seller);

        DeliveryResponse r = service.create(1L, new CreateDeliveryRequest(10L, null, null, null, null));

        assertThat(r.status()).isEqualTo(DeliveryStatus.PENDING);
        assertThat(r.pickupAddress()).startsWith("Carrera 7 # 72-41");
        assertThat(r.deliveryAddress()).isEqualTo("Calle 45 # 30-12, Bogotá");
        assertThat(r.total()).isEqualByComparingTo("50000");
        assertThat(r.distanceKm()).isEqualByComparingTo("5.0");
        assertThat(r.deliveryFee()).isEqualByComparingTo("7000");
        verify(history).record(eq(1L), eq(HistoryType.DELIVERY), anyString(), anyString(), any(), eq("DELIVERY-99"));
    }

    @Test
    void sellerWithoutAddressUsesTheNameAndTheMinimumFee() {
        seller.setShippingAddressLine(null);
        listing(ListingStatus.PUBLISHED, seller);

        DeliveryResponse r = service.create(1L, new CreateDeliveryRequest(10L, null, null, null, null));

        assertThat(r.pickupAddress()).isEqualTo("Usuario 2");
        assertThat(r.distanceKm()).isNull();
        assertThat(r.deliveryFee()).isEqualByComparingTo("5000");
    }

    @Test
    void freeOrderTrimsTheTextAndDropsBlankDetail() {
        DeliveryResponse r = service.create(1L, free("  Medicamentos ", " Calle 45 # 20-10 ", "30000"));

        assertThat(r.title()).isEqualTo("Medicamentos");
        assertThat(r.description()).isNull();
        assertThat(r.pickupAddress()).isEqualTo("Calle 45 # 20-10");
        assertThat(r.distanceKm()).isEqualByComparingTo("1.0");
    }

    @Test
    void createRejectsInvalidRequests() {
        assertThatThrownBy(() -> service.create(1L, free(" ", "Calle 1 # 1-1", "1000")))
                .hasMessageContaining("qué necesitas");
        assertThatThrownBy(() -> service.create(1L, free("Pan", null, "1000")))
                .hasMessageContaining("recoger");
        assertThatThrownBy(() -> service.create(1L, free("Pan", "Calle 1 # 1-1", null)))
                .hasMessageContaining("valor");
        verify(orders, never()).save(any());
    }

    @Test
    void onlyCustomersWithAddressCanOrder() {
        assertThatThrownBy(() -> service.create(3L, free("Pan", "Calle 1 # 1-1", "1000")))
                .isInstanceOf(ForbiddenOperationException.class);

        customer.setShippingAddressLine(" ");
        assertThatThrownBy(() -> service.create(1L, free("Pan", "Calle 1 # 1-1", "1000")))
                .hasMessageContaining("dirección");
    }

    @Test
    void catalogOrderRules() {
        assertThatThrownBy(() -> service.create(1L, new CreateDeliveryRequest(77L, null, null, null, null)))
                .isInstanceOf(ResourceNotFoundException.class);

        listing(ListingStatus.SOLD, seller);
        assertThatThrownBy(() -> service.create(1L, new CreateDeliveryRequest(10L, null, null, null, null)))
                .hasMessageContaining("no está disponible");

        listing(ListingStatus.PUBLISHED, customer);
        assertThatThrownBy(() -> service.create(1L, new CreateDeliveryRequest(10L, null, null, null, null)))
                .hasMessageContaining("propio producto");
    }

    @Test
    void unknownUserIsNotFound() {
        assertThatThrownBy(() -> service.byCustomer(404L)).isInstanceOf(ResourceNotFoundException.class);
    }

    // ---------- máquina de estados ----------

    @Test
    void fullHappyPathPendingToDelivered() {
        pending();

        assertThat(move(driver, DeliveryStatus.ACCEPTED).driverId()).isEqualTo(3L);
        assertThat(move(driver, DeliveryStatus.PICKED_UP).status()).isEqualTo(DeliveryStatus.PICKED_UP);
        assertThat(move(driver, DeliveryStatus.DELIVERED).status()).isEqualTo(DeliveryStatus.DELIVERED);
        // ACCEPTED, PICKED_UP y DELIVERED se anotan para el cliente y para el conductor
        verify(history, org.mockito.Mockito.times(3))
                .record(eq(3L), eq(HistoryType.DELIVERY), anyString(), anyString(), any(), eq("DELIVERY-5"));
        // La ganancia sale con separador de miles, como en el resto de la app
        verify(history).record(eq(3L), eq(HistoryType.DELIVERY), eq("Entregaste el domicilio 5"),
                org.mockito.ArgumentMatchers.endsWith("ganancia $5.000"), any(), eq("DELIVERY-5"));
    }

    @Test
    void onlyDriversAcceptAndOnlyOnce() {
        DeliveryOrder o = pending();
        assertThatThrownBy(() -> move(customer, DeliveryStatus.ACCEPTED))
                .isInstanceOf(ForbiddenOperationException.class);

        move(driver, DeliveryStatus.ACCEPTED);
        assertThatThrownBy(() -> move(otherDriver, DeliveryStatus.ACCEPTED))
                .hasMessageContaining("Otro conductor");
        assertThat(o.getDriver()).isSameAs(driver);
    }

    @Test
    void cannotSkipStatesOrActOnSomeoneElsesDelivery() {
        pending();
        assertThatThrownBy(() -> move(driver, DeliveryStatus.PICKED_UP))
                .isInstanceOf(ForbiddenOperationException.class); // aún no tiene conductor

        move(driver, DeliveryStatus.ACCEPTED);
        assertThatThrownBy(() -> move(driver, DeliveryStatus.DELIVERED))
                .hasMessageContaining("recogido");
        assertThatThrownBy(() -> move(otherDriver, DeliveryStatus.PICKED_UP))
                .isInstanceOf(ForbiddenOperationException.class);
        assertThatThrownBy(() -> move(driver, DeliveryStatus.PENDING))
                .hasMessageContaining("no permitido");
    }

    @Test
    void customerCancelsOnlyWhilePending() {
        pending();
        assertThatThrownBy(() -> move(seller, DeliveryStatus.CANCELLED))
                .isInstanceOf(ForbiddenOperationException.class);

        assertThat(move(customer, DeliveryStatus.CANCELLED).status()).isEqualTo(DeliveryStatus.CANCELLED);
        assertThatThrownBy(() -> move(customer, DeliveryStatus.CANCELLED))
                .hasMessageContaining("espera conductor");
    }

    @Test
    void listsComeFromTheRepository() {
        DeliveryOrder o = pending();
        when(orders.findByStatusOrderByCreatedAtDesc(DeliveryStatus.PENDING)).thenReturn(List.of(o));
        when(orders.findByCustomerIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(o));
        when(orders.findByDriverIdOrderByCreatedAtDesc(3L)).thenReturn(List.of());

        assertThat(service.available()).extracting(DeliveryResponse::id).containsExactly(5L);
        assertThat(service.byCustomer(1L)).hasSize(1);
        assertThat(service.byDriver(3L)).isEmpty();
    }
}
