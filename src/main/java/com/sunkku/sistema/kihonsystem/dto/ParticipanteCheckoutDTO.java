
package com.sunkku.sistema.kihonsystem.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ParticipanteCheckoutDTO(

        @NotNull Boolean mismoComprador,

        @Positive Long tipoDocumentoId,

        @Size(max = 30) String numeroDocumento,

        @Size(max = 150) String nombre,

        @Size(max = 150) String apellido,

        @Size(max = 30) String telefono,

        @Email @Size(max = 150) String correo,

        LocalDate fechaNacimiento

) {
}
