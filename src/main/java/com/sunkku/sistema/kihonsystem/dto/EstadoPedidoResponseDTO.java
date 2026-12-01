
package com.sunkku.sistema.kihonsystem.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record EstadoPedidoResponseDTO(

                Long ventaId,
                String comprador,
                String estadoVenta,
                String estadoPago,
                BigDecimal subtotal,
                BigDecimal descuento,
                BigDecimal total,
                BigDecimal totalPagado,
                BigDecimal saldoPendiente,
                String formaPago,
                String instruccionesPago,
                LocalDateTime fechaVenta,
                LocalDateTime fechaLimitePago,
                List<DetalleEstadoDTO> detalles

) {

        public record DetalleEstadoDTO(
                        String nombre,
                        Integer cantidad,
                        BigDecimal precioUnitario,
                        BigDecimal descuento,
                        BigDecimal subtotal) {
        }
}
