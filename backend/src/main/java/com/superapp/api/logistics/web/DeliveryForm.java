package com.superapp.api.logistics.web;

import java.math.BigDecimal;

import com.superapp.api.logistics.dto.CreateDeliveryRequest;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Formulario web de "Pedir domicilio" (pedido libre). Cada campo inválido trae su propio mensaje. */
public record DeliveryForm(
        @NotBlank(message = "Escribe qué necesitas que te lleven")
        @Size(max = 150, message = "El título no puede superar 150 caracteres")
        String title,

        @Size(max = 1000, message = "El detalle no puede superar 1000 caracteres")
        String description,

        @NotBlank(message = "Indica dónde se debe recoger el pedido")
        @Size(max = 300, message = "La dirección de recogida no puede superar 300 caracteres")
        String pickupAddress,

        @NotNull(message = "Indica el valor del pedido")
        @DecimalMin(value = "0.01", message = "El valor debe ser mayor que 0")
        @Digits(integer = 10, fraction = 2, message = "El valor no es válido")
        BigDecimal price
) {

    public static DeliveryForm empty() {
        return new DeliveryForm("", "", "", null);
    }

    public CreateDeliveryRequest toRequest() {
        return new CreateDeliveryRequest(null, title, description, pickupAddress, price);
    }
}
