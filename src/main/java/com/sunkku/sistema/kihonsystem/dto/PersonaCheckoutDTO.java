
package com.sunkku.sistema.kihonsystem.dto;

import java.time.LocalDate;

public record PersonaCheckoutDTO(
        Long id,
        Long tipoDocumentoId,
        String tipoDocumento,
        String numeroDocumento,
        String nombre,
        String apellido,
        String telefono,
        String correo,
        LocalDate fechaNacimiento) {
}
