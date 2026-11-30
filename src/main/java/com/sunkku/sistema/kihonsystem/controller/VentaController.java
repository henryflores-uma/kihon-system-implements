package com.sunkku.sistema.kihonsystem.controller;

import com.sunkku.sistema.kihonsystem.dto.CompradorVentaDTO;
import com.sunkku.sistema.kihonsystem.dto.DetalleVentaResponseDTO;
import com.sunkku.sistema.kihonsystem.dto.VentaResponseDTO;

import com.sunkku.sistema.kihonsystem.model.DetalleVenta;
import com.sunkku.sistema.kihonsystem.model.Venta;

import com.sunkku.sistema.kihonsystem.repository.VentaRepository;
import com.sunkku.sistema.kihonsystem.service.VentaService;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ventas")
public class VentaController {

    private final VentaService ventaService;
    private final VentaRepository ventaRepository;

    public VentaController(
            VentaService ventaService,
            VentaRepository ventaRepository) {
        this.ventaService = ventaService;
        this.ventaRepository = ventaRepository;
    }

    // =========================================================
    // CONSULTAS
    // =========================================================

    // Listar todas las ventas.
    @GetMapping
    public ResponseEntity<List<VentaResponseDTO>> listarTodas() {

        List<VentaResponseDTO> respuesta = ventaRepository
                .listarVentasConComprador()
                .stream()
                .map(this::convertirVentaDTO)
                .toList();

        return ResponseEntity.ok(respuesta);
    }

    // Buscar una venta por ID.
    @GetMapping("/{id}")
    public ResponseEntity<VentaResponseDTO> buscarPorId(
            @PathVariable Long id) {

        Venta venta = obtenerVentaCompleta(id);

        return ResponseEntity.ok(convertirVentaDTO(venta));
    }

    // Buscar una venta con sus detalles.
    @GetMapping("/{id}/detalles")
    public ResponseEntity<VentaResponseDTO> buscarConDetalles(
            @PathVariable Long id) {

        Venta venta = obtenerVentaCompleta(id);

        return ResponseEntity.ok(convertirVentaDTO(venta));
    }

    // Listar ventas por estado.
    @GetMapping("/estado/{estado}")
    public ResponseEntity<List<VentaResponseDTO>> listarPorEstado(
            @PathVariable String estado) {

        List<VentaResponseDTO> respuesta = ventaRepository
                .listarVentasPorEstadoConComprador(estado.trim())
                .stream()
                .map(this::convertirVentaDTO)
                .toList();

        return ResponseEntity.ok(respuesta);
    }

    // =========================================================
    // ANULACIÓN
    // =========================================================

    // Anular una venta pendiente.
    @PatchMapping("/{id}/anular")
    public ResponseEntity<VentaResponseDTO> anular(
            @PathVariable Long id) {

        ventaService.anular(id);

        Venta ventaActualizada = obtenerVentaCompleta(id);

        return ResponseEntity.ok(
                convertirVentaDTO(ventaActualizada));
    }

    // =========================================================
    // CONSULTAS INTERNAS
    // =========================================================

    private Venta obtenerVentaCompleta(Long id) {

        return ventaRepository.buscarVentaCompleta(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Venta no encontrada: " + id));
    }

    // =========================================================
    // CONVERSIÓN A DTO
    // =========================================================

    private VentaResponseDTO convertirVentaDTO(Venta venta) {

        CompradorVentaDTO comprador = null;

        if (venta.getCliente() != null
                && venta.getCliente().getPersona() != null) {

            var persona = venta.getCliente().getPersona();

            String tipoDocumento = persona.getTipoDocumento() != null
                    ? persona.getTipoDocumento().getNombre()
                    : null;

            comprador = new CompradorVentaDTO(
                    venta.getCliente().getId(),
                    persona.getId(),
                    persona.getNombre() + " " + persona.getApellido(),
                    tipoDocumento,
                    persona.getNumeroDocumento(),
                    persona.getTelefono(),
                    persona.getCorreo());
        }

        List<DetalleVentaResponseDTO> detalles = venta.getDetalles()
                .stream()
                .map(this::convertirDetalleDTO)
                .toList();

        return new VentaResponseDTO(
                venta.getId(),
                venta.getFechaVenta(),
                venta.getEstado(),
                venta.getOrigen(),
                venta.getSubtotal(),
                venta.getDescuento(),
                venta.getTotal(),
                venta.getFechaLimitePago(),
                comprador,
                detalles);
    }

    private DetalleVentaResponseDTO convertirDetalleDTO(
            DetalleVenta detalle) {

        String tipo;
        Long itemId;
        String codigo;
        String nombre;

        if (detalle.getProducto() != null) {

            tipo = "PRODUCTO";
            itemId = detalle.getProducto().getId();
            codigo = detalle.getProducto().getCodigo();
            nombre = detalle.getProducto().getNombre();

        } else if (detalle.getServicio() != null) {

            tipo = "SERVICIO";
            itemId = detalle.getServicio().getId();
            codigo = detalle.getServicio().getCodigo();
            nombre = detalle.getServicio().getNombre();

        } else {

            tipo = "DESCONOCIDO";
            itemId = null;
            codigo = null;
            nombre = "Artículo no disponible";
        }

        return new DetalleVentaResponseDTO(
                detalle.getId(),
                tipo,
                itemId,
                codigo,
                nombre,
                detalle.getCantidad(),
                detalle.getPrecioUnitario(),
                detalle.getDescuento(),
                detalle.getSubtotal(),
                detalle.getPromocionId(),
                detalle.getPromocionNombre(),
                detalle.getPromocionTipo(),
                detalle.getPromocionValor());
    }
}