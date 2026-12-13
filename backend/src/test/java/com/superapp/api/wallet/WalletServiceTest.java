package com.superapp.api.wallet;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import java.math.BigDecimal;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.superapp.api.history.api.IHistory;
import com.superapp.api.wallet.dto.TopUpRequest;
import com.superapp.api.wallet.payment.PaymentMethod;
import com.superapp.api.wallet.payment.PaymentStrategyFactory;
import com.superapp.api.wallet.payment.StripePaymentStrategy;
import com.superapp.api.wallet.repository.WalletAccountRepository;
import com.superapp.api.wallet.repository.WalletMovementRepository;
import com.superapp.api.wallet.service.WalletService;

/** Reglas de la billetera que se revisan antes de tocar la base de datos. */
class WalletServiceTest {

    private final WalletAccountRepository accounts = mock(WalletAccountRepository.class);
    private final WalletService wallet = new WalletService(accounts, mock(WalletMovementRepository.class),
            new PaymentStrategyFactory(List.of(new StripePaymentStrategy())), mock(IHistory.class));

    @Test
    void topUpOverTheLimitIsRejectedBeforeCharging() {
        assertThatThrownBy(() -> wallet.topUp(1L, new TopUpRequest(PaymentMethod.STRIPE, new BigDecimal("5000001"))))
                .hasMessageContaining("La recarga máxima");
        verifyNoInteractions(accounts);
    }

    @Test
    void creditNeedsAType() {
        assertThatThrownBy(() -> wallet.credit(1L, null, BigDecimal.TEN, "x", "y"))
                .hasMessage("El tipo de crédito es obligatorio");
        verifyNoInteractions(accounts);
    }
}
