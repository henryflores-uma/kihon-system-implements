package com.sunkku.sistema.kihonsystem.repository;

import com.sunkku.sistema.kihonsystem.model.Inscripcion;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface InscripcionRepository extends JpaRepository<Inscripcion, Long> {

        // Buscar inscripciones de una persona
        List<Inscripcion> findByPersonaIdOrderByFechaInscripcionDesc(Long personaId);

        // Buscar inscripciones de un detalle de venta
        List<Inscripcion> findByDetalleVentaId(Long detalleVentaId);

        // Buscar inscripciones pendientes de un detalle de venta
        List<Inscripcion> findByDetalleVentaIdAndEstado(
                        Long detalleVentaId,
                        String estado);

        // Buscar inscripciones según su estado
        List<Inscripcion> findByEstadoOrderByFechaInscripcionDesc(String estado);

        // Buscar inscripciones pendientes de una persona
        List<Inscripcion> findByPersonaIdAndEstado(Long personaId, String estado);

        // Buscar inscripciones pendientes cuyo plazo haya vencido
        List<Inscripcion> findByEstadoAndFechaLimitePagoLessThanEqual(
                        String estado,
                        LocalDateTime fecha);

        // Contar inscripciones activas de un servicio
        long countByDetalleVentaServicioIdAndEstadoIn(
                        Long servicioId,
                        List<String> estados);

        // Verificar si una persona ya está inscrita en un detalle de venta
        boolean existsByDetalleVentaIdAndPersonaId(Long detalleVentaId, Long personaId);
}