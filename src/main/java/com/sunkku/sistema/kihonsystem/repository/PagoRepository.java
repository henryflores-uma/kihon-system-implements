
package com.sunkku.sistema.kihonsystem.repository;

import com.sunkku.sistema.kihonsystem.model.Pago;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    // =========================================================
    // CONSULTAS GENERALES
    // =========================================================

    // Obtener todos los pagos con sus relaciones principales
    @Override
    @EntityGraph(attributePaths = { "venta", "formaPago" })
    List<Pago> findAll();

    // Buscar un pago por ID con sus relaciones principales
    @Override
    @EntityGraph(attributePaths = { "venta", "formaPago" })
    Optional<Pago> findById(Long id);

    // =========================================================
    // CONSULTAS POR VENTA
    // =========================================================

    // Obtener todos los pagos de una venta
    @EntityGraph(attributePaths = { "venta", "formaPago" })
    List<Pago> findByVentaIdOrderByIdDesc(Long ventaId);

    // Buscar pagos de una venta según su estado
    @EntityGraph(attributePaths = { "venta", "formaPago" })
    List<Pago> findByVentaIdAndEstado(
            Long ventaId,
            String estado);

    // Obtener pagos de una venta y una forma de pago
    @EntityGraph(attributePaths = { "venta", "formaPago" })
    List<Pago> findByVentaIdAndFormaPagoId(
            Long ventaId,
            Long formaPagoId);

    // Obtener todos los pagos pendientes de una venta
    @EntityGraph(attributePaths = { "venta", "formaPago" })
    List<Pago> findByVentaIdAndEstadoOrderByIdDesc(
            Long ventaId,
            String estado);

    // =========================================================
    // CONSULTAS POR ESTADO
    // =========================================================

    // Buscar pagos según su estado
    @EntityGraph(attributePaths = { "venta", "formaPago" })
    List<Pago> findByEstadoOrderByIdDesc(String estado);

    // =========================================================
    // CONSULTAS POR REFERENCIA
    // =========================================================

    // Buscar un pago por su referencia
    Optional<Pago> findByReferencia(String referencia);

    // Verificar si existe un pago con determinada referencia
    boolean existsByReferencia(String referencia);

    // =========================================================
    // VALIDACIONES
    // =========================================================

    // Verificar si una venta tiene pagos con determinado estado
    boolean existsByVentaIdAndEstado(
            Long ventaId,
            String estado);
}
