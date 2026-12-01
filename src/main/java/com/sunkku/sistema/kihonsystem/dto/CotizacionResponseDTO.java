
package com.sunkku.sistema.kihonsystem.dto;

import java.math.BigDecimal;
import java.util.List;

public record CotizacionResponseDTO(

                BigDecimal subtotal,
                BigDecimal descuento,
                BigDecimal total,
                List<ItemCotizacionDTO> items

) {

        public record ItemCotizacionDTO(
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
                        BigDecimal subtotal) {
        }
}
