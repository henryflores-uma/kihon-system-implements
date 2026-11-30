
package com.sunkku.sistema.kihonsystem.repository;

import com.sunkku.sistema.kihonsystem.model.MovimientoInventario;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MovimientoInventarioRepository
        extends JpaRepository<MovimientoInventario, Long> {

    // Historial de movimientos de un producto
    List<MovimientoInventario> findByProductoIdOrderByFechaMovimientoDesc(
            Long productoId);

    // Buscar movimientos por tipo
    List<MovimientoInventario> findByTipoOrderByFechaMovimientoDesc(
            String tipo);

    // Buscar movimientos realizados por un usuario
    List<MovimientoInventario> findByUsuarioIdOrderByFechaMovimientoDesc(
            Long usuarioId);

    // Buscar movimientos asociados a una venta
    List<MovimientoInventario> findByVentaId(Long ventaId);

    // Buscar movimientos según su origen
    List<MovimientoInventario> findByOrigenOrderByFechaMovimientoDesc(
            String origen);

    // Consultar movimientos de un producto y tipo específico
    List<MovimientoInventario> findByProductoIdAndTipoOrderByFechaMovimientoDesc(
            Long productoId,
            String tipo);
}
