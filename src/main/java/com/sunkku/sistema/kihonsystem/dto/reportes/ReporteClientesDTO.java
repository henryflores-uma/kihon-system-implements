
package com.sunkku.sistema.kihonsystem.dto.reportes;

import java.time.LocalDate;
import java.util.List;

public record ReporteClientesDTO(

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
        // NUEVOS CLIENTES POR MES
        // =====================================================
        List<ClienteMensual> clientesPorMes,

        // =====================================================
        // FRECUENCIA DE COMPRA
        // =====================================================
        List<ClientePorFrecuenciaCompra> clientesPorFrecuenciaCompra,

       // =====================================================
        // DISTRIBUCIÓN POR GÉNERO
        // =====================================================
        List<ClientePorGenero> clientesPorGenero,

        // =====================================================
        // DISTRIBUCIÓN POR ESTADO
        // =====================================================
        List<ClientePorEstado> clientesPorEstado,

        // =====================================================
        // MESES DESTACADOS
        // =====================================================
        MesDestacado mesMayorRegistro,
        MesDestacado mesMenorRegistro,

        // =====================================================
        // RANKING MENSUAL
        // =====================================================
        List<ClienteMensual> rankingMensual

) {

    // =========================================================
    // INDICADORES GENERALES
    // =========================================================
    public record Indicadores(
            Long totalClientes,
            Long clientesActivos,
            Long clientesInactivos,
            Long nuevosClientes
    ) {
    }

    // =========================================================
    // CLIENTES REGISTRADOS POR MES
    // =========================================================
    public record ClienteMensual(
            String periodo,
            Long cantidadClientes
    ) {
    }

    // =========================================================
    // FRECUENCIA DE COMPRA
    // =========================================================
    public record ClientePorFrecuenciaCompra(
            String frecuencia,
            Long cantidadClientes
    ) {
    }

    // =========================================================
    // DISTRIBUCIÓN POR GÉNERO
    // =========================================================
    public record ClientePorGenero(
            String genero,
            Long cantidadClientes
    ) {
    }

    // =========================================================
    // DISTRIBUCIÓN POR ESTADO
    // =========================================================
    public record ClientePorEstado(
            String estado,
            Long cantidadClientes
    ) {
    }

    // =========================================================
    // MES CON MAYOR O MENOR REGISTRO
    // =========================================================
    public record MesDestacado(
            String periodo,
            Long cantidadClientes
    ) {
    }


}
