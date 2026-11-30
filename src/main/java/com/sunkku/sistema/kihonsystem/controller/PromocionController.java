package com.sunkku.sistema.kihonsystem.controller;

import com.sunkku.sistema.kihonsystem.model.Promocion;

import com.sunkku.sistema.kihonsystem.dto.PromocionRequestDTO;
import com.sunkku.sistema.kihonsystem.dto.PromocionResponseDTO;
import com.sunkku.sistema.kihonsystem.service.PromocionService;

import jakarta.validation.Valid;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/promociones")
public class PromocionController {

    private final PromocionService promocionService;

    public PromocionController(PromocionService promocionService) {
        this.promocionService = promocionService;
    }

    // =====================================================
    // LISTAR PROMOCIONES
    // =====================================================

    @GetMapping
    public ResponseEntity<List<PromocionResponseDTO>> listar() {

        return ResponseEntity.ok(
                promocionService.listarPromocionesDTO());
    }

    // =====================================================
    // BUSCAR PROMOCIÓN POR ID
    // =====================================================

    @GetMapping("/{id}")
    public ResponseEntity<?> buscarPorId(@PathVariable Long id) {

        try {
            return ResponseEntity.ok(
                    promocionService.buscarPorIdDTO(id));

        } catch (IllegalArgumentException e) {

            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("mensaje", e.getMessage()));
        }
    }

    // =====================================================
    // LISTAR OPCIONES PARA EL FORMULARIO
    // =====================================================

    @GetMapping("/opciones")
    public ResponseEntity<Map<String, List<com.sunkku.sistema.kihonsystem.dto.PromocionOpcionDTO>>> listarOpciones() {

        return ResponseEntity.ok(
                promocionService.listarOpciones());
    }

    // =====================================================
    // REGISTRAR PROMOCIÓN
    // =====================================================

    @PostMapping
    public ResponseEntity<?> registrar(
            @Valid @RequestBody PromocionRequestDTO request) {

        try {

            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

            String username = authentication.getName();

            Promocion promocionGuardada = promocionService.guardarDesdeDTO(
                    request,
                    username,
                    null);

            PromocionResponseDTO respuesta = promocionService.buscarPorIdDTO(promocionGuardada.getId());

            return ResponseEntity.status(HttpStatus.CREATED)
                    .body(respuesta);

        } catch (IllegalArgumentException e) {

            return ResponseEntity.badRequest()
                    .body(Map.of("mensaje", e.getMessage()));
        }
    }

    // =====================================================
    // ACTUALIZAR PROMOCIÓN
    // =====================================================

    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody PromocionRequestDTO request) {

        try {

            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

            String username = authentication.getName();

            Promocion promocionActualizada = promocionService.guardarDesdeDTO(
                    request,
                    username,
                    id);

            PromocionResponseDTO respuesta = promocionService.buscarPorIdDTO(promocionActualizada.getId());

            return ResponseEntity.ok(respuesta);

        } catch (IllegalArgumentException e) {

            return ResponseEntity.badRequest()
                    .body(Map.of("mensaje", e.getMessage()));
        }
    }

    // =====================================================
    // ACTIVAR PROMOCIÓN
    // =====================================================

    @PatchMapping("/{id}/activar")
    public ResponseEntity<?> activar(@PathVariable Long id) {

        try {

            promocionService.activar(id);

            return ResponseEntity.ok(
                    promocionService.buscarPorIdDTO(id));

        } catch (IllegalArgumentException e) {

            return ResponseEntity.badRequest()
                    .body(Map.of("mensaje", e.getMessage()));
        }
    }

    // =====================================================
    // DESACTIVAR PROMOCIÓN
    // =====================================================

    @PatchMapping("/{id}/desactivar")
    public ResponseEntity<?> desactivar(@PathVariable Long id) {

        try {

            promocionService.desactivar(id);

            return ResponseEntity.ok(
                    promocionService.buscarPorIdDTO(id));

        } catch (IllegalArgumentException e) {

            return ResponseEntity.badRequest()
                    .body(Map.of("mensaje", e.getMessage()));
        }
    }
}