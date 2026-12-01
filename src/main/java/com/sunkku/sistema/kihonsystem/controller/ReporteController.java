
package com.sunkku.sistema.kihonsystem.controller;

import com.sunkku.sistema.kihonsystem.service.ReporteService;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

@Controller
@RequestMapping("/admin/reportes")
public class ReporteController {

    private final ReporteService reporteService;

    public ReporteController(ReporteService reporteService) {
        this.reporteService = reporteService;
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

        LocalDate inicio = obtenerFechaInicio(fechaInicio);
        LocalDate fin = obtenerFechaFin(fechaFin);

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

        LocalDate inicio = obtenerFechaInicio(fechaInicio);
        LocalDate fin = obtenerFechaFin(fechaFin);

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

        LocalDate inicio = obtenerFechaInicio(fechaInicio);
        LocalDate fin = obtenerFechaFin(fechaFin);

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
}
