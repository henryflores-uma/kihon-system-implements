package com.sunkku.sistema.kihonsystem.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class PromocionResponseDTO {

    private Long id;

    private String nombre;

    private String descripcion;

    private String alcance;

    private String tipoDescuento;

    private BigDecimal valorDescuento;

    private LocalDateTime fechaInicio;

    private LocalDateTime fechaFin;

    private String estado;

    private LocalDateTime fechaCreacion;

    private LocalDateTime fechaActualizacion;

    private String usuarioCreacion;

    private List<PromocionOpcionDTO> productos = new ArrayList<>();

    private List<PromocionOpcionDTO> servicios = new ArrayList<>();

    private List<PromocionOpcionDTO> categorias = new ArrayList<>();

    public PromocionResponseDTO() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public String getAlcance() {
        return alcance;
    }

    public void setAlcance(String alcance) {
        this.alcance = alcance;
    }

    public String getTipoDescuento() {
        return tipoDescuento;
    }

    public void setTipoDescuento(String tipoDescuento) {
        this.tipoDescuento = tipoDescuento;
    }

    public BigDecimal getValorDescuento() {
        return valorDescuento;
    }

    public void setValorDescuento(BigDecimal valorDescuento) {
        this.valorDescuento = valorDescuento;
    }

    public LocalDateTime getFechaInicio() {
        return fechaInicio;
    }

    public void setFechaInicio(LocalDateTime fechaInicio) {
        this.fechaInicio = fechaInicio;
    }

    public LocalDateTime getFechaFin() {
        return fechaFin;
    }

    public void setFechaFin(LocalDateTime fechaFin) {
        this.fechaFin = fechaFin;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public LocalDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(LocalDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public LocalDateTime getFechaActualizacion() {
        return fechaActualizacion;
    }

    public void setFechaActualizacion(LocalDateTime fechaActualizacion) {
        this.fechaActualizacion = fechaActualizacion;
    }

    public String getUsuarioCreacion() {
        return usuarioCreacion;
    }

    public void setUsuarioCreacion(String usuarioCreacion) {
        this.usuarioCreacion = usuarioCreacion;
    }

    public List<PromocionOpcionDTO> getProductos() {
        return productos;
    }

    public void setProductos(List<PromocionOpcionDTO> productos) {
        this.productos = productos != null ? productos : new ArrayList<>();
    }

    public List<PromocionOpcionDTO> getServicios() {
        return servicios;
    }

    public void setServicios(List<PromocionOpcionDTO> servicios) {
        this.servicios = servicios != null ? servicios : new ArrayList<>();
    }

    public List<PromocionOpcionDTO> getCategorias() {
        return categorias;
    }

    public void setCategorias(List<PromocionOpcionDTO> categorias) {
        this.categorias = categorias != null ? categorias : new ArrayList<>();
    }
}