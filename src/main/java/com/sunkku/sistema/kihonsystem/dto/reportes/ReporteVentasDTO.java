
package com.sunkku.sistema.kihonsystem.dto.reportes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record ReporteVentasDTO(

        // Período consultado
        LocalDate fechaInicio,
        LocalDate fechaFin,

        // Indicadores generales
        Indicadores indicadores,

        // Evolución mensual
        List<VentaMensual> ventasPorMes,

        // Rankings
        List<ProductoVendido> productosMasVendidos,
        List<ServicioVendido> serviciosMasVendidos,

        // Venta máxima y mínima
        VentaDestacada ventaMayor,
        VentaDestacada ventaMenor

) {

    public record Indicadores(
            Long cantidadVentas,
            BigDecimal importeTotal,
            BigDecimal importePromedio,
            BigDecimal ventaMaxima,
            BigDecimal ventaMinima) {
    }

    public record VentaMensual(
            String periodo,
            Long cantidadVentas,
            BigDecimal importeTotal) {
    }

    public record ProductoVendido(
            Long productoId,
            String nombre,
            Long cantidadVendida,
            BigDecimal importeVendido) {
    }

    public record ServicioVendido(
            Long servicioId,
            String nombre,
            Long cantidadVendida,
            BigDecimal importeVendido) {
    }

    public record VentaDestacada(
            Long ventaId,
            LocalDateTime fechaVenta,
            BigDecimal importe) {
    }
}
