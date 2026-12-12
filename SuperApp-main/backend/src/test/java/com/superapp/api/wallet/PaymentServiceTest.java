package com.superapp.api.wallet;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.superapp.api.wallet.dto.PaymentRequest;
import com.superapp.api.wallet.dto.PaymentResponse;
import com.superapp.api.wallet.payment.CryptoPaymentStrategy;
import com.superapp.api.wallet.payment.PaymentMethod;
import com.superapp.api.wallet.payment.PaymentStrategyFactory;
import com.superapp.api.wallet.payment.PayPalPaymentStrategy;
import com.superapp.api.wallet.payment.StripePaymentStrategy;
import com.superapp.api.wallet.service.PaymentService;

/** Simulación de pagos con cada proveedor (Strategy), sin Spring ni base de datos. */
class PaymentServiceTest {

    private final PaymentService service = new PaymentService(new PaymentStrategyFactory(List.of(
            new StripePaymentStrategy(), new PayPalPaymentStrategy(), new CryptoPaymentStrategy())));

    @Test
    void stripeChargesItsFeeAndIsSimulated() {
        PaymentResponse r = service.simulatePayment(new PaymentRequest(PaymentMethod.STRIPE, new BigDecimal("100000")));

        assertThat(r.method()).isEqualTo(PaymentMethod.STRIPE);
        assertThat(r.approved()).isTrue();
        assertThat(r.simulated()).isTrue();
        assertThat(r.fee()).isEqualByComparingTo("2900");
        assertThat(r.transactionId()).startsWith("SIM-STRIPE-");
    }

    @Test
    void cryptoBelowTheMinimumIsRejected() {
        PaymentResponse r = service.simulatePayment(new PaymentRequest(PaymentMethod.CRYPTO, new BigDecimal("5000")));

        assertThat(r.approved()).isFalse();
        assertThat(r.message()).isNotBlank();
    }
}
