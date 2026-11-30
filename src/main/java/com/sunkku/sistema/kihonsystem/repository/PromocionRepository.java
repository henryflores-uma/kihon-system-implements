
package com.sunkku.sistema.kihonsystem.repository;

import com.sunkku.sistema.kihonsystem.model.Promocion;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface PromocionRepository extends JpaRepository<Promocion, Long> {

    // Buscar promociones según su estado
    List<Promocion> findByEstadoOrderByFechaCreacionDesc(String estado);

    // Buscar promociones según su alcance
    List<Promocion> findByAlcance(String alcance);

    // Buscar promociones activas dentro de su periodo de vigencia
    List<Promocion> findByEstadoAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(
            String estado,
            LocalDateTime fechaInicio,
            LocalDateTime fechaFin);

    // Buscar promociones por tipo de descuento
    List<Promocion> findByTipoDescuento(String tipoDescuento);

    // Buscar promociones por nombre
    List<Promocion> findByNombreContainingIgnoreCase(String nombre);

    // Buscar promociones creadas por un usuario
    List<Promocion> findByUsuarioCreacionId(Long usuarioId);

    // Verificar si existe una promoción con determinado nombre
    boolean existsByNombreIgnoreCase(String nombre);
}
