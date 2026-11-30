
package com.sunkku.sistema.kihonsystem.repository;

import com.sunkku.sistema.kihonsystem.model.Usuario;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    // Buscar usuario por username incluyendo su rol
    @EntityGraph(attributePaths = "rol")
    Optional<Usuario> findByUsername(String username);

    // Verificar si existe un username
    boolean existsByUsername(String username);

    // Buscar usuarios por estado
    List<Usuario> findByEstadoIgnoreCase(String estado);

    // Buscar usuarios por rol
    List<Usuario> findByRolId(Long rolId);

    // Buscar usuarios asociados a una persona
    Optional<Usuario> findByPersonaId(Long personaId);

    // Verificar si una persona ya tiene una cuenta
    boolean existsByPersonaId(Long personaId);

    // Verificar si un username ya está registrado excluyendo un usuario
    boolean existsByUsernameAndIdNot(String username, Long id);
}
