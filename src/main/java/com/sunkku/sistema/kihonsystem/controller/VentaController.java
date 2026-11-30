
package com.sunkku.sistema.kihonsystem.controller;

import com.sunkku.sistema.kihonsystem.model.Venta;
import com.sunkku.sistema.kihonsystem.service.VentaService;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ventas")
public class VentaController {

    private final VentaService ventaService;

    public VentaController(VentaService ventaService) {
        this.ventaService = ventaService;
    }

    // =========================================================
    // CONSULTAS
    // =========================================================

    // Listar todas las ventas
    @GetMapping
    public ResponseEntity<List<Venta>> listarTodas() {
        return ResponseEntity.ok(ventaService.listarTodas());
    }

    // Buscar una venta por ID
    @GetMapping("/{id}")
    public ResponseEntity<Venta> buscarPorId(@PathVariable Long id) {

        Venta venta = ventaService.buscarPorId(id)
                .orElseThrow(() -> new EntityNotFoundException("Venta no encontrada"));

        return ResponseEntity.ok(venta);
    }

    // Buscar una venta con sus detalles
    @GetMapping("/{id}/detalles")
    public ResponseEntity<Venta> buscarConDetalles(
            @PathVariable Long id) {

        Venta venta = ventaService.buscarConDetalles(id)
                .orElseThrow(() -> new EntityNotFoundException("Venta no encontrada"));

        return ResponseEntity.ok(venta);
    }

    // Listar ventas por estado
    @GetMapping("/estado/{estado}")
    public ResponseEntity<List<Venta>> listarPorEstado(
            @PathVariable String estado) {

        return ResponseEntity.ok(
                ventaService.listarPorEstado(estado.toUpperCase()));
    }

    // =========================================================
    // ANULACIÓN
    // =========================================================

    // Anular una venta pendiente
    @PatchMapping("/{id}/anular")
    public ResponseEntity<Venta> anular(@PathVariable Long id) {

        return ResponseEntity.ok(
                ventaService.anular(id));
    }
}
