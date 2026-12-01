
package com.sunkku.sistema.kihonsystem.repository.reportes;

import com.sunkku.sistema.kihonsystem.model.Inscripcion;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReporteInscripcionesRepository extends JpaRepository<Inscripcion, Long> {

    // =========================================================
    // 1. INSCRIPCIONES REGISTRADAS POR MES
    // =========================================================

    @Query(value = """
            SELECT
                TO_CHAR(DATE_TRUNC('month', i.fecha_inscripcion), 'YYYY-MM') AS periodo,
                COUNT(i.id) AS cantidad_inscripciones
            FROM inscripciones i
            WHERE i.fecha_inscripcion BETWEEN :fechaInicio AND :fechaFin
            GROUP BY DATE_TRUNC('month', i.fecha_inscripcion)
            ORDER BY DATE_TRUNC('month', i.fecha_inscripcion) ASC
            """, nativeQuery = true)
    List<Object[]> obtenerInscripcionesPorMes(
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin);

    // =========================================================
    // 2. INSCRIPCIONES AGRUPADAS POR SERVICIO
    // =========================================================

    @Query(value = """
            SELECT
                s.id AS servicio_id,
                s.nombre AS servicio,
                COUNT(i.id) AS cantidad_inscripciones
            FROM inscripciones i
            INNER JOIN detalle_ventas d ON d.id = i.detalle_venta_id
            INNER JOIN servicios s ON s.id = d.servicio_id
            WHERE i.fecha_inscripcion BETWEEN :fechaInicio AND :fechaFin
            GROUP BY s.id, s.nombre
            ORDER BY cantidad_inscripciones DESC, s.nombre ASC
            """, nativeQuery = true)
    List<Object[]> obtenerInscripcionesPorServicio(
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin);

    // =========================================================
    // 3. INSCRIPCIONES AGRUPADAS POR ESTADO
    // =========================================================

    @Query(value = """
            SELECT
                COALESCE(
                    NULLIF(TRIM(UPPER(i.estado)), ''),
                    'SIN ESTADO'
                ) AS estado,
                COUNT(i.id) AS cantidad_inscripciones
            FROM inscripciones i
            WHERE i.fecha_inscripcion BETWEEN :fechaInicio AND :fechaFin
            GROUP BY
                COALESCE(
                    NULLIF(TRIM(UPPER(i.estado)), ''),
                    'SIN ESTADO'
                )
            ORDER BY cantidad_inscripciones DESC, estado ASC
            """, nativeQuery = true)
    List<Object[]> obtenerInscripcionesPorEstado(
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin);

    // =========================================================
    // 4. INDICADORES GENERALES DE INSCRIPCIONES
    // =========================================================
    // [0] Total
    // [1] Confirmadas
    // [2] Pendientes
    // [3] Canceladas
    // [4] Vencidas
    // [5] Otras
    // [6] Porcentaje de confirmación

    @Query(value = """
            SELECT
                COUNT(i.id) AS total_inscripciones,

                COUNT(i.id) FILTER (
                    WHERE TRIM(UPPER(i.estado)) = 'CONFIRMADA'
                ) AS confirmadas,

                COUNT(i.id) FILTER (
                    WHERE TRIM(UPPER(i.estado)) = 'PENDIENTE'
                ) AS pendientes,

                COUNT(i.id) FILTER (
                    WHERE TRIM(UPPER(i.estado)) = 'CANCELADA'
                ) AS canceladas,

                COUNT(i.id) FILTER (
                    WHERE TRIM(UPPER(i.estado)) = 'VENCIDA'
                ) AS vencidas,

                COUNT(i.id) FILTER (
                    WHERE TRIM(UPPER(COALESCE(i.estado, ''))) NOT IN (
                        'CONFIRMADA',
                        'PENDIENTE',
                        'CANCELADA',
                        'VENCIDA'
                    )
                ) AS otras,

                COALESCE(
                    ROUND(
                        COUNT(i.id) FILTER (
                            WHERE TRIM(UPPER(i.estado)) = 'CONFIRMADA'
                        ) * 100.0 / NULLIF(COUNT(i.id), 0),
                        2
                    ),
                    0
                ) AS porcentaje_confirmacion

            FROM inscripciones i
            WHERE i.fecha_inscripcion BETWEEN :fechaInicio AND :fechaFin
            """, nativeQuery = true)
    List<Object[]> obtenerIndicadoresInscripciones(
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin);

    // =========================================================
    // 5. MES CON MAYOR CANTIDAD DE INSCRIPCIONES
    // =========================================================

    @Query(value = """
            SELECT
                TO_CHAR(DATE_TRUNC('month', i.fecha_inscripcion), 'YYYY-MM') AS periodo,
                COUNT(i.id) AS cantidad_inscripciones
            FROM inscripciones i
            WHERE i.fecha_inscripcion BETWEEN :fechaInicio AND :fechaFin
            GROUP BY DATE_TRUNC('month', i.fecha_inscripcion)
            ORDER BY cantidad_inscripciones DESC,
                     DATE_TRUNC('month', i.fecha_inscripcion) DESC
            LIMIT 1
            """, nativeQuery = true)
    List<Object[]> obtenerMesConMasInscripciones(
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin);

    // =========================================================
    // 6. MES CON MENOR CANTIDAD DE INSCRIPCIONES
    // =========================================================

    @Query(value = """
            SELECT
                TO_CHAR(DATE_TRUNC('month', i.fecha_inscripcion), 'YYYY-MM') AS periodo,
                COUNT(i.id) AS cantidad_inscripciones
            FROM inscripciones i
            WHERE i.fecha_inscripcion BETWEEN :fechaInicio AND :fechaFin
            GROUP BY DATE_TRUNC('month', i.fecha_inscripcion)
            ORDER BY cantidad_inscripciones ASC,
                     DATE_TRUNC('month', i.fecha_inscripcion) DESC
            LIMIT 1
            """, nativeQuery = true)
    List<Object[]> obtenerMesConMenosInscripciones(
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin);

    // =========================================================
    // 7. RANKING DE SERVICIOS CON MÁS INSCRIPCIONES
    // =========================================================

    @Query(value = """
            SELECT
                s.id AS servicio_id,
                s.nombre AS servicio,
                COUNT(i.id) AS cantidad_inscripciones
            FROM inscripciones i
            INNER JOIN detalle_ventas d ON d.id = i.detalle_venta_id
            INNER JOIN servicios s ON s.id = d.servicio_id
            WHERE i.fecha_inscripcion BETWEEN :fechaInicio AND :fechaFin
            GROUP BY s.id, s.nombre
            ORDER BY cantidad_inscripciones DESC, s.nombre ASC
            """, nativeQuery = true)
    List<Object[]> obtenerRankingServicios(
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin);
}
