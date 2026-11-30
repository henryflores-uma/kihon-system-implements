
package com.sunkku.sistema.kihonsystem.repository;

import com.sunkku.sistema.kihonsystem.model.ConfiguracionSistema;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ConfiguracionSistemaRepository
        extends JpaRepository<ConfiguracionSistema, Long> {

    // Buscar una configuración por su clave
    Optional<ConfiguracionSistema> findByClave(String clave);

    // Verificar si existe una configuración
    boolean existsByClave(String clave);
}
