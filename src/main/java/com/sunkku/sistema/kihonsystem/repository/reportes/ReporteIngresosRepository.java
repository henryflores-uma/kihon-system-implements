
package com.sunkku.sistema.kihonsystem.repository.reportes;

import com.sunkku.sistema.kihonsystem.model.Pago;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReporteIngresosRepository extends JpaRepository<Pago, Long> {

    // =========================================================
    // 1. INGRESOS AGRUPADOS POR MES
    // =========================================================
    // Resultado:
    // [0] Periodo (YYYY-MM)
    // [1] Cantidad de pagos confirmados
    // [2] Importe total recaudado

    @Query(value = """
            SELECT
                TO_CHAR(DATE_TRUNC('month', p.fecha_confirmacion), 'YYYY-MM') AS periodo,
                COUNT(p.id) AS cantidad_pagos,
                COALESCE(SUM(p.monto), 0) AS importe_total
            FROM pagos p
            WHERE p.estado = 'CONFIRMADO'
              AND p.fecha_confirmacion BETWEEN :fechaInicio AND :fechaFin
            GROUP BY DATE_TRUNC('month', p.fecha_confirmacion)
            ORDER BY DATE_TRUNC('month', p.fecha_confirmacion) ASC
            """, nativeQuery = true)
    List<Object[]> obtenerIngresosPorMes(
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin);

    // =========================================================
    // 2. INGRESOS POR FORMA DE PAGO
    // =========================================================
    // Resultado:
    // [0] ID de la forma de pago
    // [1] Nombre de la forma de pago
    // [2] Cantidad de pagos
    // [3] Importe recaudado

    @Query(value = """
            SELECT
                fp.id AS forma_pago_id,
                fp.nombre AS forma_pago,
                COUNT(p.id) AS cantidad_pagos,
                COALESCE(SUM(p.monto), 0) AS importe_recaudado
            FROM pagos p
            INNER JOIN formas_pago fp ON fp.id = p.forma_pago_id
            WHERE p.estado = 'CONFIRMADO'
              AND p.fecha_confirmacion BETWEEN :fechaInicio AND :fechaFin
            GROUP BY fp.id, fp.nombre
            ORDER BY importe_recaudado DESC, cantidad_pagos DESC
            """, nativeQuery = true)
    List<Object[]> obtenerIngresosPorFormaPago(
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin);

    // =========================================================
    // 3. INDICADORES GENERALES DE INGRESOS
    // =========================================================
    // Resultado:
    // [0] Cantidad de pagos confirmados
    // [1] Importe total recaudado
    // [2] Importe promedio por pago
    // [3] Pago de mayor importe
    // [4] Pago de menor importe

    @Query(value = """
            SELECT
                COUNT(p.id) AS cantidad_pagos,
                COALESCE(SUM(p.monto), 0) AS importe_total,
                COALESCE(AVG(p.monto), 0) AS importe_promedio,
                COALESCE(MAX(p.monto), 0) AS pago_maximo,
                COALESCE(MIN(p.monto), 0) AS pago_minimo
            FROM pagos p
            WHERE p.estado = 'CONFIRMADO'
              AND p.fecha_confirmacion BETWEEN :fechaInicio AND :fechaFin
            """, nativeQuery = true)
    List<Object[]> obtenerIndicadoresIngresos(
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin);

    // =========================================================
    // 4. PAGO DE MAYOR IMPORTE
    // =========================================================
    // Resultado:
    // [0] ID del pago
    // [1] ID de la venta
    // [2] Fecha de confirmación
    // [3] Importe
    // [4] Forma de pago

    @Query(value = """
            SELECT
                p.id,
                p.venta_id,
                p.fecha_confirmacion,
                p.monto,
                fp.nombre
            FROM pagos p
            INNER JOIN formas_pago fp ON fp.id = p.forma_pago_id
            WHERE p.estado = 'CONFIRMADO'
              AND p.fecha_confirmacion BETWEEN :fechaInicio AND :fechaFin
            ORDER BY p.monto DESC, p.fecha_confirmacion DESC
            LIMIT 1
            """, nativeQuery = true)
    List<Object[]> obtenerPagoMayorImporte(
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin);

    // =========================================================
    // 5. PAGO DE MENOR IMPORTE
    // =========================================================
    // Resultado:
    // [0] ID del pago
    // [1] ID de la venta
    // [2] Fecha de confirmación
    // [3] Importe
    // [4] Forma de pago

    @Query(value = """
            SELECT
                p.id,
                p.venta_id,
                p.fecha_confirmacion,
                p.monto,
                fp.nombre
            FROM pagos p
            INNER JOIN formas_pago fp ON fp.id = p.forma_pago_id
            WHERE p.estado = 'CONFIRMADO'
              AND p.fecha_confirmacion BETWEEN :fechaInicio AND :fechaFin
            ORDER BY p.monto ASC, p.fecha_confirmacion DESC
            LIMIT 1
            """, nativeQuery = true)
    List<Object[]> obtenerPagoMenorImporte(
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin);

    // =========================================================
    // 6. RANKING DE FORMAS DE PAGO
    // =========================================================
    // Ordenado de mayor a menor importe recaudado.

    @Query(value = """
            SELECT
                fp.nombre AS forma_pago,
                COALESCE(SUM(p.monto), 0) AS importe_recaudado
            FROM pagos p
            INNER JOIN formas_pago fp ON fp.id = p.forma_pago_id
            WHERE p.estado = 'CONFIRMADO'
              AND p.fecha_confirmacion BETWEEN :fechaInicio AND :fechaFin
            GROUP BY fp.id, fp.nombre
            ORDER BY importe_recaudado DESC
            """, nativeQuery = true)
    List<Object[]> obtenerRankingFormasPago(
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin);
}
