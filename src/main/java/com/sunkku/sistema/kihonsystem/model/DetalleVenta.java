
package com.sunkku.sistema.kihonsystem.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.ColumnDefault;

@Entity
@Table(name = "detalle_ventas")
@Getter
@Setter
@NoArgsConstructor
public class DetalleVenta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "venta_id", nullable = false)
    private Venta venta;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "producto_id")
    private Producto producto;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "servicio_id")
    private Servicio servicio;

    @Column(nullable = false)
    @ColumnDefault("1")
    private Integer cantidad = 1;

    @Column(name = "precio_unitario", nullable = false, columnDefinition = "numeric")
    private BigDecimal precioUnitario;

    // Descuento monetario total aplicado a esta línea.
    @Column(nullable = false, columnDefinition = "numeric")
    @ColumnDefault("0")
    private BigDecimal descuento = BigDecimal.ZERO;

    // Subtotal neto de la línea, después del descuento.
    @Column(nullable = false, columnDefinition = "numeric")
    private BigDecimal subtotal;

    // Identificador de la promoción aplicada.
    // Se mantiene como Long hasta incorporar el modelo Promocion.
    @Column(name = "promocion_id")
    private Long promocionId;

    // Datos históricos de la promoción aplicada.
    @Column(name = "promocion_nombre")
    private String promocionNombre;

    @Column(name = "promocion_tipo")
    private String promocionTipo;

    @Column(name = "promocion_valor", columnDefinition = "numeric")
    private BigDecimal promocionValor;
}
