
package com.sunkku.sistema.kihonsystem.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record CheckoutResponseDTO(

                Long ventaId,
                String comprador,
                String estadoVenta,
                String origen,
                BigDecimal subtotal,
                BigDecimal descuento,
                BigDecimal total,
                LocalDateTime fechaVenta,
                LocalDateTime fechaLimitePago,

                Long pagoId,
                String estadoPago,
                BigDecimal montoPago,
                Long formaPagoId,

                List<DetalleResponseDTO> detalles

) {

        public record DetalleResponseDTO(
                        Long detalleVentaId,
                        String tipo,
                        Long itemId,
                        String nombre,
                        Integer cantidad,
                        BigDecimal precioUnitario,

                        Long promocionId,
                        String promocionNombre,
                        String promocionTipo,
                        BigDecimal promocionValor,

                        BigDecimal descuento,
                        BigDecimal subtotal,
                        List<Long> inscripcionesIds) {
        }
}
