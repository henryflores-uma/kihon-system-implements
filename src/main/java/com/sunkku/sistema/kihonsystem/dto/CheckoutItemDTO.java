
package com.sunkku.sistema.kihonsystem.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record CheckoutItemDTO(

        @NotNull String tipo,

        @NotNull @Positive Long itemId,

        @NotNull @Positive Integer cantidad,

        @Size(max = 100) List<@NotNull @Valid ParticipanteCheckoutDTO> participantes

) {
}
