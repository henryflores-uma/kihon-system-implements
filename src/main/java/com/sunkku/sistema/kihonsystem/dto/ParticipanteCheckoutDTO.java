
package com.sunkku.sistema.kihonsystem.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record ParticipanteCheckoutDTO(

                @NotNull(message = "Debe indicar si el participante es el comprador") Boolean mismoComprador,

                @Positive(message = "El tipo de documento no es válido") Long tipoDocumentoId,

                @Size(max = 30, message = "El número de documento es demasiado largo") String numeroDocumento,

                @Size(max = 150, message = "El nombre es demasiado largo") String nombre,

                @Size(max = 150, message = "El apellido es demasiado largo") String apellido,

                @Size(max = 30, message = "El teléfono es demasiado largo") String telefono,

                @Email(message = "El correo electrónico no es válido") @Size(max = 150, message = "El correo es demasiado largo") String correo,

                LocalDate fechaNacimiento

) {
}
