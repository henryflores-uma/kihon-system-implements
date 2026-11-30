package com.sunkku.sistema.kihonsystem.repository;

import com.sunkku.sistema.kihonsystem.model.Promocion;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PromocionRepository extends JpaRepository<Promocion, Long> {

    // =====================================================
    // LISTAR PROMOCIONES
    // =====================================================

    @EntityGraph(attributePaths = {
            "productos",
            "servicios",
            "categorias"
    })
    List<Promocion> findAllByOrderByFechaCreacionDesc();

    // =====================================================
    // BUSCAR POR ID CON SUS RELACIONES
    // =====================================================

    @EntityGraph(attributePaths = {
            "productos",
            "servicios",
            "categorias",
            "usuarioCreacion"
    })
    Optional<Promocion> findById(Long id);

    // =====================================================
    // BUSCAR POR ESTADO
    // =====================================================

    List<Promocion> findByEstadoOrderByFechaCreacionDesc(
            String estado);

    // =====================================================
    // BUSCAR POR ALCANCE
    // =====================================================

    List<Promocion> findByAlcance(String alcance);

    // =====================================================
    // BUSCAR PROMOCIONES VIGENTES
    // =====================================================

    List<Promocion> findByEstadoAndFechaInicioLessThanEqualAndFechaFinGreaterThanEqual(
            String estado,
            LocalDateTime fechaInicio,
            LocalDateTime fechaFin);

    // =====================================================
    // BUSCAR POR TIPO DE DESCUENTO
    // =====================================================

    List<Promocion> findByTipoDescuento(String tipoDescuento);

    // =====================================================
    // BUSCAR POR NOMBRE
    // =====================================================

    List<Promocion> findByNombreContainingIgnoreCase(
            String nombre);

    // =====================================================
    // BUSCAR POR USUARIO CREADOR
    // =====================================================

    List<Promocion> findByUsuarioCreacionId(Long usuarioId);

    // =====================================================
    // VALIDAR NOMBRE DUPLICADO
    // =====================================================

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(
            String nombre,
            Long id);
}