package com.sunkku.sistema.kihonsystem.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record VentaResponseDTO(
        Long id,
        LocalDateTime fechaVenta,
        String estado,
        String origen,
        BigDecimal subtotal,
        BigDecimal descuento,
        BigDecimal total,
        LocalDateTime fechaLimitePago,
        CompradorVentaDTO comprador,
        List<DetalleVentaResponseDTO> detalles) {
}