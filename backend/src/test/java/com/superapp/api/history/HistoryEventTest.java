package com.superapp.api.history;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

import com.superapp.api.history.api.HistoryType;
import com.superapp.api.history.domain.HistoryEvent;

/** Reglas de un registro del historial (FR-08) sin base de datos. */
class HistoryEventTest {

    @Test
    void keepsTheDataAndTheTime() {
        HistoryEvent e = new HistoryEvent(1L, HistoryType.SALE, "Vendiste una silla", "Pedido 7",
                new BigDecimal("50000"), "ORDER-7");

        assertThat(e.getUserId()).isEqualTo(1L);
        assertThat(e.getType()).isEqualTo(HistoryType.SALE);
        assertThat(e.getDetail()).isEqualTo("Pedido 7");
        assertThat(e.getReference()).isEqualTo("ORDER-7");
        assertThat(e.getCreatedAt()).isNotNull();
    }

    @Test
    void optionalFieldsMayBeEmpty() {
        HistoryEvent e = new HistoryEvent(1L, HistoryType.DELIVERY, "Domicilio", null, null, null);

        assertThat(e.getDetail()).isNull();
        assertThat(e.getAmount()).isNull();
        assertThat(e.getReference()).isNull();
    }

    @Test
    void longTextIsCutToTheColumnSize() {
        HistoryEvent e = new HistoryEvent(1L, HistoryType.WALLET, "t".repeat(300), "d".repeat(600), null,
                "r".repeat(150));

        assertThat(e.getTitle()).hasSize(255);
        assertThat(e.getDetail()).hasSize(500);
        assertThat(e.getReference()).hasSize(100);
    }

    @Test
    void userTypeAndTitleAreRequired() {
        assertThatThrownBy(() -> new HistoryEvent(null, HistoryType.SALE, "x", null, null, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new HistoryEvent(1L, null, "x", null, null, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new HistoryEvent(1L, HistoryType.SALE, null, null, null, null))
                .hasMessageContaining("título");
        assertThatThrownBy(() -> new HistoryEvent(1L, HistoryType.SALE, "  ", null, null, null))
                .hasMessageContaining("título");
    }
}
