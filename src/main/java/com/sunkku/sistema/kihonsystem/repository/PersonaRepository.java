
package com.sunkku.sistema.kihonsystem.repository;

import com.sunkku.sistema.kihonsystem.model.Persona;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.List;

public interface PersonaRepository extends JpaRepository<Persona, Long> {

    // Buscar persona por tipo y número de documento
    Optional<Persona> findByTipoDocumentoIdAndNumeroDocumento(
            Long tipoDocumentoId,
            String numeroDocumento);

    // Verificar si ya existe una persona con ese documento
    boolean existsByTipoDocumentoIdAndNumeroDocumento(
            Long tipoDocumentoId,
            String numeroDocumento);

    // Buscar personas por nombre
    List<Persona> findByNombreContainingIgnoreCase(String nombre);

    // Buscar personas por apellido
    List<Persona> findByApellidoContainingIgnoreCase(String apellido);
}
