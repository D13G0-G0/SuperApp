package com.superapp.api.logistics.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Costo del domicilio según la ruta (Sprint 2: reemplaza los $5.000 fijos del Sprint 1).
 *
 * <p>Las direcciones de Bogotá forman una cuadrícula: "Calle 45 # 30-12" queda en la calle 45 con la
 * carrera 30, y "Carrera 7 # 72-41" en la carrera 7 con la calle 72. La ruta se mide en cuadras, como la
 * recorre un vehículo por las calles (sin atravesar manzanas): |Δcalle| + |Δcarrera|.
 *
 * <p>Tarifa = $3.000 de arranque + $800 por km, redondeada hacia arriba a la centena, con un mínimo de
 * $5.000 (lo que se pagaba antes). Si alguna de las dos direcciones no está en la cuadrícula (otra ciudad,
 * texto libre), se cobra el mínimo y la distancia queda vacía.
 *
 * <p>Clase pura de dominio: no depende de Spring ni de la base de datos.
 */
public final class RouteFee {

    public static final BigDecimal MIN_FEE = new BigDecimal("5000");
    static final BigDecimal BASE_FEE = new BigDecimal("3000");
    static final BigDecimal FEE_PER_KM = new BigDecimal("800");
    // shortcut: 100 m por cuadra en toda la ciudad; un servicio de mapas daría la distancia real
    static final BigDecimal KM_PER_BLOCK = new BigDecimal("0.1");

    /** Distancia de la ruta en km (null si no se pudo calcular) y lo que se cobra. */
    public record Quote(BigDecimal distanceKm, BigDecimal fee) {
    }

    private static final String NUM = "(\\d{1,3})(?:\\s*[a-z]\\b)?(?:\\s*bis\\b)?(?:\\s*[a-z]\\b)?";
    private static final Pattern ADDRESS = Pattern.compile(
            "^\\s*(avenida calle|av\\.? calle|calle|cll|cl|ac|diagonal|dg"
                    + "|avenida carrera|av\\.? carrera|carrera|cra|kra|kr|cr|ak|transversal|tv)\\.?\\s*"
                    + NUM + "[^#n]*(?:#|no\\.?|n°|numero)\\s*" + NUM + "\\s*-\\s*\\d+");
    private static final Pattern SOUTH = Pattern.compile("\\bsur\\b");
    private static final Pattern EAST = Pattern.compile("\\beste\\b");

    private RouteFee() {
    }

    public static Quote quote(String pickupAddress, String deliveryAddress) {
        int[] from = gridPoint(pickupAddress);
        int[] to = gridPoint(deliveryAddress);
        if (from == null || to == null) {
            return new Quote(null, MIN_FEE);
        }
        int blocks = Math.abs(from[0] - to[0]) + Math.abs(from[1] - to[1]);
        BigDecimal km = KM_PER_BLOCK.multiply(BigDecimal.valueOf(blocks)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal fee = BASE_FEE.add(FEE_PER_KM.multiply(km))
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.CEILING)
                .multiply(BigDecimal.valueOf(100));
        return new Quote(km, fee.max(MIN_FEE));
    }

    /**
     * Punto de la cuadrícula {calle, carrera}. Las calles "Sur" y las carreras "Este" van en negativo.
     * Devuelve null si la dirección no tiene la forma "Tipo N # N-N".
     */
    static int[] gridPoint(String address) {
        if (address == null) {
            return null;
        }
        String a = Normalizer.normalize(address, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
        Matcher m = ADDRESS.matcher(a);
        if (!m.find()) {
            return null;
        }
        boolean onCalle = !m.group(1).matches(".*(carrera|cra|kra|kr|cr|ak|transversal|tv)");
        int first = Integer.parseInt(m.group(2));
        int second = Integer.parseInt(m.group(3));
        int calle = onCalle ? first : second;
        int carrera = onCalle ? second : first;
        // Solo la parte de la dirección (antes de ", Bogotá, ...") decide si es sur o este
        String street = a.split(",")[0];
        if (SOUTH.matcher(street).find()) {
            calle = -calle;
        }
        if (EAST.matcher(street).find()) {
            carrera = -carrera;
        }
        return new int[] {calle, carrera};
    }
}
