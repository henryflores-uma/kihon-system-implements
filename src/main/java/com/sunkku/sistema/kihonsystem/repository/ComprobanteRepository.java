
package com.sunkku.sistema.kihonsystem.repository;

import com.sunkku.sistema.kihonsystem.model.Comprobante;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ComprobanteRepository extends JpaRepository<Comprobante, Long> {

    Optional<Comprobante> findByVentaId(Long ventaId);

    Optional<Comprobante> findByNumeroBoleta(String numeroBoleta);

    List<Comprobante> findByEstadoOrderByFechaEmisionDesc(String estado);

    Optional<Comprobante> findBySerieAndCorrelativo(
            String serie,
            Long correlativo);

    boolean existsByVentaId(Long ventaId);

    boolean existsByNumeroBoleta(String numeroBoleta);
}
