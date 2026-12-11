package com.superapp.api.wallet;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.superapp.api.wallet.domain.MonthlyStatement;
import com.superapp.api.wallet.domain.MonthlyStatement.Entry;
import com.superapp.api.wallet.domain.MovementType;

/** Panel financiero mensual (FR-09) sin base de datos ni servidor. */
class MonthlyStatementTest {

    private static final YearMonth DEC = YearMonth.of(2026, 12);

    private static Entry e(MovementType type, String amount, String when) {
        return new Entry(type, new BigDecimal(amount), LocalDateTime.parse(when));
    }

    private final List<Entry> movements = List.of(
            e(MovementType.TOP_UP, "100000", "2026-11-20T10:00"),   // noviembre: saldo 100.000
            e(MovementType.PAYMENT, "30000", "2026-11-25T18:30"),   // noviembre: saldo 70.000
            e(MovementType.TOP_UP, "50000", "2026-12-01T00:00"),    // primer instante de diciembre
            e(MovementType.PAYMENT, "45000", "2026-12-05T12:00"),
            e(MovementType.INCOME, "80000", "2026-12-07T09:15"),
            e(MovementType.REFUND, "15000", "2026-12-09T16:40"),
            e(MovementType.PAYMENT, "10000", "2026-12-31T23:59:59"), // último instante de diciembre
            e(MovementType.INCOME, "999999", "2027-01-01T00:00"));   // enero: no cuenta

    @Test
    void sumsOnlyTheMovementsOfTheMonth() {
        MonthlyStatement s = MonthlyStatement.of(DEC, movements);

        assertThat(s.month()).isEqualTo(DEC);
        assertThat(s.movements()).isEqualTo(5);
        assertThat(s.topUps()).isEqualByComparingTo("50000");
        assertThat(s.expenses()).isEqualByComparingTo("55000");
        assertThat(s.income()).isEqualByComparingTo("80000");
        assertThat(s.refunds()).isEqualByComparingTo("15000");
    }

    @Test
    void netLeavesTopUpsOutAndBalancesChain() {
        MonthlyStatement s = MonthlyStatement.of(DEC, movements);

        assertThat(s.net()).isEqualByComparingTo("40000");            // 80.000 + 15.000 − 55.000
        assertThat(s.openingBalance()).isEqualByComparingTo("70000");  // lo que quedó en noviembre
        assertThat(s.closingBalance()).isEqualByComparingTo("160000"); // 70.000 + 50.000 + 40.000
    }

    @Test
    void closingOfOneMonthIsOpeningOfTheNext() {
        MonthlyStatement nov = MonthlyStatement.of(YearMonth.of(2026, 11), movements);
        MonthlyStatement dec = MonthlyStatement.of(DEC, movements);

        assertThat(nov.openingBalance()).isEqualByComparingTo("0");
        assertThat(nov.net()).isEqualByComparingTo("-30000");
        assertThat(nov.closingBalance()).isEqualByComparingTo(dec.openingBalance());
    }

    @Test
    void emptyMonthKeepsTheBalance() {
        MonthlyStatement oct = MonthlyStatement.of(YearMonth.of(2026, 10), movements);
        MonthlyStatement feb = MonthlyStatement.of(YearMonth.of(2027, 2), movements);

        assertThat(oct.movements()).isZero();
        assertThat(oct.closingBalance()).isEqualByComparingTo("0");
        assertThat(feb.movements()).isZero();
        assertThat(feb.net()).isEqualByComparingTo("0");
        assertThat(feb.openingBalance()).isEqualByComparingTo(feb.closingBalance());
    }

    @Test
    void noMovementsAtAll() {
        MonthlyStatement s = MonthlyStatement.of(DEC, List.of());

        assertThat(s.closingBalance()).isEqualByComparingTo("0");
        assertThat(s.movements()).isZero();
    }
}
