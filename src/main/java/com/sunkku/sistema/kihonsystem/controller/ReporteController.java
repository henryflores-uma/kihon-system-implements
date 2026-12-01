
package com.sunkku.sistema.kihonsystem.controller;

import com.sunkku.sistema.kihonsystem.dto.reportes.ReporteExportacionRequest;
import com.sunkku.sistema.kihonsystem.service.ReporteExportacionService;
import com.sunkku.sistema.kihonsystem.service.ReporteService;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Locale;
import java.util.Map;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/admin/reportes")
public class ReporteController {

    private static final LocalDate INICIO_REPORTE_PREDETERMINADO = LocalDate.of(2026, 10, 1);
    private static final LocalDate FIN_REPORTE_PREDETERMINADO = LocalDate.of(2026, 12, 10);

    private final ReporteService reporteService;
    private final ReporteExportacionService reporteExportacionService;

    public ReporteController(
            ReporteService reporteService,
            ReporteExportacionService reporteExportacionService) {

        this.reporteService = reporteService;
        this.reporteExportacionService = reporteExportacionService;
    }

    // =========================================================
    // CONFIGURACIÓN DEL PERÍODO
    // =========================================================

    private LocalDate obtenerFechaInicio(LocalDate fechaInicio) {
        return fechaInicio != null
                ? fechaInicio
                : LocalDate.now().withDayOfMonth(1);
    }

    private LocalDate obtenerFechaFin(LocalDate fechaFin) {
        return fechaFin != null
                ? fechaFin
                : LocalDate.now();
    }

    private void validarPeriodo(LocalDate fechaInicio, LocalDate fechaFin) {

        if (fechaInicio.isAfter(fechaFin)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La fecha inicial no puede ser posterior a la fecha final");
        }
    }

    private String cargarVista(
            Model model,
            String tipoReporte,
            String titulo,
            String descripcion,
            LocalDate fechaInicio,
            LocalDate fechaFin,
            Object reporte) {

        validarPeriodo(fechaInicio, fechaFin);

        model.addAttribute("tipoReporte", tipoReporte);
        model.addAttribute("tituloReporte", titulo);
        model.addAttribute("descripcionReporte", descripcion);
        model.addAttribute("fechaInicio", fechaInicio);
        model.addAttribute("fechaFin", fechaFin);
        model.addAttribute("reporte", reporte);

        return "admin/reportes/" + tipoReporte;
    }

    // =========================================================
    // 1. REPORTE DE VENTAS
    // =========================================================

    @GetMapping("/ventas")
    public String reporteVentas(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,

            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,

            Model model) {

        LocalDate inicio = obtenerFechaInicio(fechaInicio);
        LocalDate fin = obtenerFechaFin(fechaFin);

        validarPeriodo(inicio, fin);

        return cargarVista(
                model,
                "ventas",
                "Reporte de ventas",
                "Análisis de ventas, productos y servicios comercializados.",
                inicio,
                fin,
                reporteService.obtenerReporteVentas(inicio, fin));
    }

    // =========================================================
    // 2. REPORTE DE INGRESOS
    // =========================================================

    @GetMapping("/ingresos")
    public String reporteIngresos(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,

            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,

            Model model) {

        LocalDate inicio = obtenerFechaInicio(fechaInicio);
        LocalDate fin = obtenerFechaFin(fechaFin);

        validarPeriodo(inicio, fin);

        return cargarVista(
                model,
                "ingresos",
                "Reporte de ingresos",
                "Análisis de ingresos confirmados y formas de pago.",
                inicio,
                fin,
                reporteService.obtenerReporteIngresos(inicio, fin));
    }

    // =========================================================
    // 3. REPORTE DE CLIENTES
    // =========================================================

    @GetMapping("/clientes")
    public String reporteClientes(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,

            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,

            Model model) {

        LocalDate inicio = fechaInicio != null ? fechaInicio : INICIO_REPORTE_PREDETERMINADO;
        LocalDate fin = fechaFin != null ? fechaFin : FIN_REPORTE_PREDETERMINADO;

        validarPeriodo(inicio, fin);

        return cargarVista(
                model,
                "clientes",
                "Reporte de clientes",
                "Análisis de registros, estados y distribución de clientes.",
                inicio,
                fin,
                reporteService.obtenerReporteClientes(inicio, fin));
    }

    // =========================================================
    // 4. REPORTE DE INSCRIPCIONES
    // =========================================================

    @GetMapping("/inscripciones")
    public String reporteInscripciones(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,

            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,

            Model model) {

        LocalDate inicio = fechaInicio != null ? fechaInicio : INICIO_REPORTE_PREDETERMINADO;
        LocalDate fin = fechaFin != null ? fechaFin : FIN_REPORTE_PREDETERMINADO;

        validarPeriodo(inicio, fin);

        return cargarVista(
                model,
                "inscripciones",
                "Reporte de inscripciones",
                "Análisis de inscripciones, servicios y estados.",
                inicio,
                fin,
                reporteService.obtenerReporteInscripciones(inicio, fin));
    }

    // =========================================================
    // 5. REPORTE DE INVENTARIO
    // =========================================================

    @GetMapping("/inventario")
    public String reporteInventario(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,

            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,

            Model model) {

        LocalDate inicio = fechaInicio != null ? fechaInicio : INICIO_REPORTE_PREDETERMINADO;
        LocalDate fin = fechaFin != null ? fechaFin : FIN_REPORTE_PREDETERMINADO;

        validarPeriodo(inicio, fin);

        return cargarVista(
                model,
                "inventario",
                "Reporte de inventario",
                "Análisis de existencias, movimientos y rotación de productos.",
                inicio,
                fin,
                reporteService.obtenerReporteInventario(inicio, fin));
    }

    // =========================================================
    // 6. EXPORTAR REPORTES
    // =========================================================

    @PostMapping("/{reporte:inscripciones|inventario}/exportar/{formato}")
    public ResponseEntity<byte[]> exportarReporteOperativo(
            @PathVariable String reporte,
            @PathVariable String formato,
            @RequestBody ReporteExportacionRequest request) {
        LocalDate inicio = request.fechaInicio() != null ? request.fechaInicio() : INICIO_REPORTE_PREDETERMINADO;
        LocalDate fin = request.fechaFin() != null ? request.fechaFin() : FIN_REPORTE_PREDETERMINADO;
        validarPeriodo(inicio, fin);

        String tipo = formato.toLowerCase(Locale.ROOT);
        String extension = switch (tipo) {
            case "pdf" -> "pdf";
            case "word" -> "docx";
            case "excel" -> "xlsx";
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Utiliza PDF, Word o Excel.");
        };
        String contenido = switch (tipo) {
            case "pdf" -> "application/pdf";
            case "word" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            default -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
        };
        Map<String, String> graficos = request.graficos() == null ? Map.of() : request.graficos();

        try {
            byte[] archivo = reporte.equals("inscripciones")
                    ? reporteExportacionService.exportarInscripciones(
                            reporteService.obtenerReporteInscripciones(inicio, fin), tipo, graficos)
                    : reporteExportacionService.exportarInventario(
                            reporteService.obtenerReporteInventario(inicio, fin), tipo, graficos);
            return descargarReporte(archivo, "reporte-" + reporte + "-" + inicio + "-a-" + fin + "." + extension,
                    contenido);
        } catch (Exception error) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "No se pudo generar el reporte de " + reporte + ".", error);
        }
    }

    @PostMapping("/clientes/exportar/{formato}")
    public ResponseEntity<byte[]> exportarReporteClientes(
            @PathVariable String formato,
            @RequestBody ReporteExportacionRequest request) {
        LocalDate inicio = request.fechaInicio() != null ? request.fechaInicio() : INICIO_REPORTE_PREDETERMINADO;
        LocalDate fin = request.fechaFin() != null ? request.fechaFin() : FIN_REPORTE_PREDETERMINADO;
        validarPeriodo(inicio, fin);

        String tipo = formato.toLowerCase(java.util.Locale.ROOT);
        if (!tipo.equals("pdf") && !tipo.equals("word") && !tipo.equals("excel")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Utiliza PDF, Word o Excel.");
        }

        var reporte = reporteService.obtenerReporteClientes(inicio, fin);
        Map<String, String> graficos = request.graficos() == null ? Map.of() : request.graficos();
        String nombre = "reporte-clientes-" + inicio + "-a-" + fin;

        try {
            return switch (tipo) {
                case "pdf" -> descargarReporte(reporteExportacionService.exportarClientesPdf(reporte, graficos),
                        nombre + ".pdf", "application/pdf");
                case "word" -> descargarReporte(reporteExportacionService.exportarClientesWord(reporte, graficos),
                        nombre + ".docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document");
                default -> descargarReporte(reporteExportacionService.exportarClientesExcel(reporte),
                        nombre + ".xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            };
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "No fue posible generar el reporte de clientes.", ex);
        }
    }

    @PostMapping("/ventas/exportar/{formato}")
    public ResponseEntity<byte[]> exportarReporteVentas(
            @PathVariable String formato,
            @RequestBody ReporteExportacionRequest request) {

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No se recibieron los datos para exportar el reporte.");
        }

        LocalDate inicio = obtenerFechaInicio(request.fechaInicio());
        LocalDate fin = obtenerFechaFin(request.fechaFin());

        validarPeriodo(inicio, fin);

        String formatoNormalizado = formato.toLowerCase().trim();

        String nombreArchivo;
        String tipoContenido;
        byte[] archivo;

        Map<String, String> graficos = request.graficos() != null
                ? request.graficos()
                : Map.of();

        // Obtener nuevamente los datos desde la base de datos.
        var reporte = reporteService.obtenerReporteVentas(inicio, fin);

        try {

            switch (formatoNormalizado) {

                case "pdf" -> {
                    archivo = reporteExportacionService.exportarVentasPdf(
                            reporte,
                            graficos);

                    nombreArchivo = "reporte-ventas-" + inicio + "-a-" + fin + ".pdf";
                    tipoContenido = "application/pdf";
                }

                case "word" -> {
                    archivo = reporteExportacionService.exportarVentasWord(
                            reporte,
                            graficos);

                    nombreArchivo = "reporte-ventas-" + inicio + "-a-" + fin + ".docx";
                    tipoContenido = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
                }

                case "excel" -> {
                    archivo = reporteExportacionService.exportarVentasExcel(
                            reporte);

                    nombreArchivo = "reporte-ventas-" + inicio + "-a-" + fin + ".xlsx";
                    tipoContenido = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
                }

                default -> throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Formato de exportación no válido. Utiliza PDF, Word o Excel.");
            }

        } catch (ResponseStatusException ex) {
            throw ex;

        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "No fue posible generar el archivo del reporte.",
                    ex);
        }

        return descargarReporte(archivo, nombreArchivo, tipoContenido);
    }

    private ResponseEntity<byte[]> descargarReporte(byte[] archivo, String nombreArchivo, String tipoContenido) {
        HttpHeaders headers = new HttpHeaders();

        headers.setContentType(MediaType.parseMediaType(tipoContenido));

        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename(nombreArchivo, StandardCharsets.UTF_8)
                        .build());

        headers.setCacheControl(CacheControl.noStore());
        headers.setContentLength(archivo.length);
        headers.set("X-Content-Type-Options", "nosniff");

        return new ResponseEntity<>(
                archivo,
                headers,
                HttpStatus.OK);
    }

    // =========================================================
    // 7. EXPORTAR REPORTE DE INGRESOS
    // =========================================================

    @PostMapping("/ingresos/exportar/{formato}")
    public ResponseEntity<byte[]> exportarReporteIngresos(
            @PathVariable String formato,
            @RequestBody ReporteExportacionRequest request) {

        if (request == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "No se recibieron los datos para exportar el reporte.");
        }

        LocalDate inicio = obtenerFechaInicio(request.fechaInicio());
        LocalDate fin = obtenerFechaFin(request.fechaFin());

        validarPeriodo(inicio, fin);

        String formatoNormalizado = formato.toLowerCase().trim();

        String nombreArchivo;
        String tipoContenido;
        byte[] archivo;

        Map<String, String> graficos = request.graficos() != null
                ? request.graficos()
                : Map.of();

        // Obtener nuevamente los datos desde la base de datos.
        var reporte = reporteService.obtenerReporteIngresos(inicio, fin);

        try {

            switch (formatoNormalizado) {

                case "pdf" -> {
                    archivo = reporteExportacionService.exportarIngresosPdf(
                            reporte,
                            graficos);

                    nombreArchivo = "reporte-ingresos-" + inicio + "-a-" + fin + ".pdf";
                    tipoContenido = "application/pdf";
                }

                case "word" -> {
                    archivo = reporteExportacionService.exportarIngresosWord(
                            reporte,
                            graficos);

                    nombreArchivo = "reporte-ingresos-" + inicio + "-a-" + fin + ".docx";
                    tipoContenido = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
                }

                case "excel" -> {
                    archivo = reporteExportacionService.exportarIngresosExcel(
                            reporte);

                    nombreArchivo = "reporte-ingresos-" + inicio + "-a-" + fin + ".xlsx";
                    tipoContenido = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
                }

                default -> throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Formato de exportación no válido. Utiliza PDF, Word o Excel.");
            }

        } catch (ResponseStatusException ex) {
            throw ex;

        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "No fue posible generar el archivo del reporte.",
                    ex);
        }

        HttpHeaders headers = new HttpHeaders();

        headers.setContentType(MediaType.parseMediaType(tipoContenido));

        headers.setContentDisposition(
                ContentDisposition.attachment()
                        .filename(nombreArchivo, StandardCharsets.UTF_8)
                        .build());

        headers.setCacheControl(CacheControl.noStore());
        headers.setContentLength(archivo.length);
        headers.set("X-Content-Type-Options", "nosniff");

        return new ResponseEntity<>(
                archivo,
                headers,
                HttpStatus.OK);
    }
}
