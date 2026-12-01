package com.sunkku.sistema.kihonsystem.dto.reportes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ReporteInventarioDTO(
        LocalDate fechaInicio,
        LocalDate fechaFin,

        Indicadores indicadores,

        List<ProductoStock> stockPorProducto,

        List<ProductoStock> productosStockBajo,

        List<MovimientoMensual> movimientosPorMes,

        List<ProductoRotacion> productosMayorRotacion,

        List<ProductoStock> productosMenorStock,

        List<ProductoStock> productosMayorStock) {

    public record Indicadores(
            Long totalProductos,
            Long unidadesDisponibles,
            Long productosStockBajo,
            Long productosSinStock,
            BigDecimal stockMinimoTotal) {
    }

    public record ProductoStock(
            Long productoId,
            String codigo,
            String nombre,
            String categoria,
            Long stockActual,
            Long stockMinimo) {
    }

    public record MovimientoMensual(
            String periodo,
            Long unidadesEntradas,
            Long unidadesSalidas,
            Long cantidadAjustes) {
    }

    public record ProductoRotacion(
            Long productoId,
            String codigo,
            String nombre,
            Long cantidadVendida) {
    }
}