
package com.sunkku.sistema.kihonsystem.controller;

import com.sunkku.sistema.kihonsystem.model.Pago;
import com.sunkku.sistema.kihonsystem.service.PagoService;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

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
    public ResponseEntity<List<Pago>> listarTodas() {
        return ResponseEntity.ok(pagoService.listarTodas());
    }

    // Buscar un pago por ID
    @GetMapping("/{id}")
    public ResponseEntity<Pago> buscarPorId(
            @PathVariable Long id) {

        Pago pago = pagoService.buscarPorId(id)
                .orElseThrow(() -> new EntityNotFoundException("Pago no encontrado"));

        return ResponseEntity.ok(pago);
    }

    // Listar pagos asociados a una venta
    @GetMapping("/venta/{ventaId}")
    public ResponseEntity<List<Pago>> listarPorVenta(
            @PathVariable Long ventaId) {

        return ResponseEntity.ok(
                pagoService.listarPorVenta(ventaId));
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

    // Registrar un pago pendiente
    @PostMapping
    public ResponseEntity<Pago> guardar(
            @RequestBody Pago pago) {

        Pago nuevoPago = pagoService.guardar(pago);

        return ResponseEntity
                .status(201)
                .body(nuevoPago);
    }

    // =========================================================
    // CONFIRMACIÓN
    // =========================================================

    // Confirmar un pago pendiente
    @PatchMapping("/{id}/confirmar")
    public ResponseEntity<Pago> confirmar(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                pagoService.confirmar(id));
    }

    // =========================================================
    // ANULACIÓN
    // =========================================================

    // Anular un pago pendiente
    @PatchMapping("/{id}/anular")
    public ResponseEntity<Pago> anular(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                pagoService.anular(id));
    }
}
