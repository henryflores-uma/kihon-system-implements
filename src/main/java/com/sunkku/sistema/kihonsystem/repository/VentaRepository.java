package com.sunkku.sistema.kihonsystem.repository;

import com.sunkku.sistema.kihonsystem.model.Venta;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface VentaRepository extends JpaRepository<Venta, Long> {

        // Buscar ventas de un cliente.
        List<Venta> findByClienteIdOrderByFechaVentaDesc(Long clienteId);

        // Buscar ventas según su estado.
        List<Venta> findByEstadoOrderByFechaVentaDesc(String estado);

        // Buscar ventas según su origen.
        List<Venta> findByOrigenOrderByFechaVentaDesc(String origen);

        // Buscar ventas pendientes cuyo plazo de pago haya vencido.
        List<Venta> findByEstadoAndFechaLimitePagoLessThanEqual(
                        String estado,
                        LocalDateTime fecha);

        // Buscar ventas pendientes de un cliente.
        List<Venta> findByClienteIdAndEstadoOrderByFechaVentaDesc(
                        Long clienteId,
                        String estado);

        // Buscar una venta con sus detalles.
        @Query("""
                        SELECT DISTINCT v
                        FROM Venta v
                        LEFT JOIN FETCH v.detalles
                        WHERE v.id = :id
                        """)
        Optional<Venta> buscarVentaConDetalles(@Param("id") Long id);

        // Buscar una venta aplicando bloqueo pesimista.
        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("""
                        SELECT v
                        FROM Venta v
                        WHERE v.id = :id
                        """)
        Optional<Venta> buscarPorIdConBloqueo(@Param("id") Long id);
}