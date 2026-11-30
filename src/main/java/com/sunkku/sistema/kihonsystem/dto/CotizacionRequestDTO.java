
package com.sunkku.sistema.kihonsystem.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record CotizacionRequestDTO(

                @NotEmpty(message = "El carrito no puede estar vacío") List<@NotNull @Valid CheckoutItemDTO> items

) {
}
