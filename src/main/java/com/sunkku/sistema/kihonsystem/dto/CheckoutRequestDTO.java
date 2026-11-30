
package com.sunkku.sistema.kihonsystem.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CheckoutRequestDTO(

                @NotNull @Valid CompradorDTO comprador,

                @NotEmpty(message = "El carrito no puede estar vacío") List<@NotNull @Valid CheckoutItemDTO> items,

                @NotNull @Positive(message = "La forma de pago no es válida") Long formaPagoId,

                @NotNull @DecimalMin(value = "0.01", message = "El monto inicial debe ser mayor que cero") @Digits(integer = 12, fraction = 2, message = "El monto debe tener como máximo dos decimales") BigDecimal montoPago

) {

        public record CompradorDTO(

                        @NotNull @Positive Long tipoDocumentoId,

                        @NotBlank @Size(max = 30) String numeroDocumento,

                        @NotBlank @Size(max = 150) String nombre,

                        @NotBlank @Size(max = 150) String apellido,

                        @Size(max = 30) String telefono,

                        @Email @Size(max = 150) String correo,

                        LocalDate fechaNacimiento

        ) {
        }
}
