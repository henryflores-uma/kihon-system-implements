
package com.sunkku.sistema.kihonsystem.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.hibernate.annotations.CreationTimestamp;

@Entity
@Table(name = "comprobantes")
public class Comprobante {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull(message = "La venta es obligatoria")
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "venta_id", nullable = false, unique = true)
    private Venta venta;

    @NotBlank(message = "El número de boleta es obligatorio")
    @Column(name = "numero_boleta", nullable = false, unique = true)
    private String numeroBoleta;

    @NotBlank(message = "La serie es obligatoria")
    @Column(nullable = false, length = 10)
    private String serie;

    @NotNull(message = "El correlativo es obligatorio")
    @Column(nullable = false)
    private Long correlativo;

    @CreationTimestamp
    @Column(name = "fecha_emision", nullable = false, updatable = false)
    private LocalDateTime fechaEmision;

    @NotBlank(message = "El nombre del comprador es obligatorio")
    @Column(name = "comprador_nombre", nullable = false)
    private String compradorNombre;

    @NotBlank(message = "El apellido del comprador es obligatorio")
    @Column(name = "comprador_apellido", nullable = false)
    private String compradorApellido;

    @NotBlank(message = "El tipo de documento es obligatorio")
    @Column(name = "comprador_tipo_documento", nullable = false)
    private String compradorTipoDocumento;

    @NotBlank(message = "El número de documento es obligatorio")
    @Column(name = "comprador_numero_documento", nullable = false)
    private String compradorNumeroDocumento;

    @Column(name = "comprador_correo")
    private String compradorCorreo;

    @Column(name = "comprador_telefono")
    private String compradorTelefono;

    @NotNull(message = "El subtotal es obligatorio")
    @DecimalMin(value = "0.00", message = "El subtotal no puede ser negativo")
    @Column(nullable = false, columnDefinition = "numeric")
    private BigDecimal subtotal;

    @NotNull(message = "El descuento es obligatorio")
    @DecimalMin(value = "0.00", message = "El descuento no puede ser negativo")
    @Column(nullable = false, columnDefinition = "numeric")
    private BigDecimal descuento;

    @NotNull(message = "El total es obligatorio")
    @DecimalMin(value = "0.00", message = "El total no puede ser negativo")
    @Column(nullable = false, columnDefinition = "numeric")
    private BigDecimal total;

    @NotBlank(message = "El estado es obligatorio")
    @Column(nullable = false, length = 20)
    private String estado = "EMITIDA";

    @Size(max = 1000, message = "La ruta del PDF no puede superar los 1000 caracteres")
    @Column(name = "ruta_pdf", length = 1000)
    private String rutaPdf;

    public Comprobante() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Venta getVenta() {
        return venta;
    }

    public void setVenta(Venta venta) {
        this.venta = venta;
    }

    public String getNumeroBoleta() {
        return numeroBoleta;
    }

    public void setNumeroBoleta(String numeroBoleta) {
        this.numeroBoleta = numeroBoleta;
    }

    public String getSerie() {
        return serie;
    }

    public void setSerie(String serie) {
        this.serie = serie;
    }

    public Long getCorrelativo() {
        return correlativo;
    }

    public void setCorrelativo(Long correlativo) {
        this.correlativo = correlativo;
    }

    public LocalDateTime getFechaEmision() {
        return fechaEmision;
    }

    public void setFechaEmision(LocalDateTime fechaEmision) {
        this.fechaEmision = fechaEmision;
    }

    public String getCompradorNombre() {
        return compradorNombre;
    }

    public void setCompradorNombre(String compradorNombre) {
        this.compradorNombre = compradorNombre;
    }

    public String getCompradorApellido() {
        return compradorApellido;
    }

    public void setCompradorApellido(String compradorApellido) {
        this.compradorApellido = compradorApellido;
    }

    public String getCompradorTipoDocumento() {
        return compradorTipoDocumento;
    }

    public void setCompradorTipoDocumento(String compradorTipoDocumento) {
        this.compradorTipoDocumento = compradorTipoDocumento;
    }

    public String getCompradorNumeroDocumento() {
        return compradorNumeroDocumento;
    }

    public void setCompradorNumeroDocumento(String compradorNumeroDocumento) {
        this.compradorNumeroDocumento = compradorNumeroDocumento;
    }

    public String getCompradorCorreo() {
        return compradorCorreo;
    }

    public void setCompradorCorreo(String compradorCorreo) {
        this.compradorCorreo = compradorCorreo;
    }

    public String getCompradorTelefono() {
        return compradorTelefono;
    }

    public void setCompradorTelefono(String compradorTelefono) {
        this.compradorTelefono = compradorTelefono;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }

    public BigDecimal getDescuento() {
        return descuento;
    }

    public void setDescuento(BigDecimal descuento) {
        this.descuento = descuento;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getRutaPdf() {
        return rutaPdf;
    }

    public void setRutaPdf(String rutaPdf) {
        this.rutaPdf = rutaPdf;
    }
}
