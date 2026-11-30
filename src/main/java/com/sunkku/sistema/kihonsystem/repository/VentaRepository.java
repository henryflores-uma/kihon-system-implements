
package com.sunkku.sistema.kihonsystem.repository;

import com.sunkku.sistema.kihonsystem.model.Venta;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface VentaRepository extends JpaRepository<Venta, Long> {

    // Buscar ventas de un cliente
    List<Venta> findByClienteIdOrderByFechaVentaDesc(Long clienteId);

    // Buscar ventas según su estado
    List<Venta> findByEstadoOrderByFechaVentaDesc(String estado);

    // Buscar ventas según su origen
    List<Venta> findByOrigenOrderByFechaVentaDesc(String origen);

    // Buscar ventas pendientes cuyo plazo de pago haya vencido
    List<Venta> findByEstadoAndFechaLimitePagoLessThanEqual(
            String estado,
            LocalDateTime fecha);

    // Buscar ventas pendientes de un cliente
    List<Venta> findByClienteIdAndEstadoOrderByFechaVentaDesc(
            Long clienteId,
            String estado);

    // Obtener ventas con sus detalles y evitar consultas adicionales
    @Query("""
                SELECT DISTINCT v
                FROM Venta v
                LEFT JOIN FETCH v.detalles
                WHERE v.id = :id
            """)
    Venta buscarVentaConDetalles(@Param("id") Long id);
}
