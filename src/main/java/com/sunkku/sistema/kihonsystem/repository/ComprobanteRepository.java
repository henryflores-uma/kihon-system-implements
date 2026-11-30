
package com.sunkku.sistema.kihonsystem.repository;

import com.sunkku.sistema.kihonsystem.model.Comprobante;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ComprobanteRepository extends JpaRepository<Comprobante, Long> {

    // Buscar el comprobante asociado a una venta
    Optional<Comprobante> findByVentaId(Long ventaId);

    // Buscar un comprobante por su número de boleta
    Optional<Comprobante> findByNumeroBoleta(String numeroBoleta);

    // Buscar comprobantes según su estado
    List<Comprobante> findByEstadoOrderByFechaEmisionDesc(String estado);

    // Consultar comprobantes por serie y correlativo
    Optional<Comprobante> findBySerieAndCorrelativo(
            String serie,
            Long correlativo);

    // Verificar si una venta ya tiene un comprobante
    boolean existsByVentaId(Long ventaId);

    // Verificar si existe un número de boleta
    boolean existsByNumeroBoleta(String numeroBoleta);
}
