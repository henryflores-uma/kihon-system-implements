package com.sunkku.sistema.kihonsystem.repository;

import com.sunkku.sistema.kihonsystem.model.Venta;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface VentaRepository extends JpaRepository<Venta, Long> {

        // =========================================================
        // CONSULTAS GENERALES
        // =========================================================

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

        // =========================================================
        // CONSULTAS ADMINISTRATIVAS
        // =========================================================

        // Listar ventas con comprador y detalles.
        @Query("""
                        SELECT DISTINCT v
                        FROM Venta v
                        LEFT JOIN FETCH v.cliente c
                        LEFT JOIN FETCH c.persona p
                        LEFT JOIN FETCH p.tipoDocumento
                        LEFT JOIN FETCH v.detalles d
                        LEFT JOIN FETCH d.producto
                        LEFT JOIN FETCH d.servicio
                        ORDER BY v.fechaVenta DESC
                        """)
        List<Venta> listarVentasConComprador();

        // Filtrar ventas por estado incluyendo comprador y detalles.
        @Query("""
                        SELECT DISTINCT v
                        FROM Venta v
                        LEFT JOIN FETCH v.cliente c
                        LEFT JOIN FETCH c.persona p
                        LEFT JOIN FETCH p.tipoDocumento
                        LEFT JOIN FETCH v.detalles d
                        LEFT JOIN FETCH d.producto
                        LEFT JOIN FETCH d.servicio
                        WHERE UPPER(v.estado) = UPPER(:estado)
                        ORDER BY v.fechaVenta DESC
                        """)
        List<Venta> listarVentasPorEstadoConComprador(
                        @Param("estado") String estado);

        // Buscar una venta con comprador, detalles y artículos.
        @Query("""
                        SELECT DISTINCT v
                        FROM Venta v
                        LEFT JOIN FETCH v.cliente c
                        LEFT JOIN FETCH c.persona p
                        LEFT JOIN FETCH p.tipoDocumento
                        LEFT JOIN FETCH v.detalles d
                        LEFT JOIN FETCH d.producto
                        LEFT JOIN FETCH d.servicio
                        WHERE v.id = :id
                        """)
        Optional<Venta> buscarVentaCompleta(
                        @Param("id") Long id);

        // =========================================================
        // CONSULTA ORIGINAL DE DETALLES
        // =========================================================

        // Buscar una venta con sus detalles.
        @Query("""
                        SELECT DISTINCT v
                        FROM Venta v
                        LEFT JOIN FETCH v.detalles
                        WHERE v.id = :id
                        """)
        Optional<Venta> buscarVentaConDetalles(
                        @Param("id") Long id);

        // =========================================================
        // BLOQUEO PESIMISTA
        // =========================================================

        // Buscar una venta aplicando bloqueo pesimista.
        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("""
                        SELECT v
                        FROM Venta v
                        WHERE v.id = :id
                        """)
        Optional<Venta> buscarPorIdConBloqueo(
                        @Param("id") Long id);
}