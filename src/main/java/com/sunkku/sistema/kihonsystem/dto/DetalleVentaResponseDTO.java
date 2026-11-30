package com.sunkku.sistema.kihonsystem.dto;

import java.math.BigDecimal;

public record DetalleVentaResponseDTO(
        Long id,
        String tipo,
        Long itemId,
        String codigo,
        String nombre,
        Integer cantidad,
        BigDecimal precioUnitario,
        BigDecimal descuento,
        BigDecimal subtotal,
        Long promocionId,
        String promocionNombre,
        String promocionTipo,
        BigDecimal promocionValor) {
}