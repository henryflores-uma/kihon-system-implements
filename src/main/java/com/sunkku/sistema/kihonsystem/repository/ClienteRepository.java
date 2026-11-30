
package com.sunkku.sistema.kihonsystem.repository;

import com.sunkku.sistema.kihonsystem.model.Cliente;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {

    // Verificar si una persona ya está registrada como cliente
    boolean existsByPersonaId(Long personaId);

    // Buscar cliente mediante el ID de su persona
    Optional<Cliente> findByPersonaId(Long personaId);

    // Buscar cliente por número de documento
    Optional<Cliente> findByPersonaNumeroDocumento(String numeroDocumento);

    // Buscar clientes según su estado
    List<Cliente> findByEstadoIgnoreCase(String estado);

    // Buscar clientes por nombre o apellido
    List<Cliente> findByPersonaNombreContainingIgnoreCaseOrPersonaApellidoContainingIgnoreCase(
            String nombre,
            String apellido);
}
