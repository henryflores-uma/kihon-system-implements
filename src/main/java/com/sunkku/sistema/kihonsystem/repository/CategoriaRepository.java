
package com.sunkku.sistema.kihonsystem.repository;

import com.sunkku.sistema.kihonsystem.model.Categoria;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    // Verificar si existe una categoría con determinado nombre
    boolean existsByNombreIgnoreCase(String nombre);

    // Buscar categoría por nombre
    Optional<Categoria> findByNombreIgnoreCase(String nombre);

    // Verificar nombre duplicado excluyendo una categoría
    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Long id);

    // Buscar categorías por nombre
    List<Categoria> findByNombreContainingIgnoreCase(String nombre);

    // Filtrar categorías por estado
    List<Categoria> findByEstadoIgnoreCase(String estado);

    // Listar categorías activas ordenadas alfabéticamente
    List<Categoria> findByEstadoIgnoreCaseOrderByNombreAsc(String estado);
}
