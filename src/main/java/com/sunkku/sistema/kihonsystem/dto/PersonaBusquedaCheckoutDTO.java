package com.sunkku.sistema.kihonsystem.dto;

import java.time.LocalDate;

public record PersonaBusquedaCheckoutDTO(
        Long tipoDocumentoId,
        String numeroDocumento,
        String nombre,
        String apellido,
        String telefono,
        String correo,
        LocalDate fechaNacimiento) {
}