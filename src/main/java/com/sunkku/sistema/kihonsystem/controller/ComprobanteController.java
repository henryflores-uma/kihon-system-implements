
package com.sunkku.sistema.kihonsystem.controller;

import com.sunkku.sistema.kihonsystem.model.Comprobante;
import com.sunkku.sistema.kihonsystem.repository.ComprobanteRepository;
import com.sunkku.sistema.kihonsystem.service.SupabaseStorageService;

import java.io.IOException;
import java.util.List;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin/comprobantes")
public class ComprobanteController {

    private final ComprobanteRepository comprobanteRepository;
    private final SupabaseStorageService storageService;

    public ComprobanteController(
            ComprobanteRepository comprobanteRepository,
            SupabaseStorageService storageService) {

        this.comprobanteRepository = comprobanteRepository;
        this.storageService = storageService;
    }

    /**
     * Lista todos los comprobantes.
     */
    @GetMapping
    public String listar(Model model) {

        List<Comprobante> comprobantes = comprobanteRepository.findAll();

        model.addAttribute("comprobantes", comprobantes);

        return "admin/comprobantes/listar";
    }

    /**
     * Muestra los datos de un comprobante.
     */
    @GetMapping("/{id}")
    public String verDetalle(
            @PathVariable Long id,
            Model model) {

        Comprobante comprobante = obtenerComprobante(id);

        model.addAttribute("comprobante", comprobante);

        return "admin/comprobantes/detalle";
    }

    /**
     * Busca el comprobante asociado a una venta.
     */
    @GetMapping("/venta/{ventaId}")
    public String buscarPorVenta(
            @PathVariable Long ventaId,
            Model model) {

        Comprobante comprobante = comprobanteRepository
                .findByVentaId(ventaId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La venta no tiene un comprobante emitido."));

        return "redirect:/admin/comprobantes/" + comprobante.getId();
    }

    /**
     * Visualiza el PDF en el navegador.
     */
    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> visualizarPdf(
            @PathVariable Long id) {

        Comprobante comprobante = obtenerComprobante(id);

        byte[] pdf = descargarPdf(comprobante);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline()
                                .filename(comprobante.getNumeroBoleta() + ".pdf")
                                .build()
                                .toString())
                .body(pdf);
    }

    /**
     * Descarga el PDF.
     */
    @GetMapping("/{id}/descargar")
    public ResponseEntity<byte[]> descargarPdf(
            @PathVariable Long id) {

        Comprobante comprobante = obtenerComprobante(id);

        byte[] pdf = descargarPdf(comprobante);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(comprobante.getNumeroBoleta() + ".pdf")
                                .build()
                                .toString())
                .body(pdf);
    }

    /**
     * Obtiene un comprobante por su identificador.
     */
    private Comprobante obtenerComprobante(Long id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "El identificador del comprobante no es válido.");
        }

        return comprobanteRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró el comprobante indicado."));
    }

    /**
     * Recupera el PDF desde Supabase Storage.
     */
    private byte[] descargarPdf(Comprobante comprobante) {

        if (comprobante.getRutaPdf() == null
                || comprobante.getRutaPdf().isBlank()) {

            throw new IllegalStateException(
                    "El comprobante no tiene un PDF almacenado.");
        }

        try {
            return storageService.descargarArchivo(
                    comprobante.getRutaPdf());

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Se interrumpió la descarga del comprobante.",
                    e);

        } catch (IOException e) {

            throw new IllegalStateException(
                    "No se pudo descargar el PDF desde Supabase Storage.",
                    e);
        }
    }
}
