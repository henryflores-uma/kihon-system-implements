
package com.sunkku.sistema.kihonsystem.controller;

import com.sunkku.sistema.kihonsystem.dto.CheckoutRequestDTO;
import com.sunkku.sistema.kihonsystem.dto.CheckoutResponseDTO;
import com.sunkku.sistema.kihonsystem.service.CheckoutService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/checkout")
public class CheckoutController {

    private final CheckoutService checkoutService;

    public CheckoutController(CheckoutService checkoutService) {
        this.checkoutService = checkoutService;
    }

    /**
     * Procesar una compra desde el catálogo público.
     */
    @PostMapping
    public ResponseEntity<CheckoutResponseDTO> procesarCompra(
            @Valid @RequestBody CheckoutRequestDTO solicitud) {

        CheckoutResponseDTO respuesta = checkoutService.procesarCompra(solicitud);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(respuesta);
    }
}
