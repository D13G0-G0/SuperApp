package com.superapp.api.logistics;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.superapp.api.logistics.domain.RouteFee;
import com.superapp.api.logistics.domain.RouteFee.Quote;

/** Costo del domicilio según la ruta, sin base de datos ni servidor. */
class RouteFeeTest {

    @Test
    void sellerToCustomerOfTheSeedData() {
        // Carrera 7 # 72-41 (calle 72, carrera 7) → Calle 45 # 30-12 (calle 45, carrera 30): 27 + 23 = 50 cuadras
        Quote q = RouteFee.quote("Carrera 7 # 72-41, Bogotá, Bogotá, Colombia", "Calle 45 # 30-12, Bogotá, Colombia");

        assertThat(q.distanceKm()).isEqualByComparingTo("5.0");
        assertThat(q.fee()).isEqualByComparingTo("7000"); // 3.000 + 800 × 5
    }

    @Test
    void shortRouteNeverGoesBelowTheMinimum() {
        Quote q = RouteFee.quote("Calle 45 # 30-20", "Calle 45 # 31-10");

        assertThat(q.distanceKm()).isEqualByComparingTo("0.1");
        assertThat(q.fee()).isEqualByComparingTo(RouteFee.MIN_FEE);
    }

    @Test
    void feeIsRoundedUpToTheHundred() {
        // 20 + 13 = 33 cuadras = 3,3 km → 3.000 + 2.640 = 5.640 → 5.700
        Quote q = RouteFee.quote("Calle 10 # 10-10", "Calle 30 # 23-10");

        assertThat(q.distanceKm()).isEqualByComparingTo("3.3");
        assertThat(q.fee()).isEqualByComparingTo("5700");
    }

    @Test
    void southCrossesCalleZero() {
        // Calle 20 sur → Calle 20 norte: 40 cuadras, misma carrera
        Quote q = RouteFee.quote("Calle 20 Sur # 10-15", "Calle 20 # 10-15");

        assertThat(q.distanceKm()).isEqualByComparingTo("4.0");
        assertThat(q.fee()).isEqualByComparingTo("6200");
    }

    @Test
    void longRouteAcrossTheCity() {
        // Calle 170 # 9-10 → Calle 80 Sur # 72-30 (Bosa): 250 + 63 = 313 cuadras = 31,3 km
        Quote q = RouteFee.quote("Calle 170 # 9-10", "Calle 80 Sur # 72-30");

        assertThat(q.distanceKm()).isEqualByComparingTo("31.3");
        assertThat(q.fee()).isEqualByComparingTo("28100"); // 3.000 + 25.040 = 28.040 → 28.100
    }

    @Test
    void sameAddressCostsTheMinimum() {
        Quote q = RouteFee.quote("Calle 45 # 30-12", "Calle 45 # 30-12");

        assertThat(q.distanceKm()).isEqualByComparingTo("0");
        assertThat(q.fee()).isEqualByComparingTo(RouteFee.MIN_FEE);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
            "Cra 30 # 45-12            | 4.6",
            "KR 30 No. 45-12           | 4.6",
            "Calle 45A Bis # 30-12     | 4.6",
            "Avenida Calle 45 # 30-12  | 4.6",
            "Diagonal 45 # 30-12       | 4.6",
            "Transversal 30 # 45-12    | 4.6",
            "Calle 45 # 30B-12         | 4.6",
    })
    void understandsCommonAddressForms(String address, String expectedKm) {
        // Punto de referencia: calle 45 con carrera 16 Este
        Quote q = RouteFee.quote("Calle 45 # 16-10 Este", address);

        assertThat(q.distanceKm()).isEqualByComparingTo(expectedKm);
    }

    @ParameterizedTest
    @CsvSource(nullValues = "NULL", value = {
            "Droguería de la 45",
            "Centro comercial Andino",
            "NULL",
            "Calle sin número",
    })
    void unknownAddressFallsBackToTheMinimum(String pickup) {
        Quote q = RouteFee.quote(pickup, "Calle 45 # 30-12");

        assertThat(q.distanceKm()).isNull();
        assertThat(q.fee()).isEqualByComparingTo(RouteFee.MIN_FEE);
    }
}
