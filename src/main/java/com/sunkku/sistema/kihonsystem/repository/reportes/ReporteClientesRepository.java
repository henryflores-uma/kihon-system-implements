package com.sunkku.sistema.kihonsystem.repository.reportes;

import com.sunkku.sistema.kihonsystem.model.Cliente;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReporteClientesRepository extends JpaRepository<Cliente, Long> {

    // =========================================================
    // 1. NUEVOS CLIENTES REGISTRADOS POR MES
    // =========================================================
    // Resultado:
    // [0] Periodo (YYYY-MM)
    // [1] Cantidad de clientes registrados

    @Query(value = """
            SELECT
                TO_CHAR(DATE_TRUNC('month', c.fecha_registro), 'YYYY-MM') AS periodo,
                COUNT(c.id) AS cantidad_clientes
            FROM clientes c
            WHERE c.fecha_registro BETWEEN :fechaInicio AND :fechaFin
            GROUP BY DATE_TRUNC('month', c.fecha_registro)
            ORDER BY DATE_TRUNC('month', c.fecha_registro) ASC
            """, nativeQuery = true)
    List<Object[]> obtenerClientesPorMes(
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin);

    // Cantidad de clientes según las unidades compradas en ventas completadas durante el período.
    @Query(value = """
            WITH compras_por_cliente AS (
                SELECT v.cliente_id, SUM(d.cantidad) AS unidades
                FROM ventas v
                INNER JOIN detalle_ventas d ON d.venta_id = v.id
                WHERE v.fecha_venta BETWEEN :fechaInicio AND :fechaFin
                  AND UPPER(v.estado) = 'COMPLETADA'
                  AND v.cliente_id IS NOT NULL
                GROUP BY v.cliente_id
                HAVING SUM(d.cantidad) > 0
            )
            SELECT grupos.frecuencia, COUNT(c.unidades)
            FROM (VALUES (1, '1 unidad'), (2, '2 a 3 unidades'), (3, '4 o más unidades'))
                AS grupos(orden, frecuencia)
            LEFT JOIN compras_por_cliente c
                ON grupos.orden = CASE WHEN c.unidades = 1 THEN 1
                                       WHEN c.unidades BETWEEN 2 AND 3 THEN 2
                                       ELSE 3 END
            GROUP BY grupos.orden, grupos.frecuencia
            ORDER BY grupos.orden
            """, nativeQuery = true)
    List<Object[]> obtenerClientesPorFrecuenciaCompra(
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin);

    @Query(value = """
            SELECT COALESCE(NULLIF(TRIM(UPPER(p.genero)), ''), 'NO ESPECIFICADO'), COUNT(c.id)
            FROM clientes c
            INNER JOIN personas p ON p.id = c.persona_id
            WHERE c.fecha_registro <= :fechaFin
            GROUP BY 1
            ORDER BY 2 DESC, 1
            """, nativeQuery = true)
    List<Object[]> obtenerClientesPorGenero(@Param("fechaFin") LocalDateTime fechaFin);

    // =========================================================
    // 3. DISTRIBUCIÓN DE CLIENTES POR ESTADO
    // =========================================================
    // Resultado:
    // [0] Estado
    // [1] Cantidad de clientes
    //
    // Se consideran los clientes registrados hasta la fecha final.

    @Query(value = """
            SELECT
                COALESCE(NULLIF(TRIM(UPPER(c.estado)), ''), 'SIN ESTADO') AS estado,
                COUNT(c.id) AS cantidad_clientes
            FROM clientes c
            WHERE c.fecha_registro <= :fechaFin
            GROUP BY
                COALESCE(NULLIF(TRIM(UPPER(c.estado)), ''), 'SIN ESTADO')
            ORDER BY cantidad_clientes DESC
            """, nativeQuery = true)
    List<Object[]> obtenerClientesPorEstado(
            @Param("fechaFin") LocalDateTime fechaFin);

    // =========================================================
    // 4. INDICADORES GENERALES DE CLIENTES
    // =========================================================
    // Resultado:
    // [0] Total de clientes registrados hasta fecha final
    // [1] Clientes activos hasta fecha final
    // [2] Clientes inactivos hasta fecha final
    // [3] Nuevos clientes durante el período
    //
    // Se considera inactivo cualquier estado distinto de ACTIVO.

    @Query(value = """
            SELECT
                COUNT(c.id) AS total_clientes,
                COUNT(c.id) FILTER (
                    WHERE UPPER(c.estado) = 'ACTIVO'
                ) AS clientes_activos,
                COUNT(c.id) FILTER (
                    WHERE UPPER(c.estado) <> 'ACTIVO'
                       OR c.estado IS NULL
                ) AS clientes_inactivos,
                COUNT(c.id) FILTER (
                    WHERE c.fecha_registro BETWEEN :fechaInicio AND :fechaFin
                ) AS nuevos_clientes
            FROM clientes c
            WHERE c.fecha_registro <= :fechaFin
            """, nativeQuery = true)
    List<Object[]> obtenerIndicadoresClientes(
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin);

    // =========================================================
    // 5. MES CON MAYOR CANTIDAD DE NUEVOS CLIENTES
    // =========================================================
    // Resultado:
    // [0] Periodo (YYYY-MM)
    // [1] Cantidad de clientes registrados

    @Query(value = """
            SELECT
                TO_CHAR(DATE_TRUNC('month', c.fecha_registro), 'YYYY-MM') AS periodo,
                COUNT(c.id) AS cantidad_clientes
            FROM clientes c
            WHERE c.fecha_registro BETWEEN :fechaInicio AND :fechaFin
            GROUP BY DATE_TRUNC('month', c.fecha_registro)
            ORDER BY cantidad_clientes DESC,
                     DATE_TRUNC('month', c.fecha_registro) DESC
            LIMIT 1
            """, nativeQuery = true)
    List<Object[]> obtenerMesConMasClientes(
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin);

    // =========================================================
    // 6. MES CON MENOR CANTIDAD DE NUEVOS CLIENTES
    // =========================================================
    // Solo se consideran meses con registros.
    // Los meses sin registros se completarán en el servicio.

    @Query(value = """
            SELECT
                TO_CHAR(DATE_TRUNC('month', c.fecha_registro), 'YYYY-MM') AS periodo,
                COUNT(c.id) AS cantidad_clientes
            FROM clientes c
            WHERE c.fecha_registro BETWEEN :fechaInicio AND :fechaFin
            GROUP BY DATE_TRUNC('month', c.fecha_registro)
            ORDER BY cantidad_clientes ASC,
                     DATE_TRUNC('month', c.fecha_registro) DESC
            LIMIT 1
            """, nativeQuery = true)
    List<Object[]> obtenerMesConMenosClientes(
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin);

    // =========================================================
    // 7. RANKING MENSUAL DE NUEVOS CLIENTES
    // =========================================================
    // Ordenado de mayor a menor cantidad de registros.

    @Query(value = """
            SELECT
                TO_CHAR(DATE_TRUNC('month', c.fecha_registro), 'YYYY-MM') AS periodo,
                COUNT(c.id) AS cantidad_clientes
            FROM clientes c
            WHERE c.fecha_registro BETWEEN :fechaInicio AND :fechaFin
            GROUP BY DATE_TRUNC('month', c.fecha_registro)
            ORDER BY cantidad_clientes DESC,
                     DATE_TRUNC('month', c.fecha_registro) DESC
            """, nativeQuery = true)
    List<Object[]> obtenerRankingMensualClientes(
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin);

    // =========================================================
    // 8. CLIENTES SEGÚN UNIDADES COMPRADAS EN EL PERÍODO
    // =========================================================
    // Resultado:
    // [0] Rango de frecuencia ('1 unidad', '2 a 3 unidades', '4 o más unidades')
    // [1] Cantidad de clientes
    //
    // Considera ventas completadas dentro del rango de fechas.

    @Query(value = """
            WITH compras_por_cliente AS (
                SELECT v.cliente_id, SUM(d.cantidad) AS unidades
                FROM ventas v
                INNER JOIN detalle_ventas d ON d.venta_id = v.id
                WHERE v.fecha_venta BETWEEN :fechaInicio AND :fechaFin
                  AND UPPER(v.estado) = 'COMPLETADA'
                  AND v.cliente_id IS NOT NULL
                GROUP BY v.cliente_id
                HAVING SUM(d.cantidad) > 0
            )
            SELECT grupos.frecuencia, COUNT(c.unidades)
            FROM (VALUES (1, '1 unidad'), (2, '2 a 3 unidades'), (3, '4 o más unidades'))
                AS grupos(orden, frecuencia)
            LEFT JOIN compras_por_cliente c
                ON grupos.orden = CASE WHEN c.unidades = 1 THEN 1
                                       WHEN c.unidades BETWEEN 2 AND 3 THEN 2
                                       ELSE 3 END
            GROUP BY grupos.orden, grupos.frecuencia
            ORDER BY grupos.orden
            """, nativeQuery = true)
    List<Object[]> obtenerClientesPorFrecuenciaCompra(
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin);
}