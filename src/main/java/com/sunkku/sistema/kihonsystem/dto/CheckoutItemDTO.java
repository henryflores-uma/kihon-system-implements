
package com.sunkku.sistema.kihonsystem.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CheckoutItemDTO(

                @NotBlank(message = "El tipo de artículo es obligatorio") @Size(max = 20, message = "El tipo de artículo es demasiado largo") String tipo,

                @NotNull(message = "Debe seleccionar un artículo") @Positive(message = "El identificador del artículo no es válido") Long itemId,

                @NotNull(message = "La cantidad es obligatoria") @Positive(message = "La cantidad debe ser mayor que cero") Integer cantidad,

                @Size(max = 100, message = "No se permiten más de 100 participantes") List<@NotNull @Valid ParticipanteCheckoutDTO> participantes

) {
}
