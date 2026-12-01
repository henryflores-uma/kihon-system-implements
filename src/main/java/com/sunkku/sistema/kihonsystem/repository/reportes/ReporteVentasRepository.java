
package com.sunkku.sistema.kihonsystem.repository.reportes;

import com.sunkku.sistema.kihonsystem.model.Venta;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReporteVentasRepository extends JpaRepository<Venta, Long> {

        // =========================================================
        // 1. VENTAS AGRUPADAS POR MES
        // =========================================================
        // Resultado:
        // [0] Periodo (YYYY-MM)
        // [1] Cantidad de ventas
        // [2] Importe total vendido
        //
        // Se excluyen las ventas anuladas.
        // Se mantiene el orden cronológico para representar
        // correctamente la evolución mensual en los gráficos.

        @Query(value = """
                        SELECT
                            TO_CHAR(DATE_TRUNC('month', v.fecha_venta), 'YYYY-MM') AS periodo,
                            COUNT(v.id) AS cantidad_ventas,
                            COALESCE(SUM(v.total), 0) AS importe_total
                        FROM ventas v
                        WHERE v.fecha_venta BETWEEN :fechaInicio AND :fechaFin
                          AND UPPER(v.estado) <> 'ANULADA'
                        GROUP BY DATE_TRUNC('month', v.fecha_venta)
                        ORDER BY DATE_TRUNC('month', v.fecha_venta) ASC
                        """, nativeQuery = true)
        List<Object[]> obtenerVentasPorMes(
                        @Param("fechaInicio") LocalDateTime fechaInicio,
                        @Param("fechaFin") LocalDateTime fechaFin);

        // =========================================================
        // 2. PRODUCTOS MÁS VENDIDOS
        // =========================================================
        // Resultado:
        // [0] ID del producto
        // [1] Nombre del producto
        // [2] Cantidad vendida
        // [3] Importe vendido
        //
        // Se utiliza el subtotal neto de cada detalle.
        // El ranking se ordena de mayor a menor cantidad vendida.

        @Query(value = """
                        SELECT
                            p.id AS producto_id,
                            p.nombre AS producto,
                            COALESCE(SUM(d.cantidad), 0) AS cantidad_vendida,
                            COALESCE(SUM(d.subtotal), 0) AS importe_vendido
                        FROM detalle_ventas d
                        INNER JOIN ventas v ON v.id = d.venta_id
                        INNER JOIN productos p ON p.id = d.producto_id
                        WHERE v.fecha_venta BETWEEN :fechaInicio AND :fechaFin
                          AND UPPER(v.estado) <> 'ANULADA'
                        GROUP BY p.id, p.nombre
                        ORDER BY cantidad_vendida DESC, importe_vendido DESC
                        """, nativeQuery = true)
        List<Object[]> obtenerProductosMasVendidos(
                        @Param("fechaInicio") LocalDateTime fechaInicio,
                        @Param("fechaFin") LocalDateTime fechaFin);

        // =========================================================
        // 3. SERVICIOS MÁS VENDIDOS
        // =========================================================
        // Resultado:
        // [0] ID del servicio
        // [1] Nombre del servicio
        // [2] Cantidad vendida
        // [3] Importe vendido
        //
        // El ranking se ordena de mayor a menor cantidad vendida.

        @Query(value = """
                        SELECT
                            s.id AS servicio_id,
                            s.nombre AS servicio,
                            COALESCE(SUM(d.cantidad), 0) AS cantidad_vendida,
                            COALESCE(SUM(d.subtotal), 0) AS importe_vendido
                        FROM detalle_ventas d
                        INNER JOIN ventas v ON v.id = d.venta_id
                        INNER JOIN servicios s ON s.id = d.servicio_id
                        WHERE v.fecha_venta BETWEEN :fechaInicio AND :fechaFin
                          AND UPPER(v.estado) <> 'ANULADA'
                        GROUP BY s.id, s.nombre
                        ORDER BY cantidad_vendida DESC, importe_vendido DESC
                        """, nativeQuery = true)
        List<Object[]> obtenerServiciosMasVendidos(
                        @Param("fechaInicio") LocalDateTime fechaInicio,
                        @Param("fechaFin") LocalDateTime fechaFin);

        // =========================================================
        // 4. INDICADORES GENERALES DE VENTAS
        // =========================================================
        // Resultado:
        // [0] Cantidad total de ventas
        // [1] Importe total vendido
        // [2] Importe promedio por venta
        // [3] Importe de la venta máxima
        // [4] Importe de la venta mínima
        //
        // Se excluyen las ventas anuladas.

        @Query(value = """
                        SELECT
                            COUNT(v.id) AS cantidad_ventas,
                            COALESCE(SUM(v.total), 0) AS importe_total,
                            COALESCE(AVG(v.total), 0) AS importe_promedio,
                            COALESCE(MAX(v.total), 0) AS venta_maxima,
                            COALESCE(MIN(v.total), 0) AS venta_minima
                        FROM ventas v
                        WHERE v.fecha_venta BETWEEN :fechaInicio AND :fechaFin
                          AND UPPER(v.estado) <> 'ANULADA'
                        """, nativeQuery = true)
        List<Object[]> obtenerIndicadoresVentas(
                        @Param("fechaInicio") LocalDateTime fechaInicio,
                        @Param("fechaFin") LocalDateTime fechaFin);

        // =========================================================
        // 5. VENTA DE MAYOR IMPORTE
        // =========================================================
        // Resultado:
        // [0] ID de la venta
        // [1] Fecha de venta
        // [2] Importe total

        @Query(value = """
                        SELECT
                            v.id,
                            v.fecha_venta,
                            v.total
                        FROM ventas v
                        WHERE v.fecha_venta BETWEEN :fechaInicio AND :fechaFin
                          AND UPPER(v.estado) <> 'ANULADA'
                        ORDER BY v.total DESC, v.fecha_venta DESC
                        LIMIT 1
                        """, nativeQuery = true)
        List<Object[]> obtenerVentaMayorImporte(
                        @Param("fechaInicio") LocalDateTime fechaInicio,
                        @Param("fechaFin") LocalDateTime fechaFin);

        // =========================================================
        // 6. VENTA DE MENOR IMPORTE
        // =========================================================
        // Resultado:
        // [0] ID de la venta
        // [1] Fecha de venta
        // [2] Importe total

        @Query(value = """
                        SELECT
                            v.id,
                            v.fecha_venta,
                            v.total
                        FROM ventas v
                        WHERE v.fecha_venta BETWEEN :fechaInicio AND :fechaFin
                          AND UPPER(v.estado) <> 'ANULADA'
                        ORDER BY v.total ASC, v.fecha_venta DESC
                        LIMIT 1
                        """, nativeQuery = true)
        List<Object[]> obtenerVentaMenorImporte(
                        @Param("fechaInicio") LocalDateTime fechaInicio,
                        @Param("fechaFin") LocalDateTime fechaFin);
}
