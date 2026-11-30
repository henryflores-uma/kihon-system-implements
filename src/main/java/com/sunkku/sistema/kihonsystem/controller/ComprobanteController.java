
package com.sunkku.sistema.kihonsystem.controller;

import com.sunkku.sistema.kihonsystem.model.Comprobante;
import com.sunkku.sistema.kihonsystem.service.ComprobanteService;

import java.util.List;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/comprobantes")
public class ComprobanteController {

        private final ComprobanteService comprobanteService;

        public ComprobanteController(
                        ComprobanteService comprobanteService) {

                this.comprobanteService = comprobanteService;
        }

        /**
         * Lista todos los comprobantes.
         */
        @GetMapping
        public String listar(Model model) {

                List<Comprobante> comprobantes = comprobanteService.listarTodas();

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

                Comprobante comprobante = comprobanteService.buscarPorId(id);

                model.addAttribute("comprobante", comprobante);

                return "admin/comprobantes/detalle";
        }

        /**
         * Busca el comprobante asociado a una venta.
         */
        @GetMapping("/venta/{ventaId}")
        public String buscarPorVenta(
                        @PathVariable Long ventaId) {

                Comprobante comprobante = comprobanteService.buscarPorVenta(ventaId);

                return "redirect:/admin/comprobantes/"
                                + comprobante.getId();
        }

        /**
         * Emite el comprobante interno de una venta completada.
         */
        @PostMapping("/venta/{ventaId}/emitir")
        public String emitir(
                        @PathVariable Long ventaId,
                        RedirectAttributes redirectAttributes) {

                Comprobante comprobante = comprobanteService.emitir(ventaId);

                redirectAttributes.addFlashAttribute(
                                "mensajeExito",
                                "El comprobante "
                                                + comprobante.getNumeroBoleta()
                                                + " fue emitido correctamente.");

                return "redirect:/admin/comprobantes/"
                                + comprobante.getId();
        }

        /**
         * Anula un comprobante sin eliminar su historial.
         */
        @PostMapping("/{id}/anular")
        public String anular(
                        @PathVariable Long id,
                        RedirectAttributes redirectAttributes) {

                Comprobante comprobante = comprobanteService.anular(id);

                redirectAttributes.addFlashAttribute(
                                "mensajeExito",
                                "El comprobante "
                                                + comprobante.getNumeroBoleta()
                                                + " fue anulado correctamente.");

                return "redirect:/admin/comprobantes/"
                                + comprobante.getId();
        }

        /**
         * Visualiza el PDF en el navegador.
         */
        @GetMapping("/{id}/pdf")
        public ResponseEntity<byte[]> visualizarPdf(
                        @PathVariable Long id) {

                Comprobante comprobante = comprobanteService.buscarPorId(id);

                byte[] pdf = comprobanteService.descargarPdf(id);

                return ResponseEntity.ok()
                                .contentType(MediaType.APPLICATION_PDF)
                                .header(
                                                HttpHeaders.CONTENT_DISPOSITION,
                                                ContentDisposition.inline()
                                                                .filename(
                                                                                comprobante.getNumeroBoleta() + ".pdf")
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

                Comprobante comprobante = comprobanteService.buscarPorId(id);

                byte[] pdf = comprobanteService.descargarPdf(id);

                return ResponseEntity.ok()
                                .contentType(MediaType.APPLICATION_PDF)
                                .header(
                                                HttpHeaders.CONTENT_DISPOSITION,
                                                ContentDisposition.attachment()
                                                                .filename(
                                                                                comprobante.getNumeroBoleta() + ".pdf")
                                                                .build()
                                                                .toString())
                                .body(pdf);
        }
}
