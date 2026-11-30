
package com.sunkku.sistema.kihonsystem.service;

import com.sunkku.sistema.kihonsystem.model.Cliente;
import com.sunkku.sistema.kihonsystem.model.Comprobante;
import com.sunkku.sistema.kihonsystem.model.DetalleVenta;
import com.sunkku.sistema.kihonsystem.model.Pago;
import com.sunkku.sistema.kihonsystem.model.Persona;
import com.sunkku.sistema.kihonsystem.model.Venta;
import com.sunkku.sistema.kihonsystem.repository.ComprobanteRepository;
import com.sunkku.sistema.kihonsystem.repository.PagoRepository;
import com.sunkku.sistema.kihonsystem.repository.VentaRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import org.openpdf.text.Document;
import org.openpdf.text.DocumentException;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.FontFactory;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ComprobanteService {

    private static final String SERIE = "B001";

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ComprobanteRepository comprobanteRepository;
    private final VentaRepository ventaRepository;
    private final PagoRepository pagoRepository;
    private final SupabaseStorageService storageService;

    @PersistenceContext
    private EntityManager entityManager;

    public ComprobanteService(
            ComprobanteRepository comprobanteRepository,
            VentaRepository ventaRepository,
            PagoRepository pagoRepository,
            SupabaseStorageService storageService) {

        this.comprobanteRepository = comprobanteRepository;
        this.ventaRepository = ventaRepository;
        this.pagoRepository = pagoRepository;
        this.storageService = storageService;
    }

    /**
     * Emite el comprobante interno de una venta completada.
     */
    @Transactional
    public Comprobante emitir(Long ventaId) {

        if (ventaId == null) {
            throw new IllegalArgumentException(
                    "El identificador de la venta es obligatorio.");
        }

        Venta venta = ventaRepository.buscarVentaConDetalles(ventaId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró la venta indicada."));

        if (!"COMPLETADA".equals(venta.getEstado())) {
            throw new IllegalStateException(
                    "Solo se pueden emitir comprobantes de ventas completadas.");
        }

        if (comprobanteRepository.existsByVentaId(ventaId)) {
            throw new IllegalStateException(
                    "Esta venta ya cuenta con un comprobante emitido.");
        }

        if (venta.getCliente() == null
                || venta.getCliente().getPersona() == null) {
            throw new IllegalStateException(
                    "La venta no tiene información del comprador.");
        }

        validarMontos(venta);

        List<Pago> pagosConfirmados = pagoRepository.findByVentaIdAndEstado(
                ventaId, "CONFIRMADO");

        if (pagosConfirmados == null || pagosConfirmados.isEmpty()) {
            throw new IllegalStateException(
                    "La venta no tiene pagos confirmados.");
        }

        Long correlativo = obtenerSiguienteCorrelativo();

        String numeroBoleta = String.format(
                Locale.ROOT,
                "%s-%08d",
                SERIE,
                correlativo);

        LocalDateTime fechaEmision = LocalDateTime.now();

        Comprobante comprobante = construirComprobante(
                venta,
                numeroBoleta,
                correlativo,
                fechaEmision);

        byte[] pdf = generarPdf(
                comprobante,
                venta,
                pagosConfirmados);

        String rutaPdf = subirPdf(pdf, ventaId);

        comprobante.setRutaPdf(rutaPdf);

        try {
            return comprobanteRepository.saveAndFlush(comprobante);

        } catch (DataIntegrityViolationException e) {
            throw new IllegalStateException(
                    "No se pudo registrar el comprobante. "
                            + "Verifica que la venta no tenga otro comprobante.",
                    e);
        }
    }

    /**
     * Obtiene un correlativo seguro mediante la secuencia PostgreSQL.
     */
    private Long obtenerSiguienteCorrelativo() {

        Number resultado = (Number) entityManager
                .createNativeQuery(
                        "SELECT nextval('comprobantes_correlativo_seq')")
                .getSingleResult();

        return resultado.longValue();
    }

    /**
     * Comprueba la consistencia de los importes de la venta.
     */
    private void validarMontos(Venta venta) {

        BigDecimal subtotal = normalizar(venta.getSubtotal());
        BigDecimal descuento = normalizar(venta.getDescuento());
        BigDecimal total = normalizar(venta.getTotal());

        if (subtotal.compareTo(BigDecimal.ZERO) < 0
                || descuento.compareTo(BigDecimal.ZERO) < 0
                || total.compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalStateException(
                    "Los importes de la venta no pueden ser negativos.");
        }

        BigDecimal totalCalculado = subtotal.subtract(descuento)
                .setScale(2, RoundingMode.HALF_UP);

        if (totalCalculado.compareTo(total) != 0) {
            throw new IllegalStateException(
                    "Los importes de la venta no son consistentes.");
        }
    }

    /**
     * Copia los datos del comprador para conservar el historial.
     */
    private Comprobante construirComprobante(
            Venta venta,
            String numeroBoleta,
            Long correlativo,
            LocalDateTime fechaEmision) {

        Cliente cliente = venta.getCliente();
        Persona persona = cliente.getPersona();

        Comprobante comprobante = new Comprobante();

        comprobante.setVenta(venta);
        comprobante.setNumeroBoleta(numeroBoleta);
        comprobante.setSerie(SERIE);
        comprobante.setCorrelativo(correlativo);
        comprobante.setFechaEmision(fechaEmision);

        comprobante.setCompradorNombre(persona.getNombre());
        comprobante.setCompradorApellido(persona.getApellido());

        comprobante.setCompradorTipoDocumento(
                persona.getTipoDocumento().getNombre());

        comprobante.setCompradorNumeroDocumento(
                persona.getNumeroDocumento());

        comprobante.setCompradorCorreo(persona.getCorreo());
        comprobante.setCompradorTelefono(persona.getTelefono());

        comprobante.setSubtotal(normalizar(venta.getSubtotal()));
        comprobante.setDescuento(normalizar(venta.getDescuento()));
        comprobante.setTotal(normalizar(venta.getTotal()));

        comprobante.setEstado("EMITIDA");

        return comprobante;
    }

    /**
     * Sube el PDF a Supabase Storage.
     */
    private String subirPdf(byte[] pdf, Long ventaId) {

        try {
            return storageService.subirPdfComprobante(pdf, ventaId);

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Se interrumpió la subida del comprobante a Supabase.",
                    e);

        } catch (IOException e) {

            throw new IllegalStateException(
                    "No se pudo subir el comprobante a Supabase Storage.",
                    e);
        }
    }

    /**
     * Genera el documento PDF interno.
     */
    private byte[] generarPdf(
            Comprobante comprobante,
            Venta venta,
            List<Pago> pagos) {

        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            Document document = new Document(
                    PageSize.A4, 40, 40, 40, 40);

            PdfWriter.getInstance(document, output);

            document.open();

            Font titulo = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD,
                    18,
                    Font.NORMAL,
                    Color.BLACK);

            Font subtitulo = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD,
                    11,
                    Font.NORMAL,
                    Color.BLACK);

            Font normal = FontFactory.getFont(
                    FontFactory.HELVETICA,
                    9,
                    Font.NORMAL,
                    Color.BLACK);

            Font pequeno = FontFactory.getFont(
                    FontFactory.HELVETICA,
                    8,
                    Font.NORMAL,
                    Color.DARK_GRAY);

            Font aviso = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD,
                    9,
                    Font.NORMAL,
                    Color.RED);

            Paragraph encabezado = new Paragraph(
                    "ACADEMIA DE KARATE SUNKKU SINCHI",
                    titulo);

            encabezado.setAlignment(Element.ALIGN_CENTER);
            document.add(encabezado);

            Paragraph nombreDocumento = new Paragraph(
                    "BOLETA INTERNA DE VENTA",
                    subtitulo);

            nombreDocumento.setAlignment(Element.ALIGN_CENTER);
            document.add(nombreDocumento);

            Paragraph numero = new Paragraph(
                    comprobante.getNumeroBoleta(),
                    subtitulo);

            numero.setAlignment(Element.ALIGN_CENTER);
            document.add(numero);

            Paragraph advertencia = new Paragraph(
                    "DOCUMENTO INTERNO - SIN VALIDEZ TRIBUTARIA",
                    aviso);

            advertencia.setAlignment(Element.ALIGN_CENTER);
            advertencia.setSpacingAfter(15);
            document.add(advertencia);

            agregarTitulo(
                    document, "DATOS DEL COMPRADOR", subtitulo);

            PdfPTable comprador = new PdfPTable(2);
            comprador.setWidthPercentage(100);
            comprador.setWidths(new float[] { 1, 2 });

            agregarFila(
                    comprador,
                    "Nombre:",
                    comprobante.getCompradorNombre() + " "
                            + comprobante.getCompradorApellido(),
                    normal);

            agregarFila(
                    comprador,
                    "Documento:",
                    comprobante.getCompradorTipoDocumento() + " - "
                            + comprobante.getCompradorNumeroDocumento(),
                    normal);

            agregarFila(
                    comprador,
                    "Correo:",
                    valorTexto(comprobante.getCompradorCorreo()),
                    normal);

            agregarFila(
                    comprador,
                    "Teléfono:",
                    valorTexto(comprobante.getCompradorTelefono()),
                    normal);

            document.add(comprador);

            Paragraph fecha = new Paragraph(
                    "Fecha de emisión: "
                            + comprobante.getFechaEmision()
                                    .format(FORMATO_FECHA),
                    normal);

            fecha.setSpacingBefore(10);
            fecha.setSpacingAfter(12);
            document.add(fecha);

            agregarTitulo(
                    document, "DETALLE DE LA VENTA", subtitulo);

            PdfPTable tablaDetalles = new PdfPTable(4);
            tablaDetalles.setWidthPercentage(100);
            tablaDetalles.setWidths(new float[] { 3, 1, 1, 1 });

            agregarCabecera(
                    tablaDetalles,
                    "Descripción",
                    "Cantidad",
                    "P. unitario",
                    "Subtotal");

            for (DetalleVenta detalle : venta.getDetalles()) {

                String descripcion;

                if (detalle.getProducto() != null) {
                    descripcion = detalle.getProducto().getNombre();

                } else if (detalle.getServicio() != null) {
                    descripcion = detalle.getServicio().getNombre();

                } else {
                    descripcion = "Artículo no identificado";
                }

                agregarCelda(tablaDetalles, descripcion, normal);

                agregarCelda(
                        tablaDetalles,
                        String.valueOf(detalle.getCantidad()),
                        normal);

                agregarCelda(
                        tablaDetalles,
                        formatoMoneda(detalle.getPrecioUnitario()),
                        normal);

                agregarCelda(
                        tablaDetalles,
                        formatoMoneda(detalle.getSubtotal()),
                        normal);
            }

            document.add(tablaDetalles);

            agregarTitulo(
                    document, "RESUMEN DE IMPORTES", subtitulo);

            PdfPTable resumen = new PdfPTable(2);
            resumen.setWidthPercentage(50);
            resumen.setHorizontalAlignment(Element.ALIGN_RIGHT);

            agregarFila(
                    resumen,
                    "Subtotal:",
                    formatoMoneda(comprobante.getSubtotal()),
                    normal);

            agregarFila(
                    resumen,
                    "Descuento:",
                    formatoMoneda(comprobante.getDescuento()),
                    normal);

            agregarFila(
                    resumen,
                    "TOTAL:",
                    formatoMoneda(comprobante.getTotal()),
                    subtitulo);

            document.add(resumen);

            agregarTitulo(
                    document, "PAGOS CONFIRMADOS", subtitulo);

            PdfPTable tablaPagos = new PdfPTable(4);
            tablaPagos.setWidthPercentage(100);
            tablaPagos.setWidths(new float[] { 2, 2, 2, 2 });

            agregarCabecera(
                    tablaPagos,
                    "Forma de pago",
                    "Monto",
                    "Referencia",
                    "Fecha");

            for (Pago pago : pagos) {

                String formaPago = pago.getFormaPago().getNombre();

                String referencia = valorTexto(
                        pago.getReferencia());

                LocalDateTime fechaPago = pago.getFechaPago() != null
                        ? pago.getFechaPago()
                        : pago.getFechaConfirmacion();

                String fechaTexto = fechaPago != null
                        ? fechaPago.format(FORMATO_FECHA)
                        : "No registrada";

                agregarCelda(tablaPagos, formaPago, normal);

                agregarCelda(
                        tablaPagos,
                        formatoMoneda(pago.getMonto()),
                        normal);

                agregarCelda(
                        tablaPagos,
                        referencia,
                        normal);

                agregarCelda(
                        tablaPagos,
                        fechaTexto,
                        normal);
            }

            document.add(tablaPagos);

            Paragraph pie = new Paragraph(
                    "\nGracias por confiar en Academia de Karate Sunkku Sinchi.",
                    pequeno);

            pie.setAlignment(Element.ALIGN_CENTER);
            pie.setSpacingBefore(20);
            document.add(pie);

            document.close();

            return output.toByteArray();

        } catch (DocumentException e) {

            throw new IllegalStateException(
                    "Ocurrió un error al generar el PDF del comprobante.",
                    e);

        } catch (IOException e) {

            throw new IllegalStateException(
                    "Ocurrió un error al generar el archivo PDF.",
                    e);
        }
    }

    private void agregarTitulo(
            Document document,
            String texto,
            Font fuente) throws DocumentException {

        Paragraph titulo = new Paragraph(texto, fuente);

        titulo.setSpacingBefore(14);
        titulo.setSpacingAfter(7);

        document.add(titulo);
    }

    private void agregarCabecera(
            PdfPTable tabla,
            String... textos) {

        Font fuente = FontFactory.getFont(
                FontFactory.HELVETICA_BOLD,
                9,
                Font.NORMAL,
                Color.WHITE);

        for (String texto : textos) {

            PdfPCell celda = new PdfPCell(
                    new Phrase(texto, fuente));

            celda.setBackgroundColor(
                    new Color(45, 55, 72));

            celda.setPadding(7);

            tabla.addCell(celda);
        }
    }

    private void agregarFila(
            PdfPTable tabla,
            String etiqueta,
            String valor,
            Font fuente) {

        agregarCelda(tabla, etiqueta, fuente);
        agregarCelda(tabla, valor, fuente);
    }

    private void agregarCelda(
            PdfPTable tabla,
            String texto,
            Font fuente) {

        PdfPCell celda = new PdfPCell(
                new Phrase(valorTexto(texto), fuente));

        celda.setPadding(6);

        tabla.addCell(celda);
    }

    private BigDecimal normalizar(BigDecimal valor) {

        if (valor == null) {
            return BigDecimal.ZERO.setScale(
                    2, RoundingMode.HALF_UP);
        }

        return valor.setScale(2, RoundingMode.HALF_UP);
    }

    private String formatoMoneda(BigDecimal valor) {
        return "S/ " + normalizar(valor).toPlainString();
    }

    private String valorTexto(String valor) {

        return valor == null || valor.isBlank()
                ? "-"
                : valor;
    }
}
