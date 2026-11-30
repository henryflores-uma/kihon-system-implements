
package com.sunkku.sistema.kihonsystem.controller;

import com.sunkku.sistema.kihonsystem.dto.PagoRequestDTO;
import com.sunkku.sistema.kihonsystem.dto.PagoResponseDTO;

import com.sunkku.sistema.kihonsystem.model.FormaPago;
import com.sunkku.sistema.kihonsystem.model.Pago;
import com.sunkku.sistema.kihonsystem.model.Venta;

import com.sunkku.sistema.kihonsystem.service.PagoService;

import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pagos")
public class PagoController {

        private final PagoService pagoService;

        public PagoController(PagoService pagoService) {
                this.pagoService = pagoService;
        }

        // =========================================================
        // CONSULTAS
        // =========================================================

        // Listar todos los pagos
        @GetMapping
        public ResponseEntity<List<PagoResponseDTO>> listarTodas() {

                List<PagoResponseDTO> respuesta = pagoService.listarTodas()
                                .stream()
                                .map(this::convertirDTO)
                                .toList();

                return ResponseEntity.ok(respuesta);
        }

        // Buscar un pago por ID
        @GetMapping("/{id}")
        public ResponseEntity<PagoResponseDTO> buscarPorId(
                        @PathVariable Long id) {

                Pago pago = pagoService.buscarPorId(id)
                                .orElseThrow(() -> new EntityNotFoundException(
                                                "Pago no encontrado"));

                return ResponseEntity.ok(convertirDTO(pago));
        }

        // Listar pagos asociados a una venta
        @GetMapping("/venta/{ventaId}")
        public ResponseEntity<List<PagoResponseDTO>> listarPorVenta(
                        @PathVariable Long ventaId) {

                List<PagoResponseDTO> respuesta = pagoService.listarPorVenta(ventaId)
                                .stream()
                                .map(this::convertirDTO)
                                .toList();

                return ResponseEntity.ok(respuesta);
        }

        // =========================================================
        // SALDOS
        // =========================================================

        // Consultar total pagado
        @GetMapping("/venta/{ventaId}/total-pagado")
        public ResponseEntity<BigDecimal> calcularTotalPagado(
                        @PathVariable Long ventaId) {

                return ResponseEntity.ok(
                                pagoService.calcularTotalPagado(ventaId));
        }

        // Consultar saldo pendiente
        @GetMapping("/venta/{ventaId}/saldo")
        public ResponseEntity<BigDecimal> calcularSaldoPendiente(
                        @PathVariable Long ventaId) {

                return ResponseEntity.ok(
                                pagoService.calcularSaldoPendiente(ventaId));
        }

        // =========================================================
        // REGISTRO DE PAGOS Y ABONOS
        // =========================================================

        // Registrar un nuevo pago pendiente
        @PostMapping
        public ResponseEntity<PagoResponseDTO> guardar(
                        @Valid @RequestBody PagoRequestDTO solicitud) {

                Venta venta = new Venta();
                venta.setId(solicitud.ventaId());

                FormaPago formaPago = new FormaPago();
                formaPago.setId(solicitud.formaPagoId());

                Pago pago = new Pago();

                pago.setVenta(venta);
                pago.setFormaPago(formaPago);
                pago.setMonto(solicitud.monto());
                pago.setReferencia(solicitud.referencia());

                Pago nuevoPago = pagoService.guardar(pago);

                return ResponseEntity
                                .status(HttpStatus.CREATED)
                                .body(convertirDTO(nuevoPago));
        }

        // =========================================================
        // CONFIRMACIÓN
        // =========================================================

        // Confirmar un pago pendiente
        @PatchMapping("/{id}/confirmar")
        public ResponseEntity<PagoResponseDTO> confirmar(
                        @PathVariable Long id) {

                Pago confirmado = pagoService.confirmar(id);

                return ResponseEntity.ok(convertirDTO(confirmado));
        }

        // =========================================================
        // ANULACIÓN
        // =========================================================

        // Anular un pago pendiente
        @PatchMapping("/{id}/anular")
        public ResponseEntity<PagoResponseDTO> anular(
                        @PathVariable Long id) {

                Pago anulado = pagoService.anular(id);

                return ResponseEntity.ok(convertirDTO(anulado));
        }

        // =========================================================
        // CONVERSIÓN A DTO
        // =========================================================

        private PagoResponseDTO convertirDTO(Pago pago) {

                return new PagoResponseDTO(
                                pago.getId(),
                                pago.getVenta().getId(),
                                pago.getFormaPago().getId(),
                                pago.getMonto(),
                                pago.getFechaPago(),
                                pago.getReferencia(),
                                pago.getEstado(),
                                pago.getFechaConfirmacion());
        }
}
