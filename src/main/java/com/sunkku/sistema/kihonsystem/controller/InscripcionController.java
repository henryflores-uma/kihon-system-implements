
package com.sunkku.sistema.kihonsystem.controller;

import com.sunkku.sistema.kihonsystem.model.Inscripcion;
import com.sunkku.sistema.kihonsystem.service.InscripcionService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inscripciones")
public class InscripcionController {

    private final InscripcionService inscripcionService;

    public InscripcionController(
            InscripcionService inscripcionService) {
        this.inscripcionService = inscripcionService;
    }

    // =========================================================
    // CONSULTAS
    // =========================================================

    @GetMapping
    public ResponseEntity<List<Inscripcion>> listarTodas() {
        return ResponseEntity.ok(
                inscripcionService.listarTodas());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Inscripcion> buscarPorId(
            @PathVariable Long id) {
        return ResponseEntity.ok(
                inscripcionService.buscarPorId(id));
    }

    @GetMapping("/persona/{personaId}")
    public ResponseEntity<List<Inscripcion>> buscarPorPersona(
            @PathVariable Long personaId) {
        return ResponseEntity.ok(
                inscripcionService.buscarPorPersona(personaId));
    }

    @GetMapping("/detalle-venta/{detalleVentaId}")
    public ResponseEntity<List<Inscripcion>> buscarPorDetalleVenta(
            @PathVariable Long detalleVentaId) {
        return ResponseEntity.ok(
                inscripcionService.buscarPorDetalleVenta(detalleVentaId));
    }

    @GetMapping("/estado/{estado}")
    public ResponseEntity<List<Inscripcion>> buscarPorEstado(
            @PathVariable String estado) {
        return ResponseEntity.ok(
                inscripcionService.buscarPorEstado(estado));
    }

    // =========================================================
    // GESTIÓN
    // =========================================================

    @PatchMapping("/{id}/confirmar")
    public ResponseEntity<Inscripcion> confirmar(
            @PathVariable Long id) {
        return ResponseEntity.ok(
                inscripcionService.confirmar(id));
    }

    @PatchMapping("/{id}/cancelar")
    public ResponseEntity<Inscripcion> cancelar(
            @PathVariable Long id,
            @RequestParam(required = false) String observaciones) {
        return ResponseEntity.ok(
                inscripcionService.cancelar(id, observaciones));
    }
}
