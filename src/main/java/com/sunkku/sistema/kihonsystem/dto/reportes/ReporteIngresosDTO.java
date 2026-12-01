
package com.sunkku.sistema.kihonsystem.dto.reportes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record ReporteIngresosDTO(

        // =====================================================
        // PERÍODO CONSULTADO
        // =====================================================
        LocalDate fechaInicio,
        LocalDate fechaFin,

        // =====================================================
        // INDICADORES GENERALES
        // =====================================================
        Indicadores indicadores,

        // =====================================================
        // EVOLUCIÓN MENSUAL DE INGRESOS
        // =====================================================
        List<IngresoMensual> ingresosPorMes,

        // =====================================================
        // DISTRIBUCIÓN Y RANKING POR FORMA DE PAGO
        // =====================================================
        List<IngresoPorFormaPago> ingresosPorFormaPago,

        // =====================================================
        // PAGO DE MAYOR Y MENOR IMPORTE
        // =====================================================
        PagoDestacado pagoMayor,
        PagoDestacado pagoMenor

) {

    // =========================================================
    // INDICADORES GENERALES
    // =========================================================
    public record Indicadores(
            Long cantidadPagos,
            BigDecimal importeTotal,
            BigDecimal importePromedio,
            BigDecimal pagoMaximo,
            BigDecimal pagoMinimo) {
    }

    // =========================================================
    // INGRESOS AGRUPADOS POR MES
    // =========================================================
    public record IngresoMensual(
            String periodo,
            Long cantidadPagos,
            BigDecimal importeTotal) {
    }

    // =========================================================
    // INGRESOS POR FORMA DE PAGO
    // =========================================================
    public record IngresoPorFormaPago(
            Long formaPagoId,
            String formaPago,
            Long cantidadPagos,
            BigDecimal importeRecaudado) {
    }

    // =========================================================
    // PAGO DESTACADO
    // =========================================================
    public record PagoDestacado(
            Long pagoId,
            Long ventaId,
            LocalDateTime fechaConfirmacion,
            BigDecimal importe,
            String formaPago) {
    }
}
