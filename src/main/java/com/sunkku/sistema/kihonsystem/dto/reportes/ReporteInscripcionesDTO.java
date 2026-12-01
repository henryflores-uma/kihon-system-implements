
package com.sunkku.sistema.kihonsystem.dto.reportes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ReporteInscripcionesDTO(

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
        // EVOLUCIÓN MENSUAL
        // =====================================================
        List<InscripcionMensual> inscripcionesPorMes,

        // =====================================================
        // DISTRIBUCIÓN POR SERVICIO
        // =====================================================
        List<InscripcionPorServicio> inscripcionesPorServicio,

        // =====================================================
        // DISTRIBUCIÓN POR ESTADO
        // =====================================================
        List<InscripcionPorEstado> inscripcionesPorEstado,

        // =====================================================
        // MESES DESTACADOS
        // =====================================================
        MesDestacado mesMayorRegistro,
        MesDestacado mesMenorRegistro,

        // =====================================================
        // RANKING DE SERVICIOS
        // =====================================================
        List<InscripcionPorServicio> rankingServicios

) {

    // =========================================================
    // INDICADORES GENERALES
    // =========================================================
    public record Indicadores(
            Long totalInscripciones,
            Long inscripcionesConfirmadas,
            Long inscripcionesPendientes,
            Long inscripcionesCanceladas,
            Long inscripcionesVencidas,
            Long otrasInscripciones,
            BigDecimal porcentajeConfirmacion) {
    }

    // =========================================================
    // INSCRIPCIONES POR MES
    // =========================================================
    public record InscripcionMensual(
            String periodo,
            Long cantidadInscripciones) {
    }

    // =========================================================
    // INSCRIPCIONES POR SERVICIO
    // =========================================================
    public record InscripcionPorServicio(
            Long servicioId,
            String nombreServicio,
            Long cantidadInscripciones) {
    }

    // =========================================================
    // INSCRIPCIONES POR ESTADO
    // =========================================================
    public record InscripcionPorEstado(
            String estado,
            Long cantidadInscripciones) {
    }

    // =========================================================
    // MES CON MAYOR O MENOR REGISTRO
    // =========================================================
    public record MesDestacado(
            String periodo,
            Long cantidadInscripciones) {
    }
}
