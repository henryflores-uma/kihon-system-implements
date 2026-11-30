package com.sunkku.sistema.kihonsystem.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PagoRequestDTO(

        @NotNull(message = "La venta es obligatoria") @Positive(message = "El ID de la venta debe ser positivo") Long ventaId,

        @NotNull(message = "La forma de pago es obligatoria") @Positive(message = "El ID de la forma de pago debe ser positivo") Long formaPagoId,

        @NotNull(message = "El monto del pago es obligatorio") @DecimalMin(value = "0.01", message = "El monto debe ser mayor que cero") @Digits(integer = 12, fraction = 2, message = "El monto admite hasta dos decimales") BigDecimal monto,

        @Size(max = 150, message = "La referencia no puede superar los 150 caracteres") String referencia

) {
}