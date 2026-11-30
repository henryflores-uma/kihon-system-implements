
package com.sunkku.sistema.kihonsystem.repository;

import com.sunkku.sistema.kihonsystem.model.Rol;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RolRepository extends JpaRepository<Rol, Long> {

    // Buscar un rol por su nombre
    Optional<Rol> findByNombreIgnoreCase(String nombre);

    // Verificar si existe un rol con determinado nombre
    boolean existsByNombreIgnoreCase(String nombre);
}
