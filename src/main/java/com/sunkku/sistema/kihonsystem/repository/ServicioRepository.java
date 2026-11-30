
package com.sunkku.sistema.kihonsystem.repository;

import com.sunkku.sistema.kihonsystem.model.Servicio;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ServicioRepository extends JpaRepository<Servicio, Long> {

    // Validar códigos duplicados
    boolean existsByCodigoIgnoreCase(String codigo);

    boolean existsByCodigoIgnoreCaseAndIdNot(String codigo, Long id);

    // Buscar servicio por código
    Optional<Servicio> findByCodigoIgnoreCase(String codigo);

    // Buscar servicios por nombre
    List<Servicio> findByNombreContainingIgnoreCase(String nombre);

    // Filtrar servicios por categoría
    List<Servicio> findByCategoriaId(Long categoriaId);

    // Filtrar servicios por estado
    List<Servicio> findByEstadoIgnoreCase(String estado);

    // Buscar servicios activos
    List<Servicio> findByEstadoIgnoreCaseOrderByNombreAsc(String estado);

    // Contar servicios por categoría
    @Query("""
            SELECT s.categoria.id, COUNT(s)
            FROM Servicio s
            GROUP BY s.categoria.id
            """)
    List<Object[]> contarServiciosPorCategoria();

    // Buscar servicios por nombre o código
    @Query("""
            SELECT s
            FROM Servicio s
            WHERE LOWER(s.nombre) LIKE LOWER(CONCAT('%', :termino, '%'))
               OR LOWER(s.codigo) LIKE LOWER(CONCAT('%', :termino, '%'))
            """)
    List<Servicio> buscarPorNombreOCodigo(
            @Param("termino") String termino);

    // Buscar servicios por categoría y estado
    List<Servicio> findByCategoriaIdAndEstadoIgnoreCase(
            Long categoriaId,
            String estado);

    // Buscar servicio aplicando bloqueo pesimista
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT s
            FROM Servicio s
            WHERE s.id = :id
            """)
    Optional<Servicio> buscarPorIdConBloqueo(
            @Param("id") Long id);
}
