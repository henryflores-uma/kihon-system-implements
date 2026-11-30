package com.sunkku.sistema.kihonsystem.controller;

import com.sunkku.sistema.kihonsystem.dto.FormaPagoResponseDTO;
import com.sunkku.sistema.kihonsystem.model.FormaPago;
import com.sunkku.sistema.kihonsystem.service.FormaPagoService;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/formas-pago")
public class FormaPagoController {

    private final FormaPagoService formaPagoService;

    public FormaPagoController(FormaPagoService formaPagoService) {
        this.formaPagoService = formaPagoService;
    }

    // Listar formas de pago activas
    @GetMapping("/activas")
    public ResponseEntity<List<FormaPagoResponseDTO>> listarActivas() {

        List<FormaPagoResponseDTO> respuesta = formaPagoService.listarActivas()
                .stream()
                .map(this::convertirDTO)
                .toList();

        return ResponseEntity.ok(respuesta);
    }

    // Listar todas las formas de pago
    @GetMapping
    public ResponseEntity<List<FormaPagoResponseDTO>> listarTodas() {

        List<FormaPagoResponseDTO> respuesta = formaPagoService.listarTodas()
                .stream()
                .map(this::convertirDTO)
                .toList();

        return ResponseEntity.ok(respuesta);
    }

    private FormaPagoResponseDTO convertirDTO(FormaPago formaPago) {

        return new FormaPagoResponseDTO(
                formaPago.getId(),
                formaPago.getNombre(),
                formaPago.getEstado());
    }
}