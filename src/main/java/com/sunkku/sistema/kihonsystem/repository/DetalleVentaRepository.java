
package com.sunkku.sistema.kihonsystem.repository;

import com.sunkku.sistema.kihonsystem.model.DetalleVenta;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DetalleVentaRepository extends JpaRepository<DetalleVenta, Long> {

    // Obtener todos los detalles de una venta
    List<DetalleVenta> findByVentaId(Long ventaId);

    // Obtener detalles correspondientes a un producto
    List<DetalleVenta> findByProductoId(Long productoId);

    // Obtener detalles correspondientes a un servicio
    List<DetalleVenta> findByServicioId(Long servicioId);

    // Obtener detalles asociados a una promoción
    List<DetalleVenta> findByPromocionId(Long promocionId);

    // Obtener detalles de una venta ordenados por ID
    List<DetalleVenta> findByVentaIdOrderByIdAsc(Long ventaId);

    // Contar unidades vendidas de un producto
    long countByProductoId(Long productoId);

    // Contar unidades contratadas de un servicio
    long countByServicioId(Long servicioId);
}
