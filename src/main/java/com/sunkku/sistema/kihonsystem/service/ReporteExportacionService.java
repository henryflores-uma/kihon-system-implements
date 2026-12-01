
package com.sunkku.sistema.kihonsystem.service;

import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.Image;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;

import com.sunkku.sistema.kihonsystem.dto.reportes.ReporteClientesDTO;
import com.sunkku.sistema.kihonsystem.dto.reportes.ReporteInscripcionesDTO;
import com.sunkku.sistema.kihonsystem.dto.reportes.ReporteInventarioDTO;
import com.sunkku.sistema.kihonsystem.dto.reportes.ReporteVentasDTO;
import com.sunkku.sistema.kihonsystem.dto.reportes.ReporteIngresosDTO;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;

import org.apache.poi.util.Units;

import org.apache.poi.xddf.usermodel.chart.BarDirection;
import org.apache.poi.xddf.usermodel.chart.ChartTypes;
import org.apache.poi.xddf.usermodel.chart.LegendPosition;
import org.apache.poi.xddf.usermodel.chart.XDDFBarChartData;
import org.apache.poi.xddf.usermodel.chart.XDDFCategoryAxis;
import org.apache.poi.xddf.usermodel.chart.XDDFChartData;
import org.apache.poi.xddf.usermodel.chart.XDDFChartLegend;
import org.apache.poi.xddf.usermodel.chart.XDDFDataSourcesFactory;
import org.apache.poi.xddf.usermodel.chart.XDDFValueAxis;
import org.apache.poi.xddf.usermodel.chart.AxisPosition;

import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.WorkbookUtil;
import org.apache.poi.xssf.usermodel.XSSFDrawing;
import org.apache.poi.xssf.usermodel.XSSFChart;
import org.apache.poi.xssf.usermodel.XSSFClientAnchor;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;

import org.springframework.stereotype.Service;

@Service
public class ReporteExportacionService {

    private static final Locale LOCALE = Locale.forLanguageTag("es-PE");

    private static final ZoneId ZONA_HORARIA = ZoneId.of("America/Lima");

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private static final DateTimeFormatter FORMATO_FECHA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

    private static final DateTimeFormatter FORMATO_MES = DateTimeFormatter.ofPattern("MMMM yyyy", LOCALE);

    private static final String MONEDA = "S/";

    private record TablaOperativa(String primeraColumna, List<String> columnasNumericas, List<List<Object>> filas) {
        String[] encabezados() {
            var columnas = new ArrayList<String>();
            columnas.add(primeraColumna);
            columnas.addAll(columnasNumericas);
            return columnas.toArray(String[]::new);
        }
    }

    private record SeccionOperativa(String titulo, String grafico, TablaOperativa tabla) {
    }

    public byte[] exportarInscripciones(ReporteInscripcionesDTO reporte, String formato, Map<String, String> graficos)
            throws Exception {
        var indicadores = reporte.indicadores();
        var secciones = List.of(
                new SeccionOperativa("Indicadores generales", null, new TablaOperativa("Indicador", List.of("Valor"), List.of(
                        List.of("Total de inscripciones", indicadores.totalInscripciones()),
                        List.of("Confirmadas", indicadores.inscripcionesConfirmadas()),
                        List.of("Pendientes", indicadores.inscripcionesPendientes()),
                        List.of("Canceladas", indicadores.inscripcionesCanceladas()),
                        List.of("Vencidas", indicadores.inscripcionesVencidas()),
                        List.of("Otros estados", indicadores.otrasInscripciones()),
                        List.of("Tasa de confirmación", indicadores.porcentajeConfirmacion() + "%")))),
                new SeccionOperativa("Ranking de servicios", null,
                    new TablaOperativa("Servicio", List.of("Inscripciones"), reporte.rankingServicios().stream()
                        .map(fila -> List.<Object>of(fila.nombreServicio(), fila.cantidadInscripciones())).toList())),
                new SeccionOperativa("Inscripciones por mes", "mensual",
                    new TablaOperativa("Mes", List.of("Inscripciones"), reporte.inscripcionesPorMes().stream()
                        .map(fila -> List.<Object>of(fila.periodo(), fila.cantidadInscripciones())).toList())),
                new SeccionOperativa("Inscripciones por estado", "estado",
                    new TablaOperativa("Estado", List.of("Inscripciones"), reporte.inscripcionesPorEstado().stream()
                        .map(fila -> List.<Object>of(fila.estado(), fila.cantidadInscripciones())).toList())));
        return exportarOperativo("REPORTE DE INSCRIPCIONES", reporte.fechaInicio(), reporte.fechaFin(),
                secciones, formato, graficos);
    }

    public byte[] exportarInventario(ReporteInventarioDTO reporte, String formato, Map<String, String> graficos)
            throws Exception {
        var indicadores = reporte.indicadores();
        var secciones = List.of(
                new SeccionOperativa("Indicadores generales", null, new TablaOperativa("Indicador", List.of("Valor"), List.of(
                        List.of("Productos", indicadores.totalProductos()),
                        List.of("Unidades disponibles", indicadores.unidadesDisponibles()),
                        List.of("Productos con stock bajo", indicadores.productosStockBajo()),
                        List.of("Productos sin stock", indicadores.productosSinStock()),
                        List.of("Unidades mínimas totales", indicadores.stockMinimoTotal())))),
                new SeccionOperativa("Productos con stock bajo", "stock",
                    new TablaOperativa("Código", List.of("Producto", "Categoría", "Stock actual", "Stock mínimo"), reporte.productosStockBajo().stream()
                        .map(fila -> List.<Object>of(fila.codigo(), fila.nombre(), fila.categoria(), fila.stockActual(), fila.stockMinimo())).toList())),
                new SeccionOperativa("Mayor rotación", "rotacion",
                    new TablaOperativa("Código", List.of("Producto", "Unidades vendidas"), reporte.productosMayorRotacion().stream()
                        .map(fila -> List.<Object>of(fila.codigo(), fila.nombre(), fila.cantidadVendida())).toList())),
                new SeccionOperativa("Movimientos mensuales", "mensual",
                    new TablaOperativa("Mes", List.of("Entradas", "Salidas", "Ajustes registrados"), reporte.movimientosPorMes().stream()
                        .map(fila -> List.<Object>of(fila.periodo(), fila.unidadesEntradas(), fila.unidadesSalidas(), fila.cantidadAjustes())).toList())),
                new SeccionOperativa("Existencias por producto", null,
                    new TablaOperativa("Código", List.of("Producto", "Categoría", "Stock actual", "Stock mínimo"), reporte.stockPorProducto().stream()
                        .map(fila -> List.<Object>of(fila.codigo(), fila.nombre(), fila.categoria(), fila.stockActual(), fila.stockMinimo())).toList())));
        return exportarOperativo("REPORTE DE INVENTARIO", reporte.fechaInicio(), reporte.fechaFin(),
                secciones, formato, graficos);
    }

    private byte[] exportarOperativo(String titulo, LocalDate inicio, LocalDate fin,
            List<SeccionOperativa> secciones, String formato, Map<String, String> graficos) throws Exception {
        String periodo = "Período: " + formatoFecha(inicio) + " al " + formatoFecha(fin);
        return switch (formato) {
            case "pdf" -> exportarOperativoPdf(titulo, periodo, secciones, graficos);
            case "word" -> exportarOperativoWord(titulo, periodo, secciones, graficos);
            case "excel" -> exportarOperativoExcel(titulo, periodo, secciones);
            default -> throw new IllegalArgumentException("Formato de exportación no válido.");
        };
    }

    private byte[] exportarOperativoPdf(String titulo, String periodo, List<SeccionOperativa> secciones,
            Map<String, String> graficos) throws Exception {
        try (var salida = new ByteArrayOutputStream();
                var documento = new Document(PageSize.A4, 36, 36, 40, 40)) {
            PdfWriter.getInstance(documento, salida);
            documento.open();
            Font normal = new Font(Font.HELVETICA, 9, Font.NORMAL);
            Font encabezado = new Font(Font.HELVETICA, 9, Font.BOLD);
            Font seccion = new Font(Font.HELVETICA, 13, Font.BOLD);
            documento.add(new Paragraph(titulo, new Font(Font.HELVETICA, 18, Font.BOLD)));
            documento.add(new Paragraph("Academia de Karate Sunkku Sinchi", normal));
            documento.add(new Paragraph(periodo, normal));
            documento.add(new Paragraph("Generado: " + fechaHoraGeneracion(), normal));

            for (var bloque : secciones) {
                agregarTituloPDF(documento, bloque.titulo(), seccion);
                var columnas = bloque.tabla().encabezados();
                var tabla = new PdfPTable(columnas.length);
                tabla.setWidthPercentage(100);
                agregarEncabezadosPDF(tabla, encabezado, columnas);
                tabla.setHeaderRows(1);
                for (var fila : bloque.tabla().filas()) {
                    agregarCeldasPDF(tabla, normal, fila.stream().map(Object::toString).toArray(String[]::new));
                }
                if (bloque.tabla().filas().isEmpty()) {
                    var celda = new PdfPCell(new Phrase("Sin datos disponibles.", normal));
                    celda.setColspan(columnas.length);
                    tabla.addCell(celda);
                }
                documento.add(tabla);
                if (bloque.grafico() != null) {
                    agregarImagenPDF(documento, graficos, bloque.grafico());
                }
            }

            documento.close();
            return salida.toByteArray();
        }
    }

    private byte[] exportarOperativoWord(String titulo, String periodo, List<SeccionOperativa> secciones,
            Map<String, String> graficos) throws Exception {
        try (var salida = new ByteArrayOutputStream(); var documento = new XWPFDocument()) {
            agregarTituloWord(documento, titulo, 20);
            agregarTextoWord(documento, "Academia de Karate Sunkku Sinchi", false);
            agregarTextoWord(documento, periodo, false);
            agregarTextoWord(documento, "Generado: " + fechaHoraGeneracion(), false);
            for (var bloque : secciones) {
                agregarTituloWord(documento, bloque.titulo(), 14);
                var columnas = bloque.tabla().encabezados();
                var tabla = documento.createTable(1, columnas.length);
                tabla.setWidth("100%");
                establecerFilaWord(tabla.getRow(0), columnas);
                tabla.getRow(0).setRepeatHeader(true);
                for (var fila : bloque.tabla().filas()) {
                    agregarFilaWord(tabla, fila.stream().map(Object::toString).toArray(String[]::new));
                }
                if (bloque.tabla().filas().isEmpty()) {
                    agregarTextoWord(documento, "Sin datos disponibles.", false);
                }
                if (bloque.grafico() != null && graficos.containsKey(bloque.grafico())) {
                    agregarImagenWord(documento, graficos, bloque.grafico());
                }
            }
            documento.write(salida);
            return salida.toByteArray();
        }
    }

    private byte[] exportarOperativoExcel(String titulo, String periodo, List<SeccionOperativa> secciones)
            throws Exception {
        try (var salida = new ByteArrayOutputStream(); var libro = new XSSFWorkbook()) {
            var estiloTitulo = crearEstiloTitulo(libro);
            var estiloEncabezado = crearEstiloEncabezado(libro);
            for (var bloque : secciones) {
                var hoja = libro.createSheet(WorkbookUtil.createSafeSheetName(bloque.titulo()));
                var cabecera = hoja.createRow(0);
                var nombre = cabecera.createCell(0);
                nombre.setCellValue(titulo);
                nombre.setCellStyle(estiloTitulo);

                var columnas = bloque.tabla().encabezados();
                cabecera.createCell(columnas.length + 1).setCellValue(periodo);
                var filaEncabezados = hoja.createRow(1);
                for (int i = 0; i < columnas.length; i++) {
                    var celda = filaEncabezados.createCell(i);
                    celda.setCellValue(columnas[i]);
                    celda.setCellStyle(estiloEncabezado);
                    hoja.setColumnWidth(i, (i == 0 ? 35 : 23) * 256);
                }

                int indice = 2;
                for (var fila : bloque.tabla().filas()) {
                    var renglon = hoja.createRow(indice++);
                    for (int i = 0; i < fila.size(); i++) {
                        var celda = renglon.createCell(i);
                        if (fila.get(i) instanceof Number numero) {
                            celda.setCellValue(numero.doubleValue());
                        } else {
                            celda.setCellValue(fila.get(i).toString());
                        }
                    }
                }
                hoja.createFreezePane(0, 2);
                if (bloque.grafico() != null && indice > 2) {
                    int categoria = bloque.grafico().equals("stock") || bloque.grafico().equals("rotacion") ? 1 : 0;
                    int primerValor = bloque.grafico().equals("stock") ? 3 : categoria + 1;
                    int finValores = bloque.grafico().equals("mensual") && columnas.length == 4 ? 3 : columnas.length;
                    for (int i = primerValor; i < finValores; i++) {
                        int filaInicio = 2 + (i - primerValor) * 17;
                        crearGraficoExcel(hoja, columnas[i], columnas[categoria], columnas[i],
                                categoria, i, indice - 1, columnas.length + 1, filaInicio,
                                columnas.length + 10, filaInicio + 15);
                    }
                }
            }
            libro.write(salida);
            return salida.toByteArray();
        }
    }

    private record FilaClientes(String etiqueta, long cantidad) {
    }

    private record SeccionClientes(String titulo, String encabezado, String grafico, List<FilaClientes> filas) {
    }

    private List<SeccionClientes> seccionesClientes(ReporteClientesDTO reporte) {
        var indicadores = reporte.indicadores();
        var destacados = new ArrayList<FilaClientes>();
        if (reporte.mesMayorRegistro() != null) {
            var mes = reporte.mesMayorRegistro();
            destacados.add(new FilaClientes("Mayor registro: " + mes.periodo(), mes.cantidadClientes()));
        }
        if (reporte.mesMenorRegistro() != null) {
            var mes = reporte.mesMenorRegistro();
            destacados.add(new FilaClientes("Menor registro: " + mes.periodo(), mes.cantidadClientes()));
        }

        return List.of(
                new SeccionClientes("Indicadores generales", "Indicador", null, List.of(
                        new FilaClientes("Total de clientes", indicadores.totalClientes()),
                        new FilaClientes("Clientes activos", indicadores.clientesActivos()),
                        new FilaClientes("Clientes inactivos", indicadores.clientesInactivos()),
                        new FilaClientes("Nuevos en el período", indicadores.nuevosClientes()))),
                new SeccionClientes("Meses destacados", "Mes", null, destacados),
                new SeccionClientes("Nuevos clientes por mes", "Mes", "mensual",
                        reporte.clientesPorMes().stream()
                                .map(mes -> new FilaClientes(mes.periodo(), mes.cantidadClientes())).toList()),
                new SeccionClientes("Frecuencia de compra", "Unidades por cliente", "frecuencia",
                        reporte.clientesPorFrecuenciaCompra().stream()
                                .map(fila -> new FilaClientes(fila.frecuencia(), fila.cantidadClientes())).toList()),
                new SeccionClientes("Clientes por estado", "Estado", "estado",
                        reporte.clientesPorEstado().stream()
                                .map(fila -> new FilaClientes(fila.estado(), fila.cantidadClientes())).toList()),
                new SeccionClientes("Ranking mensual de registros", "Mes", null,
                        reporte.rankingMensual().stream()
                                .map(mes -> new FilaClientes(mes.periodo(), mes.cantidadClientes())).toList()));
    }

    private String periodoClientes(ReporteClientesDTO reporte) {
        return "Período: " + formatoFecha(reporte.fechaInicio()) + " al " + formatoFecha(reporte.fechaFin());
    }

    public byte[] exportarClientesPdf(ReporteClientesDTO reporte, Map<String, String> graficos) throws Exception {
        try (var salida = new ByteArrayOutputStream();
                var documento = new Document(PageSize.A4, 36, 36, 40, 40)) {
            PdfWriter.getInstance(documento, salida);
            documento.open();

            Font titulo = new Font(Font.HELVETICA, 18, Font.BOLD);
            Font seccion = new Font(Font.HELVETICA, 13, Font.BOLD);
            Font encabezado = new Font(Font.HELVETICA, 9, Font.BOLD);
            Font normal = new Font(Font.HELVETICA, 9, Font.NORMAL);
            documento.add(new Paragraph("REPORTE DE CLIENTES", titulo));
            documento.add(new Paragraph("Academia de Karate Sunkku Sinchi", normal));
            documento.add(new Paragraph(periodoClientes(reporte), normal));
            documento.add(new Paragraph("Generado: " + fechaHoraGeneracion(), normal));

            for (var bloque : seccionesClientes(reporte)) {
                agregarTituloPDF(documento, bloque.titulo(), seccion);
                var tabla = new PdfPTable(new float[] { 3, 1 });
                tabla.setWidthPercentage(100);
                agregarEncabezadosPDF(tabla, encabezado, bloque.encabezado(), "Clientes");
                tabla.setHeaderRows(1);
                for (var fila : bloque.filas()) {
                    agregarCeldasPDF(tabla, normal, fila.etiqueta(), numero(fila.cantidad()));
                }
                if (bloque.filas().isEmpty()) {
                    agregarCeldasPDF(tabla, normal, "Sin datos", "—");
                }
                documento.add(tabla);

                if (bloque.grafico() != null) {
                    agregarImagenPDF(documento, graficos, bloque.grafico());
                }
            }

            documento.close();
            return salida.toByteArray();
        }
    }

    public byte[] exportarClientesWord(ReporteClientesDTO reporte, Map<String, String> graficos) throws Exception {
        try (var salida = new ByteArrayOutputStream(); var documento = new XWPFDocument()) {
            agregarTituloWord(documento, "REPORTE DE CLIENTES", 20);
            agregarTextoWord(documento, "Academia de Karate Sunkku Sinchi", false);
            agregarTextoWord(documento, periodoClientes(reporte), false);
            agregarTextoWord(documento, "Generado: " + fechaHoraGeneracion(), false);

            for (var bloque : seccionesClientes(reporte)) {
                agregarTituloWord(documento, bloque.titulo(), 14);
                var tabla = documento.createTable(1, 2);
                tabla.setWidth("100%");
                establecerFilaWord(tabla.getRow(0), bloque.encabezado(), "Clientes");
                tabla.getRow(0).setRepeatHeader(true);
                for (var fila : bloque.filas()) {
                    agregarFilaWord(tabla, fila.etiqueta(), numero(fila.cantidad()));
                }
                if (bloque.filas().isEmpty()) {
                    agregarFilaWord(tabla, "Sin datos", "—");
                }
                if (bloque.grafico() != null && graficos.containsKey(bloque.grafico())) {
                    agregarImagenWord(documento, graficos, bloque.grafico());
                }
            }

            documento.write(salida);
            return salida.toByteArray();
        }
    }

    public byte[] exportarClientesExcel(ReporteClientesDTO reporte) throws Exception {
        try (var salida = new ByteArrayOutputStream(); var libro = new XSSFWorkbook()) {
            var estiloTitulo = crearEstiloTitulo(libro);
            var estiloEncabezado = crearEstiloEncabezado(libro);
            for (var bloque : seccionesClientes(reporte)) {
                var hoja = libro.createSheet(bloque.titulo());
                var titulo = hoja.createRow(0).createCell(0);
                titulo.setCellValue(bloque.titulo());
                titulo.setCellStyle(estiloTitulo);
                var encabezados = hoja.createRow(1);
                var etiqueta = encabezados.createCell(0);
                etiqueta.setCellValue(bloque.encabezado());
                etiqueta.setCellStyle(estiloEncabezado);
                var cantidad = encabezados.createCell(1);
                cantidad.setCellValue("Clientes");
                cantidad.setCellStyle(estiloEncabezado);

                // El generador de gráficos de Excel lee las filas de datos desde el índice 2.
                int indice = 2;
                for (var fila : bloque.filas()) {
                    var renglon = hoja.createRow(indice++);
                    renglon.createCell(0).setCellValue(fila.etiqueta());
                    renglon.createCell(1).setCellValue(fila.cantidad());
                }
                hoja.getRow(0).createCell(2).setCellValue(periodoClientes(reporte));
                hoja.setColumnWidth(0, 38 * 256);
                hoja.setColumnWidth(1, 14 * 256);
                hoja.createFreezePane(0, 2);
                if (bloque.grafico() != null && !bloque.filas().isEmpty()) {
                    crearGraficoExcel(hoja, bloque.titulo(), bloque.encabezado(), "Clientes",
                            0, 1, indice - 1, 3, 2, 12, 18);
                }
            }

            libro.write(salida);
            return salida.toByteArray();
        }
    }

    // =========================================================
    // 1. EXPORTACIÓN PDF
    // =========================================================

    public byte[] exportarVentasPdf(
            ReporteVentasDTO reporte,
            Map<String, String> graficos) {

        validarReporte(reporte);

        try (ByteArrayOutputStream salida = new ByteArrayOutputStream()) {

            Document documento = new Document(
                    PageSize.A4,
                    36,
                    36,
                    40,
                    40);

            PdfWriter.getInstance(documento, salida);

            documento.open();

            Font titulo = new Font(Font.HELVETICA, 18, Font.BOLD);
            Font subtitulo = new Font(Font.HELVETICA, 11, Font.NORMAL);
            Font encabezado = new Font(Font.HELVETICA, 9, Font.BOLD);
            Font normal = new Font(Font.HELVETICA, 9, Font.NORMAL);
            Font seccion = new Font(Font.HELVETICA, 13, Font.BOLD);

            documento.add(new Paragraph(
                    "REPORTE DE VENTAS",
                    titulo));

            documento.add(new Paragraph(
                    "Academia de Karate Sunkku Sinchi",
                    subtitulo));

            documento.add(new Paragraph(
                    "Período: " + formatoFecha(reporte.fechaInicio())
                            + " al " + formatoFecha(reporte.fechaFin()),
                    normal));

            documento.add(new Paragraph(
                    "Generado: " + fechaHoraGeneracion(),
                    normal));

            documento.add(new Paragraph(" "));

            agregarTituloPDF(documento, "Indicadores generales", seccion);

            PdfPTable tablaIndicadores = new PdfPTable(2);
            tablaIndicadores.setWidthPercentage(100);
            tablaIndicadores.setWidths(new float[] { 2, 3 });

            ReporteVentasDTO.Indicadores indicadores = reporte.indicadores();

            agregarFilaPDF(
                    tablaIndicadores,
                    "Cantidad de ventas",
                    numero(indicadores.cantidadVentas()),
                    encabezado,
                    normal);

            agregarFilaPDF(
                    tablaIndicadores,
                    "Importe total vendido",
                    moneda(indicadores.importeTotal()),
                    encabezado,
                    normal);

            agregarFilaPDF(
                    tablaIndicadores,
                    "Importe promedio",
                    moneda(indicadores.importePromedio()),
                    encabezado,
                    normal);

            agregarFilaPDF(
                    tablaIndicadores,
                    "Venta máxima",
                    moneda(indicadores.ventaMaxima()),
                    encabezado,
                    normal);

            agregarFilaPDF(
                    tablaIndicadores,
                    "Venta mínima",
                    moneda(indicadores.ventaMinima()),
                    encabezado,
                    normal);

            documento.add(tablaIndicadores);

            // Ventas destacadas

            agregarTituloPDF(documento, "Ventas destacadas", seccion);

            PdfPTable tablaDestacadas = new PdfPTable(3);
            tablaDestacadas.setWidthPercentage(100);

            agregarEncabezadosPDF(
                    tablaDestacadas,
                    encabezado,
                    "Tipo",
                    "Venta",
                    "Importe");

            if (reporte.ventaMayor() != null) {
                agregarCeldasPDF(
                        tablaDestacadas,
                        normal,
                        "Mayor importe",
                        "#" + reporte.ventaMayor().ventaId(),
                        moneda(reporte.ventaMayor().importe()));
            }

            if (reporte.ventaMenor() != null) {
                agregarCeldasPDF(
                        tablaDestacadas,
                        normal,
                        "Menor importe",
                        "#" + reporte.ventaMenor().ventaId(),
                        moneda(reporte.ventaMenor().importe()));
            }

            documento.add(tablaDestacadas);

            // Gráfico mensual

            agregarTituloPDF(
                    documento,
                    "Evolución mensual de ventas",
                    seccion);

            agregarImagenPDF(
                    documento,
                    graficos,
                    "ventasMensuales");

            // Tabla mensual

            PdfPTable tablaMensual = new PdfPTable(3);
            tablaMensual.setWidthPercentage(100);

            agregarEncabezadosPDF(
                    tablaMensual,
                    encabezado,
                    "Período",
                    "Cantidad",
                    "Importe vendido");

            for (ReporteVentasDTO.VentaMensual item : reporte.ventasPorMes()) {
                agregarCeldasPDF(
                        tablaMensual,
                        normal,
                        item.periodo(),
                        numero(item.cantidadVentas()),
                        moneda(item.importeTotal()));
            }

            documento.add(tablaMensual);

            // Productos

            agregarTituloPDF(
                    documento,
                    "Productos más vendidos",
                    seccion);

            agregarImagenPDF(
                    documento,
                    graficos,
                    "productosVendidos");

            PdfPTable tablaProductos = new PdfPTable(3);
            tablaProductos.setWidthPercentage(100);

            agregarEncabezadosPDF(
                    tablaProductos,
                    encabezado,
                    "Producto",
                    "Unidades",
                    "Importe");

            for (ReporteVentasDTO.ProductoVendido item : ordenarProductos(reporte.productosMasVendidos())) {

                agregarCeldasPDF(
                        tablaProductos,
                        normal,
                        texto(item.nombre()),
                        numero(item.cantidadVendida()),
                        moneda(item.importeVendido()));
            }

            documento.add(tablaProductos);

            // Servicios

            agregarTituloPDF(
                    documento,
                    "Servicios más vendidos",
                    seccion);

            agregarImagenPDF(
                    documento,
                    graficos,
                    "serviciosVendidos");

            PdfPTable tablaServicios = new PdfPTable(3);
            tablaServicios.setWidthPercentage(100);

            agregarEncabezadosPDF(
                    tablaServicios,
                    encabezado,
                    "Servicio",
                    "Unidades",
                    "Importe");

            for (ReporteVentasDTO.ServicioVendido item : ordenarServicios(reporte.serviciosMasVendidos())) {

                agregarCeldasPDF(
                        tablaServicios,
                        normal,
                        texto(item.nombre()),
                        numero(item.cantidadVendida()),
                        moneda(item.importeVendido()));
            }

            documento.add(tablaServicios);

            documento.close();

            return salida.toByteArray();

        } catch (Exception e) {
            throw new IllegalStateException(
                    "No se pudo generar el reporte PDF de ventas.",
                    e);
        }
    }

    // =========================================================
    // 2. EXPORTACIÓN WORD
    // =========================================================

    public byte[] exportarVentasWord(
            ReporteVentasDTO reporte,
            Map<String, String> graficos) {

        validarReporte(reporte);

        try (
                XWPFDocument documento = new XWPFDocument();
                ByteArrayOutputStream salida = new ByteArrayOutputStream()) {

            agregarTituloWord(documento, "REPORTE DE VENTAS", 20);

            agregarTextoWord(
                    documento,
                    "Academia de Karate Sunkku Sinchi",
                    true);

            agregarTextoWord(
                    documento,
                    "Período: " + formatoFecha(reporte.fechaInicio())
                            + " al " + formatoFecha(reporte.fechaFin()),
                    false);

            agregarTextoWord(
                    documento,
                    "Generado: " + fechaHoraGeneracion(),
                    false);

            agregarTituloWord(documento, "Indicadores generales", 14);

            XWPFTable indicadores = documento.createTable(1, 2);

            establecerFilaWord(
                    indicadores.getRow(0),
                    "Indicador",
                    "Resultado");

            ReporteVentasDTO.Indicadores datos = reporte.indicadores();

            agregarFilaWord(
                    indicadores,
                    "Cantidad de ventas",
                    numero(datos.cantidadVentas()));

            agregarFilaWord(
                    indicadores,
                    "Importe total",
                    moneda(datos.importeTotal()));

            agregarFilaWord(
                    indicadores,
                    "Importe promedio",
                    moneda(datos.importePromedio()));

            agregarFilaWord(
                    indicadores,
                    "Venta máxima",
                    moneda(datos.ventaMaxima()));

            agregarFilaWord(
                    indicadores,
                    "Venta mínima",
                    moneda(datos.ventaMinima()));

            agregarTituloWord(documento, "Ventas destacadas", 14);

            XWPFTable destacadas = documento.createTable(1, 3);

            establecerFilaWord(
                    destacadas.getRow(0),
                    "Tipo",
                    "Venta",
                    "Importe");

            if (reporte.ventaMayor() != null) {
                agregarFilaWord(
                        destacadas,
                        "Mayor importe",
                        "#" + reporte.ventaMayor().ventaId(),
                        moneda(reporte.ventaMayor().importe()));
            }

            if (reporte.ventaMenor() != null) {
                agregarFilaWord(
                        destacadas,
                        "Menor importe",
                        "#" + reporte.ventaMenor().ventaId(),
                        moneda(reporte.ventaMenor().importe()));
            }

            // Evolución mensual

            agregarTituloWord(
                    documento,
                    "Evolución mensual de ventas",
                    14);

            agregarImagenWord(
                    documento,
                    graficos,
                    "ventasMensuales");

            XWPFTable mensual = documento.createTable(1, 3);

            establecerFilaWord(
                    mensual.getRow(0),
                    "Período",
                    "Cantidad",
                    "Importe");

            for (ReporteVentasDTO.VentaMensual item : reporte.ventasPorMes()) {

                agregarFilaWord(
                        mensual,
                        item.periodo(),
                        numero(item.cantidadVentas()),
                        moneda(item.importeTotal()));
            }

            // Productos

            agregarTituloWord(
                    documento,
                    "Productos más vendidos",
                    14);

            agregarImagenWord(
                    documento,
                    graficos,
                    "productosVendidos");

            XWPFTable productos = documento.createTable(1, 3);

            establecerFilaWord(
                    productos.getRow(0),
                    "Producto",
                    "Unidades",
                    "Importe");

            for (ReporteVentasDTO.ProductoVendido item : ordenarProductos(reporte.productosMasVendidos())) {

                agregarFilaWord(
                        productos,
                        texto(item.nombre()),
                        numero(item.cantidadVendida()),
                        moneda(item.importeVendido()));
            }

            // Servicios

            agregarTituloWord(
                    documento,
                    "Servicios más vendidos",
                    14);

            agregarImagenWord(
                    documento,
                    graficos,
                    "serviciosVendidos");

            XWPFTable servicios = documento.createTable(1, 3);

            establecerFilaWord(
                    servicios.getRow(0),
                    "Servicio",
                    "Unidades",
                    "Importe");

            for (ReporteVentasDTO.ServicioVendido item : ordenarServicios(reporte.serviciosMasVendidos())) {

                agregarFilaWord(
                        servicios,
                        texto(item.nombre()),
                        numero(item.cantidadVendida()),
                        moneda(item.importeVendido()));
            }

            documento.write(salida);

            return salida.toByteArray();

        } catch (Exception e) {
            throw new IllegalStateException(
                    "No se pudo generar el reporte Word de ventas.",
                    e);
        }
    }

    // =========================================================
    // 3. EXPORTACIÓN EXCEL
    // =========================================================

    public byte[] exportarVentasExcel(ReporteVentasDTO reporte) {

        validarReporte(reporte);

        try (
                XSSFWorkbook libro = new XSSFWorkbook();
                ByteArrayOutputStream salida = new ByteArrayOutputStream()) {

            CellStyle estiloTitulo = crearEstiloTitulo(libro);
            CellStyle estiloEncabezado = crearEstiloEncabezado(libro);
            CellStyle estiloMoneda = crearEstiloMoneda(libro);
            CellStyle estiloFecha = crearEstiloFecha(libro);

            // -------------------------------------------------
            // HOJA 1: RESUMEN
            // -------------------------------------------------

            XSSFSheet resumen = libro.createSheet("Resumen");

            crearTituloExcel(
                    resumen,
                    "REPORTE DE VENTAS",
                    estiloTitulo);

            crearFilaExcel(
                    resumen,
                    2,
                    "Período",
                    formatoFecha(reporte.fechaInicio())
                            + " al "
                            + formatoFecha(reporte.fechaFin()));

            crearFilaExcel(
                    resumen,
                    3,
                    "Generado",
                    fechaHoraGeneracion());

            crearFilaExcel(
                    resumen,
                    5,
                    "Indicador",
                    "Resultado",
                    estiloEncabezado);

            ReporteVentasDTO.Indicadores indicadores = reporte.indicadores();

            crearFilaExcel(
                    resumen,
                    6,
                    "Cantidad de ventas",
                    indicadores.cantidadVentas());

            crearFilaExcel(
                    resumen,
                    7,
                    "Importe total",
                    decimal(indicadores.importeTotal()),
                    estiloMoneda);

            crearFilaExcel(
                    resumen,
                    8,
                    "Importe promedio",
                    decimal(indicadores.importePromedio()),
                    estiloMoneda);

            crearFilaExcel(
                    resumen,
                    9,
                    "Venta máxima",
                    decimal(indicadores.ventaMaxima()),
                    estiloMoneda);

            crearFilaExcel(
                    resumen,
                    10,
                    "Venta mínima",
                    decimal(indicadores.ventaMinima()),
                    estiloMoneda);

            crearFilaExcel(
                    resumen,
                    12,
                    "Venta destacada",
                    "Identificador",
                    "Importe",
                    estiloEncabezado);

            if (reporte.ventaMayor() != null) {
                crearFilaExcel(
                        resumen,
                        13,
                        "Mayor importe",
                        reporte.ventaMayor().ventaId(),
                        decimal(reporte.ventaMayor().importe()),
                        estiloMoneda);
            }

            if (reporte.ventaMenor() != null) {
                crearFilaExcel(
                        resumen,
                        14,
                        "Menor importe",
                        reporte.ventaMenor().ventaId(),
                        decimal(reporte.ventaMenor().importe()),
                        estiloMoneda);
            }

            ajustarColumnas(resumen, 3);

            // -------------------------------------------------
            // HOJA 2: VENTAS MENSUALES
            // -------------------------------------------------

            XSSFSheet mensual = libro.createSheet("Ventas mensuales");

            crearTituloExcel(
                    mensual,
                    "EVOLUCIÓN MENSUAL DE VENTAS",
                    estiloTitulo);

            crearFilaExcel(
                    mensual,
                    1,
                    "Período",
                    "Cantidad de ventas",
                    "Importe vendido",
                    estiloEncabezado);

            int filaMensual = 2;

            for (ReporteVentasDTO.VentaMensual item : reporte.ventasPorMes()) {

                Row fila = mensual.createRow(filaMensual++);

                fila.createCell(0).setCellValue(item.periodo());

                fila.createCell(1).setCellValue(
                        valorDouble(item.cantidadVentas()));

                Cell importe = fila.createCell(2);

                importe.setCellValue(
                        decimal(item.importeTotal()));

                importe.setCellStyle(estiloMoneda);
            }

            crearGraficoExcel(
                    mensual,
                    "Cantidad de ventas por mes",
                    "Período",
                    "Cantidad",
                    0,
                    1,
                    filaMensual - 1,
                    4,
                    1,
                    12,
                    17);

            crearGraficoExcel(
                    mensual,
                    "Importe vendido por mes",
                    "Período",
                    "Importe (S/)",
                    0,
                    2,
                    filaMensual - 1,
                    4,
                    19,
                    12,
                    35);

            ajustarColumnas(mensual, 3);

            // -------------------------------------------------
            // HOJA 3: PRODUCTOS
            // -------------------------------------------------

            XSSFSheet productos = libro.createSheet("Productos");

            crearTituloExcel(
                    productos,
                    "PRODUCTOS MÁS VENDIDOS",
                    estiloTitulo);

            crearFilaExcel(
                    productos,
                    1,
                    "Producto",
                    "Unidades vendidas",
                    "Importe vendido",
                    estiloEncabezado);

            int filaProductos = 2;

            for (ReporteVentasDTO.ProductoVendido item : ordenarProductos(reporte.productosMasVendidos())) {

                Row fila = productos.createRow(filaProductos++);

                fila.createCell(0).setCellValue(texto(item.nombre()));

                fila.createCell(1).setCellValue(
                        valorDouble(item.cantidadVendida()));

                Cell importe = fila.createCell(2);

                importe.setCellValue(
                        decimal(item.importeVendido()));

                importe.setCellStyle(estiloMoneda);
            }

            if (filaProductos == 2) {
                productos.createRow(filaProductos++).createCell(0)
                        .setCellValue("Sin datos");
            }

            crearGraficoExcel(
                    productos,
                    "Productos más vendidos",
                    "Producto",
                    "Unidades",
                    0,
                    1,
                    filaProductos - 1,
                    4,
                    1,
                    12,
                    17);

            ajustarColumnas(productos, 3);

            // -------------------------------------------------
            // HOJA 4: SERVICIOS
            // -------------------------------------------------

            XSSFSheet servicios = libro.createSheet("Servicios");

            crearTituloExcel(
                    servicios,
                    "SERVICIOS MÁS VENDIDOS",
                    estiloTitulo);

            crearFilaExcel(
                    servicios,
                    1,
                    "Servicio",
                    "Unidades vendidas",
                    "Importe vendido",
                    estiloEncabezado);

            int filaServicios = 2;

            for (ReporteVentasDTO.ServicioVendido item : ordenarServicios(reporte.serviciosMasVendidos())) {

                Row fila = servicios.createRow(filaServicios++);

                fila.createCell(0).setCellValue(texto(item.nombre()));

                fila.createCell(1).setCellValue(
                        valorDouble(item.cantidadVendida()));

                Cell importe = fila.createCell(2);

                importe.setCellValue(
                        decimal(item.importeVendido()));

                importe.setCellStyle(estiloMoneda);
            }

            if (filaServicios == 2) {
                servicios.createRow(filaServicios++).createCell(0)
                        .setCellValue("Sin datos");
            }

            crearGraficoExcel(
                    servicios,
                    "Servicios más vendidos",
                    "Servicio",
                    "Unidades",
                    0,
                    1,
                    filaServicios - 1,
                    4,
                    1,
                    12,
                    17);

            ajustarColumnas(servicios, 3);

            // Congelar encabezados

            mensual.createFreezePane(0, 2);
            productos.createFreezePane(0, 2);
            servicios.createFreezePane(0, 2);

            libro.write(salida);

            return salida.toByteArray();

        } catch (Exception e) {
            throw new IllegalStateException(
                    "No se pudo generar el reporte Excel de ventas.",
                    e);
        }
    }

    // =========================================================
    // 3.1 EXPORTACIÓN PDF - INGRESOS
    // =========================================================

    public byte[] exportarIngresosPdf(
            ReporteIngresosDTO reporte,
            Map<String, String> graficos) {

        validarReporteIngresos(reporte);

        try (ByteArrayOutputStream salida = new ByteArrayOutputStream()) {

            Document documento = new Document(
                    PageSize.A4,
                    36,
                    36,
                    40,
                    40);

            PdfWriter.getInstance(documento, salida);

            documento.open();

            Font titulo = new Font(Font.HELVETICA, 18, Font.BOLD);
            Font subtitulo = new Font(Font.HELVETICA, 11, Font.NORMAL);
            Font encabezado = new Font(Font.HELVETICA, 9, Font.BOLD);
            Font normal = new Font(Font.HELVETICA, 9, Font.NORMAL);
            Font seccion = new Font(Font.HELVETICA, 13, Font.BOLD);

            documento.add(new Paragraph(
                    "REPORTE DE INGRESOS",
                    titulo));

            documento.add(new Paragraph(
                    "Academia de Karate Sunkku Sinchi",
                    subtitulo));

            documento.add(new Paragraph(
                    "Período: " + formatoFecha(reporte.fechaInicio())
                            + " al " + formatoFecha(reporte.fechaFin()),
                    normal));

            documento.add(new Paragraph(
                    "Generado: " + fechaHoraGeneracion(),
                    normal));

            documento.add(new Paragraph(" "));

            agregarTituloPDF(documento, "Indicadores generales", seccion);

            PdfPTable tablaIndicadores = new PdfPTable(2);
            tablaIndicadores.setWidthPercentage(100);
            tablaIndicadores.setWidths(new float[] { 2, 3 });

            ReporteIngresosDTO.Indicadores indicadores = reporte.indicadores();

            agregarFilaPDF(
                    tablaIndicadores,
                    "Cantidad de pagos confirmados",
                    numero(indicadores.cantidadPagos()),
                    encabezado,
                    normal);

            agregarFilaPDF(
                    tablaIndicadores,
                    "Importe total recaudado",
                    moneda(indicadores.importeTotal()),
                    encabezado,
                    normal);

            agregarFilaPDF(
                    tablaIndicadores,
                    "Importe promedio por pago",
                    moneda(indicadores.importePromedio()),
                    encabezado,
                    normal);

            agregarFilaPDF(
                    tablaIndicadores,
                    "Pago máximo",
                    moneda(indicadores.pagoMaximo()),
                    encabezado,
                    normal);

            agregarFilaPDF(
                    tablaIndicadores,
                    "Pago mínimo",
                    moneda(indicadores.pagoMinimo()),
                    encabezado,
                    normal);

            documento.add(tablaIndicadores);

            // Pagos destacados

            agregarTituloPDF(documento, "Pagos destacados", seccion);

            PdfPTable tablaDestacadas = new PdfPTable(4);
            tablaDestacadas.setWidthPercentage(100);
            tablaDestacadas.setWidths(new float[] { 2, 1.5f, 2.5f, 2 });

            agregarEncabezadosPDF(
                    tablaDestacadas,
                    encabezado,
                    "Tipo",
                    "Pago",
                    "Forma de pago",
                    "Importe");

            if (reporte.pagoMayor() != null) {
                agregarCeldasPDF(
                        tablaDestacadas,
                        normal,
                        "Mayor importe",
                        "#" + reporte.pagoMayor().pagoId(),
                        texto(reporte.pagoMayor().formaPago()),
                        moneda(reporte.pagoMayor().importe()));
            }

            if (reporte.pagoMenor() != null) {
                agregarCeldasPDF(
                        tablaDestacadas,
                        normal,
                        "Menor importe",
                        "#" + reporte.pagoMenor().pagoId(),
                        texto(reporte.pagoMenor().formaPago()),
                        moneda(reporte.pagoMenor().importe()));
            }

            documento.add(tablaDestacadas);

            // Evolución mensual

            agregarTituloPDF(
                    documento,
                    "Evolución mensual de ingresos",
                    seccion);

            agregarImagenPDF(
                    documento,
                    graficos,
                    "ingresosMensuales");

            PdfPTable tablaMensual = new PdfPTable(3);
            tablaMensual.setWidthPercentage(100);

            agregarEncabezadosPDF(
                    tablaMensual,
                    encabezado,
                    "Período",
                    "Cantidad de pagos",
                    "Importe recaudado");

            for (ReporteIngresosDTO.IngresoMensual item : reporte.ingresosPorMes()) {
                agregarCeldasPDF(
                        tablaMensual,
                        normal,
                        item.periodo(),
                        numero(item.cantidadPagos()),
                        moneda(item.importeTotal()));
            }

            documento.add(tablaMensual);

            // Ingresos por forma de pago

            agregarTituloPDF(
                    documento,
                    "Ingresos por forma de pago",
                    seccion);

            agregarImagenPDF(
                    documento,
                    graficos,
                    "ingresosPorFormaPago");

            PdfPTable tablaFormasPago = new PdfPTable(3);
            tablaFormasPago.setWidthPercentage(100);

            agregarEncabezadosPDF(
                    tablaFormasPago,
                    encabezado,
                    "Forma de pago",
                    "Cantidad de pagos",
                    "Importe recaudado");

            for (ReporteIngresosDTO.IngresoPorFormaPago item : ordenarFormasPago(reporte.ingresosPorFormaPago())) {

                agregarCeldasPDF(
                        tablaFormasPago,
                        normal,
                        texto(item.formaPago()),
                        numero(item.cantidadPagos()),
                        moneda(item.importeRecaudado()));
            }

            documento.add(tablaFormasPago);

            documento.close();

            return salida.toByteArray();

        } catch (Exception e) {
            throw new IllegalStateException(
                    "No se pudo generar el reporte PDF de ingresos.",
                    e);
        }
    }

    // =========================================================
    // 3.2 EXPORTACIÓN WORD - INGRESOS
    // =========================================================

    public byte[] exportarIngresosWord(
            ReporteIngresosDTO reporte,
            Map<String, String> graficos) {

        validarReporteIngresos(reporte);

        try (
                XWPFDocument documento = new XWPFDocument();
                ByteArrayOutputStream salida = new ByteArrayOutputStream()) {

            agregarTituloWord(documento, "REPORTE DE INGRESOS", 20);

            agregarTextoWord(
                    documento,
                    "Academia de Karate Sunkku Sinchi",
                    true);

            agregarTextoWord(
                    documento,
                    "Período: " + formatoFecha(reporte.fechaInicio())
                            + " al " + formatoFecha(reporte.fechaFin()),
                    false);

            agregarTextoWord(
                    documento,
                    "Generado: " + fechaHoraGeneracion(),
                    false);

            agregarTituloWord(documento, "Indicadores generales", 14);

            XWPFTable indicadores = documento.createTable(1, 2);

            establecerFilaWord(
                    indicadores.getRow(0),
                    "Indicador",
                    "Resultado");

            ReporteIngresosDTO.Indicadores datos = reporte.indicadores();

            agregarFilaWord(
                    indicadores,
                    "Cantidad de pagos confirmados",
                    numero(datos.cantidadPagos()));

            agregarFilaWord(
                    indicadores,
                    "Importe total recaudado",
                    moneda(datos.importeTotal()));

            agregarFilaWord(
                    indicadores,
                    "Importe promedio por pago",
                    moneda(datos.importePromedio()));

            agregarFilaWord(
                    indicadores,
                    "Pago máximo",
                    moneda(datos.pagoMaximo()));

            agregarFilaWord(
                    indicadores,
                    "Pago mínimo",
                    moneda(datos.pagoMinimo()));

            agregarTituloWord(documento, "Pagos destacados", 14);

            XWPFTable destacadas = documento.createTable(1, 4);

            establecerFilaWord(
                    destacadas.getRow(0),
                    "Tipo",
                    "Pago",
                    "Forma de pago",
                    "Importe");

            if (reporte.pagoMayor() != null) {
                agregarFilaWord(
                        destacadas,
                        "Mayor importe",
                        "#" + reporte.pagoMayor().pagoId(),
                        texto(reporte.pagoMayor().formaPago()),
                        moneda(reporte.pagoMayor().importe()));
            }

            if (reporte.pagoMenor() != null) {
                agregarFilaWord(
                        destacadas,
                        "Menor importe",
                        "#" + reporte.pagoMenor().pagoId(),
                        texto(reporte.pagoMenor().formaPago()),
                        moneda(reporte.pagoMenor().importe()));
            }

            // Evolución mensual

            agregarTituloWord(
                    documento,
                    "Evolución mensual de ingresos",
                    14);

            agregarImagenWord(
                    documento,
                    graficos,
                    "ingresosMensuales");

            XWPFTable mensual = documento.createTable(1, 3);

            establecerFilaWord(
                    mensual.getRow(0),
                    "Período",
                    "Cantidad de pagos",
                    "Importe recaudado");

            for (ReporteIngresosDTO.IngresoMensual item : reporte.ingresosPorMes()) {

                agregarFilaWord(
                        mensual,
                        item.periodo(),
                        numero(item.cantidadPagos()),
                        moneda(item.importeTotal()));
            }

            // Ingresos por forma de pago

            agregarTituloWord(
                    documento,
                    "Ingresos por forma de pago",
                    14);

            agregarImagenWord(
                    documento,
                    graficos,
                    "ingresosPorFormaPago");

            XWPFTable formasPago = documento.createTable(1, 3);

            establecerFilaWord(
                    formasPago.getRow(0),
                    "Forma de pago",
                    "Cantidad de pagos",
                    "Importe recaudado");

            for (ReporteIngresosDTO.IngresoPorFormaPago item : ordenarFormasPago(reporte.ingresosPorFormaPago())) {

                agregarFilaWord(
                        formasPago,
                        texto(item.formaPago()),
                        numero(item.cantidadPagos()),
                        moneda(item.importeRecaudado()));
            }

            documento.write(salida);

            return salida.toByteArray();

        } catch (Exception e) {
            throw new IllegalStateException(
                    "No se pudo generar el reporte Word de ingresos.",
                    e);
        }
    }

    // =========================================================
    // 3.3 EXPORTACIÓN EXCEL - INGRESOS
    // =========================================================

    public byte[] exportarIngresosExcel(ReporteIngresosDTO reporte) {

        validarReporteIngresos(reporte);

        try (
                XSSFWorkbook libro = new XSSFWorkbook();
                ByteArrayOutputStream salida = new ByteArrayOutputStream()) {

            CellStyle estiloTitulo = crearEstiloTitulo(libro);
            CellStyle estiloEncabezado = crearEstiloEncabezado(libro);
            CellStyle estiloMoneda = crearEstiloMoneda(libro);

            // -------------------------------------------------
            // HOJA 1: RESUMEN
            // -------------------------------------------------

            XSSFSheet resumen = libro.createSheet("Resumen");

            crearTituloExcel(
                    resumen,
                    "REPORTE DE INGRESOS",
                    estiloTitulo);

            crearFilaExcel(
                    resumen,
                    2,
                    "Período",
                    formatoFecha(reporte.fechaInicio())
                            + " al "
                            + formatoFecha(reporte.fechaFin()));

            crearFilaExcel(
                    resumen,
                    3,
                    "Generado",
                    fechaHoraGeneracion());

            crearFilaExcel(
                    resumen,
                    5,
                    "Indicador",
                    "Resultado",
                    estiloEncabezado);

            ReporteIngresosDTO.Indicadores indicadores = reporte.indicadores();

            crearFilaExcel(
                    resumen,
                    6,
                    "Cantidad de pagos confirmados",
                    indicadores.cantidadPagos());

            crearFilaExcel(
                    resumen,
                    7,
                    "Importe total recaudado",
                    decimal(indicadores.importeTotal()),
                    estiloMoneda);

            crearFilaExcel(
                    resumen,
                    8,
                    "Importe promedio por pago",
                    decimal(indicadores.importePromedio()),
                    estiloMoneda);

            crearFilaExcel(
                    resumen,
                    9,
                    "Pago máximo",
                    decimal(indicadores.pagoMaximo()),
                    estiloMoneda);

            crearFilaExcel(
                    resumen,
                    10,
                    "Pago mínimo",
                    decimal(indicadores.pagoMinimo()),
                    estiloMoneda);

            Row filaEncabezadoDestacados = resumen.createRow(12);

            String[] encabezadosDestacados = {
                    "Pago destacado",
                    "Identificador",
                    "Forma de pago",
                    "Importe"
            };

            for (int i = 0; i < encabezadosDestacados.length; i++) {

                Cell celda = filaEncabezadoDestacados.createCell(i);

                celda.setCellValue(encabezadosDestacados[i]);
                celda.setCellStyle(estiloEncabezado);
            }

            int filaDestacados = 13;

            if (reporte.pagoMayor() != null) {
                crearFilaExcelCuatro(
                        resumen,
                        filaDestacados++,
                        "Mayor importe",
                        reporte.pagoMayor().pagoId(),
                        texto(reporte.pagoMayor().formaPago()),
                        decimal(reporte.pagoMayor().importe()),
                        estiloMoneda);
            }

            if (reporte.pagoMenor() != null) {
                crearFilaExcelCuatro(
                        resumen,
                        filaDestacados++,
                        "Menor importe",
                        reporte.pagoMenor().pagoId(),
                        texto(reporte.pagoMenor().formaPago()),
                        decimal(reporte.pagoMenor().importe()),
                        estiloMoneda);
            }

            ajustarColumnas(resumen, 4);

            // -------------------------------------------------
            // HOJA 2: INGRESOS MENSUALES
            // -------------------------------------------------

            XSSFSheet mensual = libro.createSheet("Ingresos mensuales");

            crearTituloExcel(
                    mensual,
                    "EVOLUCIÓN MENSUAL DE INGRESOS",
                    estiloTitulo);

            crearFilaExcel(
                    mensual,
                    1,
                    "Período",
                    "Cantidad de pagos",
                    "Importe recaudado",
                    estiloEncabezado);

            int filaMensual = 2;

            for (ReporteIngresosDTO.IngresoMensual item : reporte.ingresosPorMes()) {

                Row fila = mensual.createRow(filaMensual++);

                fila.createCell(0).setCellValue(item.periodo());

                fila.createCell(1).setCellValue(
                        valorDouble(item.cantidadPagos()));

                Cell importe = fila.createCell(2);

                importe.setCellValue(
                        decimal(item.importeTotal()));

                importe.setCellStyle(estiloMoneda);
            }

            crearGraficoExcel(
                    mensual,
                    "Cantidad de pagos por mes",
                    "Período",
                    "Cantidad",
                    0,
                    1,
                    filaMensual - 1,
                    4,
                    1,
                    12,
                    17);

            crearGraficoExcel(
                    mensual,
                    "Importe recaudado por mes",
                    "Período",
                    "Importe (S/)",
                    0,
                    2,
                    filaMensual - 1,
                    4,
                    19,
                    12,
                    35);

            ajustarColumnas(mensual, 3);

            // -------------------------------------------------
            // HOJA 3: FORMAS DE PAGO
            // -------------------------------------------------

            XSSFSheet formasPago = libro.createSheet("Formas de pago");

            crearTituloExcel(
                    formasPago,
                    "INGRESOS POR FORMA DE PAGO",
                    estiloTitulo);

            crearFilaExcel(
                    formasPago,
                    1,
                    "Forma de pago",
                    "Cantidad de pagos",
                    "Importe recaudado",
                    estiloEncabezado);

            int filaFormasPago = 2;

            for (ReporteIngresosDTO.IngresoPorFormaPago item : ordenarFormasPago(reporte.ingresosPorFormaPago())) {

                Row fila = formasPago.createRow(filaFormasPago++);

                fila.createCell(0).setCellValue(
                        texto(item.formaPago()));

                fila.createCell(1).setCellValue(
                        valorDouble(item.cantidadPagos()));

                Cell importe = fila.createCell(2);

                importe.setCellValue(
                        decimal(item.importeRecaudado()));

                importe.setCellStyle(estiloMoneda);
            }

            if (filaFormasPago == 2) {
                formasPago.createRow(filaFormasPago++).createCell(0)
                        .setCellValue("Sin datos");
            }

            crearGraficoExcel(
                    formasPago,
                    "Ingresos por forma de pago",
                    "Forma de pago",
                    "Importe (S/)",
                    0,
                    2,
                    filaFormasPago - 1,
                    4,
                    1,
                    12,
                    17);

            ajustarColumnas(formasPago, 3);

            // Congelar encabezados

            mensual.createFreezePane(0, 2);
            formasPago.createFreezePane(0, 2);

            libro.write(salida);

            return salida.toByteArray();

        } catch (Exception e) {
            throw new IllegalStateException(
                    "No se pudo generar el reporte Excel de ingresos.",
                    e);
        }
    }

    // =========================================================
    // 3.4 VALIDACIÓN Y ORDENAMIENTO - INGRESOS
    // =========================================================

    private void validarReporteIngresos(ReporteIngresosDTO reporte) {

        if (reporte == null) {
            throw new IllegalArgumentException(
                    "El reporte de ingresos no puede ser nulo.");
        }

        if (reporte.fechaInicio() == null
                || reporte.fechaFin() == null) {

            throw new IllegalArgumentException(
                    "El período del reporte es obligatorio.");
        }

        if (reporte.fechaInicio().isAfter(reporte.fechaFin())) {
            throw new IllegalArgumentException(
                    "El período del reporte no es válido.");
        }

        if (reporte.indicadores() == null) {
            throw new IllegalArgumentException(
                    "Los indicadores del reporte son obligatorios.");
        }
    }

    private List<ReporteIngresosDTO.IngresoPorFormaPago> ordenarFormasPago(
            List<ReporteIngresosDTO.IngresoPorFormaPago> lista) {

        if (lista == null) {
            return List.of();
        }

        return lista.stream()
                .sorted((a, b) -> {
                    int comparacion = b.importeRecaudado().compareTo(
                            a.importeRecaudado());

                    if (comparacion != 0) {
                        return comparacion;
                    }

                    return texto(a.formaPago()).compareToIgnoreCase(
                            texto(b.formaPago()));
                })
                .toList();
    }

    private void crearFilaExcelCuatro(
            XSSFSheet hoja,
            int numeroFila,
            String columna1,
            Long columna2,
            String columna3,
            double columna4,
            CellStyle estiloMoneda) {

        Row fila = hoja.createRow(numeroFila);

        fila.createCell(0).setCellValue(columna1);

        fila.createCell(1).setCellValue(
                valorDouble(columna2));

        fila.createCell(2).setCellValue(columna3);

        Cell importe = fila.createCell(3);

        importe.setCellValue(columna4);
        importe.setCellStyle(estiloMoneda);
    }

    // =========================================================
    // 4. GRÁFICOS NATIVOS EXCEL
    // =========================================================

    private void crearGraficoExcel(
            XSSFSheet hoja,
            String titulo,
            String tituloCategoria,
            String tituloValores,
            int columnaCategorias,
            int columnaValores,
            int ultimaFila,
            int columnaInicio,
            int filaInicio,
            int columnaFin,
            int filaFin) {

        if (ultimaFila < 2) {
            return;
        }

        XSSFDrawing drawing = hoja.createDrawingPatriarch();

        XSSFClientAnchor anchor = drawing.createAnchor(
                0,
                0,
                0,
                0,
                columnaInicio,
                filaInicio,
                columnaFin,
                filaFin);

        XSSFChart chart = drawing.createChart(anchor);

        chart.setTitleText(titulo);
        chart.setTitleOverlay(false);

        XDDFChartLegend legend = chart.getOrAddLegend();
        legend.setPosition(LegendPosition.BOTTOM);

        XDDFCategoryAxis ejeCategoria = chart.createCategoryAxis(AxisPosition.BOTTOM);

        ejeCategoria.setTitle(tituloCategoria);

        XDDFValueAxis ejeValores = chart.createValueAxis(AxisPosition.LEFT);

        ejeValores.setTitle(tituloValores);
        ejeValores.setCrosses(
                org.apache.poi.xddf.usermodel.chart.AxisCrosses.AUTO_ZERO);

        XDDFChartData datos = chart.createData(
                ChartTypes.BAR,
                ejeCategoria,
                ejeValores);

        XDDFBarChartData barras = (XDDFBarChartData) datos;

        barras.setBarDirection(BarDirection.BAR);

        CellRangeAddress rangoCategorias = new CellRangeAddress(
                2,
                ultimaFila,
                columnaCategorias,
                columnaCategorias);

        CellRangeAddress rangoValores = new CellRangeAddress(
                2,
                ultimaFila,
                columnaValores,
                columnaValores);

        var categorias = XDDFDataSourcesFactory.fromStringCellRange(
                hoja,
                rangoCategorias);

        var valores = XDDFDataSourcesFactory.fromNumericCellRange(
                hoja,
                rangoValores);

        XDDFChartData.Series serie = barras.addSeries(
                categorias,
                valores);

        serie.setTitle(tituloValores, null);

        chart.plot(barras);
    }

    // =========================================================
    // 5. IMÁGENES PARA PDF
    // =========================================================

    private void agregarImagenPDF(
            Document documento,
            Map<String, String> graficos,
            String clave) throws Exception {

        byte[] imagen = obtenerImagen(graficos, clave);

        if (imagen == null) {
            return;
        }

        Image grafico = Image.getInstance(imagen);

        grafico.scaleToFit(
                PageSize.A4.getWidth() - 80,
                280);

        grafico.setAlignment(Element.ALIGN_CENTER);

        documento.add(grafico);
        documento.add(new Paragraph(" "));
    }

    // =========================================================
    // 6. IMÁGENES PARA WORD
    // =========================================================

    private void agregarImagenWord(
            XWPFDocument documento,
            Map<String, String> graficos,
            String clave) throws Exception {

        byte[] imagen = obtenerImagen(graficos, clave);

        if (imagen == null) {
            throw new IllegalArgumentException(
                    "No se recibió la imagen del gráfico: " + clave);
        }

        XWPFParagraph parrafo = documento.createParagraph();

        parrafo.setAlignment(ParagraphAlignment.CENTER);

        XWPFRun run = parrafo.createRun();

        run.addPicture(
                new ByteArrayInputStream(imagen),
                XWPFDocument.PICTURE_TYPE_PNG,
                clave + ".png",
                Units.toEMU(500),
                Units.toEMU(260));
    }

    private byte[] obtenerImagen(
            Map<String, String> graficos,
            String clave) {

        if (graficos == null || graficos.get(clave) == null
                || graficos.get(clave).isBlank()) {
            return null;
        }

        String contenido = graficos.get(clave);

        int separador = contenido.indexOf(',');

        if (contenido.startsWith("data:image/") && separador >= 0) {
            contenido = contenido.substring(separador + 1);
        }

        try {
            byte[] imagen = Base64.getDecoder().decode(contenido);

            if (imagen.length == 0 || imagen.length > 8 * 1024 * 1024) {
                throw new IllegalArgumentException(
                        "El tamaño del gráfico no es válido.");
            }

            return imagen;

        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "La imagen del gráfico " + clave + " no es válida.",
                    e);
        }
    }

    // =========================================================
    // 7. TABLAS PDF
    // =========================================================

    private void agregarTituloPDF(
            Document documento,
            String titulo,
            Font fuente) throws Exception {

        Paragraph parrafo = new Paragraph(titulo, fuente);
        parrafo.setSpacingBefore(12);
        parrafo.setSpacingAfter(7);

        documento.add(parrafo);
    }

    private void agregarFilaPDF(
            PdfPTable tabla,
            String etiqueta,
            String valor,
            Font encabezado,
            Font normal) {

        agregarCeldaPDF(tabla, etiqueta, encabezado);
        agregarCeldaPDF(tabla, valor, normal);
    }

    private void agregarEncabezadosPDF(
            PdfPTable tabla,
            Font fuente,
            String... valores) {

        for (String valor : valores) {

            PdfPCell celda = new PdfPCell(
                    new Phrase(valor, fuente));

            celda.setHorizontalAlignment(Element.ALIGN_CENTER);
            celda.setPadding(6);

            tabla.addCell(celda);
        }
    }

    private void agregarCeldasPDF(
            PdfPTable tabla,
            Font fuente,
            String... valores) {

        for (String valor : valores) {
            agregarCeldaPDF(tabla, valor, fuente);
        }
    }

    private void agregarCeldaPDF(
            PdfPTable tabla,
            String valor,
            Font fuente) {

        PdfPCell celda = new PdfPCell(
                new Phrase(valor == null ? "" : valor, fuente));

        celda.setPadding(5);

        tabla.addCell(celda);
    }

    // =========================================================
    // 8. TABLAS WORD
    // =========================================================

    private void agregarTituloWord(
            XWPFDocument documento,
            String titulo,
            int tamanio) {

        XWPFParagraph parrafo = documento.createParagraph();

        XWPFRun run = parrafo.createRun();

        run.setText(titulo);
        run.setBold(true);
        run.setFontSize(tamanio);
        run.setFontFamily("Arial");
    }

    private void agregarTextoWord(
            XWPFDocument documento,
            String texto,
            boolean negrita) {

        XWPFParagraph parrafo = documento.createParagraph();

        XWPFRun run = parrafo.createRun();

        run.setText(texto);
        run.setBold(negrita);
        run.setFontSize(10);
        run.setFontFamily("Arial");
    }

    private void establecerFilaWord(
            XWPFTableRow fila,
            String... valores) {

        for (int i = 0; i < valores.length; i++) {

            XWPFTableCell celda = fila.getCell(i);

            celda.setText(
                    valores[i] == null ? "" : valores[i]);
        }
    }

    private void agregarFilaWord(
            XWPFTable tabla,
            String... valores) {

        XWPFTableRow fila = tabla.createRow();

        for (int i = 0; i < valores.length; i++) {

            XWPFTableCell celda = fila.getCell(i);

            celda.setText(
                    valores[i] == null ? "" : valores[i]);
        }
    }

    // =========================================================
    // 9. ESTILOS EXCEL
    // =========================================================

    private CellStyle crearEstiloTitulo(XSSFWorkbook libro) {

        CellStyle estilo = libro.createCellStyle();

        org.apache.poi.ss.usermodel.Font fuente = libro.createFont();

        fuente.setBold(true);
        fuente.setFontHeightInPoints((short) 16);

        estilo.setFont(fuente);

        return estilo;
    }

    private CellStyle crearEstiloEncabezado(XSSFWorkbook libro) {

        CellStyle estilo = libro.createCellStyle();

        org.apache.poi.ss.usermodel.Font fuente = libro.createFont();

        fuente.setBold(true);
        fuente.setColor(IndexedColors.WHITE.getIndex());

        estilo.setFont(fuente);

        estilo.setFillForegroundColor(
                IndexedColors.DARK_BLUE.getIndex());

        estilo.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        return estilo;
    }

    private CellStyle crearEstiloMoneda(XSSFWorkbook libro) {

        CellStyle estilo = libro.createCellStyle();

        DataFormat formato = libro.createDataFormat();

        estilo.setDataFormat(
                formato.getFormat("\"S/ \"#,##0.00"));

        return estilo;
    }

    private CellStyle crearEstiloFecha(XSSFWorkbook libro) {

        CellStyle estilo = libro.createCellStyle();

        DataFormat formato = libro.createDataFormat();

        estilo.setDataFormat(
                formato.getFormat("dd/mm/yyyy"));

        return estilo;
    }

    private void crearTituloExcel(
            XSSFSheet hoja,
            String titulo,
            CellStyle estilo) {

        Row fila = hoja.createRow(0);

        Cell celda = fila.createCell(0);

        celda.setCellValue(titulo);
        celda.setCellStyle(estilo);
    }

    private void crearFilaExcel(
            XSSFSheet hoja,
            int numeroFila,
            String columna1,
            String columna2) {

        Row fila = hoja.createRow(numeroFila);

        fila.createCell(0).setCellValue(columna1);
        fila.createCell(1).setCellValue(columna2);
    }

    private void crearFilaExcel(
            XSSFSheet hoja,
            int numeroFila,
            String columna1,
            String columna2,
            CellStyle estilo) {

        Row fila = hoja.createRow(numeroFila);

        Cell primera = fila.createCell(0);
        primera.setCellValue(columna1);
        primera.setCellStyle(estilo);

        Cell segunda = fila.createCell(1);
        segunda.setCellValue(columna2);
        segunda.setCellStyle(estilo);
    }

    private void crearFilaExcel(
            XSSFSheet hoja,
            int numeroFila,
            String columna1,
            String columna2,
            String columna3,
            CellStyle estilo) {

        Row fila = hoja.createRow(numeroFila);

        for (int i = 0; i < 3; i++) {

            Cell celda = fila.createCell(i);

            celda.setCellValue(
                    switch (i) {
                        case 0 -> columna1;
                        case 1 -> columna2;
                        default -> columna3;
                    });

            celda.setCellStyle(estilo);
        }
    }

    private void crearFilaExcel(
            XSSFSheet hoja,
            int numeroFila,
            String columna1,
            Long columna2) {

        Row fila = hoja.createRow(numeroFila);

        fila.createCell(0).setCellValue(columna1);

        fila.createCell(1).setCellValue(
                valorDouble(columna2));
    }

    private void crearFilaExcel(
            XSSFSheet hoja,
            int numeroFila,
            String columna1,
            double columna2,
            CellStyle estilo) {

        Row fila = hoja.createRow(numeroFila);

        fila.createCell(0).setCellValue(columna1);

        Cell celda = fila.createCell(1);

        celda.setCellValue(columna2);
        celda.setCellStyle(estilo);
    }

    private void crearFilaExcel(
            XSSFSheet hoja,
            int numeroFila,
            String columna1,
            Long columna2,
            double columna3,
            CellStyle estilo) {

        Row fila = hoja.createRow(numeroFila);

        fila.createCell(0).setCellValue(columna1);

        fila.createCell(1).setCellValue(
                valorDouble(columna2));

        Cell celda = fila.createCell(2);

        celda.setCellValue(columna3);
        celda.setCellStyle(estilo);
    }

    private void ajustarColumnas(
            XSSFSheet hoja,
            int cantidadColumnas) {

        for (int i = 0; i < cantidadColumnas; i++) {
            hoja.autoSizeColumn(i);
        }
    }

    // =========================================================
    // 10. VALIDACIONES Y UTILIDADES
    // =========================================================

    private void validarReporte(ReporteVentasDTO reporte) {

        if (reporte == null) {
            throw new IllegalArgumentException(
                    "El reporte de ventas no puede ser nulo.");
        }

        if (reporte.fechaInicio() == null
                || reporte.fechaFin() == null) {

            throw new IllegalArgumentException(
                    "El período del reporte es obligatorio.");
        }

        if (reporte.fechaInicio().isAfter(reporte.fechaFin())) {
            throw new IllegalArgumentException(
                    "El período del reporte no es válido.");
        }

        if (reporte.indicadores() == null) {
            throw new IllegalArgumentException(
                    "Los indicadores del reporte son obligatorios.");
        }
    }

    private List<ReporteVentasDTO.ProductoVendido> ordenarProductos(
            List<ReporteVentasDTO.ProductoVendido> lista) {

        if (lista == null) {
            return List.of();
        }

        return lista.stream()
                .sorted((a, b) -> {
                    int comparacion = Long.compare(
                            valorLong(b.cantidadVendida()),
                            valorLong(a.cantidadVendida()));

                    if (comparacion != 0) {
                        return comparacion;
                    }

                    return texto(a.nombre()).compareToIgnoreCase(
                            texto(b.nombre()));
                })
                .toList();
    }

    private List<ReporteVentasDTO.ServicioVendido> ordenarServicios(
            List<ReporteVentasDTO.ServicioVendido> lista) {

        if (lista == null) {
            return List.of();
        }

        return lista.stream()
                .sorted((a, b) -> {
                    int comparacion = Long.compare(
                            valorLong(b.cantidadVendida()),
                            valorLong(a.cantidadVendida()));

                    if (comparacion != 0) {
                        return comparacion;
                    }

                    return texto(a.nombre()).compareToIgnoreCase(
                            texto(b.nombre()));
                })
                .toList();
    }

    private String formatoFecha(java.time.LocalDate fecha) {
        return fecha == null ? "-" : fecha.format(FORMATO_FECHA);
    }

    private String fechaHoraGeneracion() {
        return LocalDateTime.now(ZONA_HORARIA)
                .format(FORMATO_FECHA_HORA);
    }

    private String numero(Long valor) {
        return NumberFormat.getIntegerInstance(LOCALE)
                .format(valorLong(valor));
    }

    private String moneda(BigDecimal valor) {
        NumberFormat formato = NumberFormat.getNumberInstance(LOCALE);

        formato.setMinimumFractionDigits(2);
        formato.setMaximumFractionDigits(2);

        return MONEDA + " " + formato.format(
                valor == null ? BigDecimal.ZERO : valor);
    }

    private String texto(String valor) {
        return valor == null || valor.isBlank()
                ? "Sin especificar"
                : valor;
    }

    private long valorLong(Long valor) {
        return valor == null ? 0L : valor;
    }

    private double valorDouble(Long valor) {
        return valorLong(valor);
    }

    private double decimal(BigDecimal valor) {
        return valor == null ? 0.0 : valor.doubleValue();
    }
}
