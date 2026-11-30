package com.sunkku.sistema.kihonsystem.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PagoResponseDTO(
        Long id,
        Long ventaId,
        Long formaPagoId,
        BigDecimal monto,
        LocalDateTime fechaPago,
        String referencia,
        String estado,
        LocalDateTime fechaConfirmacion) {
}