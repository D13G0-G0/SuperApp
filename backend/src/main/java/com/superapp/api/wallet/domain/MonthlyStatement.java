package com.superapp.api.wallet.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

/**
 * Panel financiero de un mes (FR-09), calculado solo con los movimientos de la billetera.
 *
 * <ul>
 *   <li>Ingresos: ventas cobradas (INCOME) y reembolsos (REFUND).</li>
 *   <li>Recargas: dinero que el usuario metió (TOP_UP); no es ganancia, por eso va aparte.</li>
 *   <li>Gastos: compras pagadas (PAYMENT).</li>
 *   <li>Saldo inicial = suma de todo lo anterior al mes; saldo final = inicial + recargas + ingresos − gastos.</li>
 * </ul>
 *
 * Clase pura de dominio: no depende de Spring ni de la base de datos.
 */
public record MonthlyStatement(
        YearMonth month,
        BigDecimal income,
        BigDecimal refunds,
        BigDecimal topUps,
        BigDecimal expenses,
        BigDecimal net,
        BigDecimal openingBalance,
        BigDecimal closingBalance,
        int movements
) {

    /** Lo mínimo de un movimiento que hace falta para el panel. */
    public record Entry(MovementType type, BigDecimal amount, LocalDateTime createdAt) {

        public static Entry of(WalletMovement m) {
            return new Entry(m.getType(), m.getAmount(), m.getCreatedAt());
        }

        BigDecimal signed() {
            return type.isCredit() ? amount : amount.negate();
        }
    }

    public static MonthlyStatement of(YearMonth month, List<Entry> all) {
        LocalDateTime start = month.atDay(1).atStartOfDay();
        LocalDateTime end = month.plusMonths(1).atDay(1).atStartOfDay();

        BigDecimal opening = BigDecimal.ZERO;
        BigDecimal income = BigDecimal.ZERO;
        BigDecimal refunds = BigDecimal.ZERO;
        BigDecimal topUps = BigDecimal.ZERO;
        BigDecimal expenses = BigDecimal.ZERO;
        int count = 0;
        for (Entry e : all) {
            if (e.createdAt().isBefore(start)) {
                opening = opening.add(e.signed());
            } else if (e.createdAt().isBefore(end)) {
                count++;
                switch (e.type()) {
                    case INCOME -> income = income.add(e.amount());
                    case REFUND -> refunds = refunds.add(e.amount());
                    case TOP_UP -> topUps = topUps.add(e.amount());
                    case PAYMENT -> expenses = expenses.add(e.amount());
                }
            }
        }
        // Resultado del mes sin contar recargas: lo que se ganó menos lo que se gastó
        BigDecimal net = income.add(refunds).subtract(expenses);
        BigDecimal closing = opening.add(topUps).add(net);
        return new MonthlyStatement(month, income, refunds, topUps, expenses, net, opening, closing, count);
    }
}
