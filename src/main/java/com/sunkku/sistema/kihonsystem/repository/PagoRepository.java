package com.sunkku.sistema.kihonsystem.repository;

import com.sunkku.sistema.kihonsystem.model.Pago;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PagoRepository extends JpaRepository<Pago, Long> {

    // Obtener todos los pagos de una venta
    List<Pago> findByVentaIdOrderByIdDesc(Long ventaId);

    // Buscar pagos según su estado
    List<Pago> findByEstadoOrderByIdDesc(String estado);

    // Buscar pagos de una venta según su estado
    List<Pago> findByVentaIdAndEstado(Long ventaId, String estado);

    // Obtener pagos de una venta y una forma de pago
    List<Pago> findByVentaIdAndFormaPagoId(Long ventaId, Long formaPagoId);

    // Buscar un pago por su referencia
    Optional<Pago> findByReferencia(String referencia);

    // Verificar si existe un pago con determinada referencia
    boolean existsByReferencia(String referencia);

    // Verificar si una venta tiene pagos confirmados
    boolean existsByVentaIdAndEstado(Long ventaId, String estado);

    // Obtener todos los pagos pendientes de una venta
    List<Pago> findByVentaIdAndEstadoOrderByIdDesc(Long ventaId, String estado);
}