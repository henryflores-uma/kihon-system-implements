
package com.sunkku.sistema.kihonsystem.controller;

import com.sunkku.sistema.kihonsystem.dto.CheckoutRequestDTO;
import com.sunkku.sistema.kihonsystem.dto.CheckoutResponseDTO;
import com.sunkku.sistema.kihonsystem.dto.CotizacionRequestDTO;
import com.sunkku.sistema.kihonsystem.dto.CotizacionResponseDTO;
import com.sunkku.sistema.kihonsystem.dto.EstadoPedidoResponseDTO;
import com.sunkku.sistema.kihonsystem.service.CheckoutService;
import com.sunkku.sistema.kihonsystem.service.SeguimientoService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/checkout")
public class CheckoutController {

    private final CheckoutService checkoutService;
    private final SeguimientoService seguimientoService;

    public CheckoutController(
            CheckoutService checkoutService,
            SeguimientoService seguimientoService) {

        this.checkoutService = checkoutService;
        this.seguimientoService = seguimientoService;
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

    /**
     * Cotizar el carrito sin registrar la compra.
     */
    @PostMapping("/cotizar")
    public ResponseEntity<CotizacionResponseDTO> cotizar(
            @Valid @RequestBody CotizacionRequestDTO solicitud) {

        CotizacionResponseDTO respuesta = checkoutService.cotizar(
                solicitud.items());

        return ResponseEntity.ok(respuesta);
    }

    /**
     * Consultar públicamente el estado de un pedido.
     */
    @GetMapping("/estado")
    public ResponseEntity<EstadoPedidoResponseDTO> consultarEstado(
            @RequestParam Long ventaId,
            @RequestParam String numeroDocumento) {

        EstadoPedidoResponseDTO respuesta = seguimientoService.consultar(
                ventaId,
                numeroDocumento);

        return ResponseEntity.ok(respuesta);
    }
}
