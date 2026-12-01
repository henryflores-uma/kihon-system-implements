
package com.sunkku.sistema.kihonsystem.repository.reportes;

import com.sunkku.sistema.kihonsystem.model.Producto;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReporteInventarioRepository extends JpaRepository<Producto, Long> {

    // =========================================================
    // 1. STOCK ACTUAL POR PRODUCTO
    // =========================================================
    // Resultado:
    // [0] ID del producto
    // [1] Código
    // [2] Nombre
    // [3] Categoría
    // [4] Stock actual
    // [5] Stock mínimo
    // [6] Estado del producto
    //
    // Ordenado de mayor a menor stock.

    @Query(value = """
            SELECT
                p.id AS producto_id,
                p.codigo,
                p.nombre,
                COALESCE(c.nombre, 'SIN CATEGORÍA') AS categoria,
                p.stock_actual,
                p.stock_minimo,
                p.estado
            FROM productos p
            LEFT JOIN categorias c ON c.id = p.categoria_id
            ORDER BY p.stock_actual DESC, p.nombre ASC
            """, nativeQuery = true)
    List<Object[]> obtenerStockActualPorProducto();

    // =========================================================
    // 2. PRODUCTOS CON STOCK BAJO
    // =========================================================
    // Resultado:
    // [0] ID del producto
    // [1] Código
    // [2] Nombre
    // [3] Stock actual
    // [4] Stock mínimo
    // [5] Diferencia respecto al mínimo
    //
    // Se consideran productos cuyo stock actual es menor
    // o igual al stock mínimo.

    @Query(value = """
            SELECT
                p.id AS producto_id,
                p.codigo,
                p.nombre,
                p.stock_actual,
                p.stock_minimo,
                (p.stock_minimo - p.stock_actual) AS diferencia
            FROM productos p
            WHERE p.stock_actual <= p.stock_minimo
            ORDER BY p.stock_actual ASC, p.nombre ASC
            """, nativeQuery = true)
    List<Object[]> obtenerProductosStockBajo();

    // =========================================================
    // 3. INDICADORES GENERALES DE INVENTARIO
    // =========================================================
    // Resultado:
    // [0] Total de productos registrados
    // [1] Unidades disponibles
    // [2] Productos con stock bajo
    // [3] Productos sin stock
    // [4] Stock mínimo acumulado

    @Query(value = """
            SELECT
                COUNT(p.id) AS total_productos,
                COALESCE(SUM(p.stock_actual), 0) AS unidades_disponibles,

                COUNT(p.id) FILTER (
                    WHERE p.stock_actual <= p.stock_minimo
                ) AS productos_stock_bajo,

                COUNT(p.id) FILTER (
                    WHERE p.stock_actual <= 0
                ) AS productos_sin_stock,

                COALESCE(SUM(p.stock_minimo), 0) AS stock_minimo_acumulado

            FROM productos p
            """, nativeQuery = true)
    List<Object[]> obtenerIndicadoresInventario();

    // =========================================================
    // 4. MOVIMIENTOS DE INVENTARIO POR MES
    // =========================================================
    // Resultado:
    // [0] Periodo (YYYY-MM)
    // [1] Total de entradas
    // [2] Total de salidas
    // [3] Cantidad de ajustes
    //
    // Los ajustes se muestran por separado.
    // No se suman como entradas ni salidas.

    @Query(value = """
            SELECT
                TO_CHAR(DATE_TRUNC('month', m.fecha_movimiento), 'YYYY-MM') AS periodo,

                COALESCE(SUM(
                    CASE
                        WHEN UPPER(m.tipo) = 'ENTRADA'
                        THEN m.cantidad
                        ELSE 0
                    END
                ), 0) AS total_entradas,

                COALESCE(SUM(
                    CASE
                        WHEN UPPER(m.tipo) = 'SALIDA'
                        THEN m.cantidad
                        ELSE 0
                    END
                ), 0) AS total_salidas,

                COUNT(m.id) FILTER (
                    WHERE UPPER(m.tipo) = 'AJUSTE'
                ) AS cantidad_ajustes

            FROM movimientos_inventario m
            WHERE m.fecha_movimiento BETWEEN :fechaInicio AND :fechaFin
            GROUP BY DATE_TRUNC('month', m.fecha_movimiento)
            ORDER BY DATE_TRUNC('month', m.fecha_movimiento) ASC
            """, nativeQuery = true)
    List<Object[]> obtenerMovimientosPorMes(
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin);

    // =========================================================
    // 5. PRODUCTOS CON MAYOR ROTACIÓN
    // =========================================================
    // Resultado:
    // [0] ID del producto
    // [1] Código
    // [2] Nombre
    // [3] Unidades de salida
    // [4] Cantidad de movimientos de salida
    //
    // La rotación se mide por unidades de salida,
    // no por cantidad de movimientos.

    @Query(value = """
            SELECT
                p.id AS producto_id,
                p.codigo,
                p.nombre,
                COALESCE(SUM(m.cantidad), 0) AS unidades_salida,
                COUNT(m.id) AS cantidad_movimientos
            FROM movimientos_inventario m
            INNER JOIN productos p ON p.id = m.producto_id
            WHERE UPPER(m.tipo) = 'SALIDA'
              AND m.fecha_movimiento BETWEEN :fechaInicio AND :fechaFin
            GROUP BY p.id, p.codigo, p.nombre
            ORDER BY unidades_salida DESC, cantidad_movimientos DESC
            """, nativeQuery = true)
    List<Object[]> obtenerProductosMayorRotacion(
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin);

    // =========================================================
    // 6. PRODUCTOS CON MENOR STOCK
    // =========================================================
    // Resultado:
    // [0] ID del producto
    // [1] Código
    // [2] Nombre
    // [3] Stock actual
    // [4] Stock mínimo
    //
    // Ordenado de menor a mayor stock.

    @Query(value = """
            SELECT
                p.id AS producto_id,
                p.codigo,
                p.nombre,
                p.stock_actual,
                p.stock_minimo
            FROM productos p
            ORDER BY p.stock_actual ASC, p.nombre ASC
            """, nativeQuery = true)
    List<Object[]> obtenerProductosMenorStock();

    // =========================================================
    // 7. PRODUCTOS CON MAYOR STOCK
    // =========================================================
    // Resultado:
    // [0] ID del producto
    // [1] Código
    // [2] Nombre
    // [3] Stock actual
    // [4] Stock mínimo
    //
    // Ordenado de mayor a menor stock.

    @Query(value = """
            SELECT
                p.id AS producto_id,
                p.codigo,
                p.nombre,
                p.stock_actual,
                p.stock_minimo
            FROM productos p
            ORDER BY p.stock_actual DESC, p.nombre ASC
            """, nativeQuery = true)
    List<Object[]> obtenerProductosMayorStock();

    // =========================================================
    // 8. RANKING DE MOVIMIENTOS DE SALIDA POR PRODUCTO
    // =========================================================
    // Ordenado de mayor a menor cantidad de unidades salidas.

    @Query(value = """
            SELECT
                p.id AS producto_id,
                p.nombre,
                COALESCE(SUM(m.cantidad), 0) AS unidades_salidas
            FROM movimientos_inventario m
            INNER JOIN productos p ON p.id = m.producto_id
            WHERE UPPER(m.tipo) = 'SALIDA'
              AND m.fecha_movimiento BETWEEN :fechaInicio AND :fechaFin
            GROUP BY p.id, p.nombre
            ORDER BY unidades_salidas DESC
            """, nativeQuery = true)
    List<Object[]> obtenerRankingSalidasPorProducto(
            @Param("fechaInicio") LocalDateTime fechaInicio,
            @Param("fechaFin") LocalDateTime fechaFin);
}
