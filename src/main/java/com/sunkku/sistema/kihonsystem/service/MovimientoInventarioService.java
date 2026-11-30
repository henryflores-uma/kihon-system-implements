
package com.sunkku.sistema.kihonsystem.service;

import com.sunkku.sistema.kihonsystem.model.DetalleVenta;
import com.sunkku.sistema.kihonsystem.model.MovimientoInventario;
import com.sunkku.sistema.kihonsystem.model.Producto;
import com.sunkku.sistema.kihonsystem.model.Venta;

import com.sunkku.sistema.kihonsystem.repository.MovimientoInventarioRepository;
import com.sunkku.sistema.kihonsystem.repository.ProductoRepository;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MovimientoInventarioService {

    private final MovimientoInventarioRepository movimientoInventarioRepository;
    private final ProductoRepository productoRepository;

    public MovimientoInventarioService(
            MovimientoInventarioRepository movimientoInventarioRepository,
            ProductoRepository productoRepository) {

        this.movimientoInventarioRepository = movimientoInventarioRepository;
        this.productoRepository = productoRepository;
    }

    // =========================================================
    // CONSULTAS
    // =========================================================

    @Transactional(readOnly = true)
    public List<MovimientoInventario> listarTodas() {
        return movimientoInventarioRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<MovimientoInventario> buscarPorId(Long id) {
        return movimientoInventarioRepository.findById(id);
    }

    // =========================================================
    // REGISTRAR MOVIMIENTOS
    // =========================================================

    /**
     * Registra un movimiento y actualiza el stock del producto.
     *
     * ENTRADA: aumenta el stock.
     * SALIDA: disminuye el stock.
     * AJUSTE: establece el stock en la cantidad indicada.
     */
    @Transactional
    public MovimientoInventario guardar(MovimientoInventario movimiento) {

        if (movimiento == null) {
            throw new IllegalArgumentException(
                    "El movimiento de inventario es obligatorio");
        }

        if (movimiento.getId() != null) {
            throw new IllegalArgumentException(
                    "No se permite modificar un movimiento de inventario existente");
        }

        if (movimiento.getProducto() == null
                || movimiento.getProducto().getId() == null) {

            throw new IllegalArgumentException(
                    "Debe seleccionar un producto válido");
        }

        if (movimiento.getCantidad() == null) {
            throw new IllegalArgumentException(
                    "La cantidad es obligatoria");
        }

        String tipo = normalizar(movimiento.getTipo());
        String origen = normalizar(movimiento.getOrigen());

        validarTipo(tipo);
        validarOrigen(origen);
        validarCantidad(tipo, movimiento.getCantidad());

        // Bloquear el producto hasta finalizar la transacción.
        Producto producto = productoRepository
                .buscarPorIdConBloqueo(movimiento.getProducto().getId())
                .orElseThrow(() -> new IllegalArgumentException(
                        "El producto seleccionado no existe"));

        int stockActual = producto.getStockActual() != null
                ? producto.getStockActual()
                : 0;

        int nuevoStock;

        switch (tipo) {

            case "ENTRADA" -> nuevoStock = Math.addExact(
                    stockActual,
                    movimiento.getCantidad());

            case "SALIDA" -> {

                if (movimiento.getCantidad() > stockActual) {
                    throw new IllegalArgumentException(
                            "Stock insuficiente. Stock disponible: " + stockActual);
                }

                nuevoStock = stockActual - movimiento.getCantidad();
            }

            case "AJUSTE" -> nuevoStock = movimiento.getCantidad();

            default -> throw new IllegalArgumentException(
                    "Tipo de movimiento no válido");
        }

        producto.setStockActual(nuevoStock);
        productoRepository.save(producto);

        movimiento.setProducto(producto);
        movimiento.setTipo(tipo);
        movimiento.setOrigen(origen);

        return movimientoInventarioRepository.save(movimiento);
    }

    // =========================================================
    // DESCONTAR INVENTARIO DE UNA VENTA
    // =========================================================

    /**
     * Registra las salidas de inventario correspondientes
     * a los productos incluidos en una venta.
     *
     * Los servicios no generan movimientos.
     *
     * Agrupa productos repetidos y registra una sola salida
     * por producto.
     *
     * Debe ejecutarse dentro de la transacción que completa
     * la venta.
     */
    @Transactional
    public void registrarSalidasVenta(Venta venta) {

        if (venta == null || venta.getId() == null) {
            throw new IllegalArgumentException(
                    "Debe indicar una venta válida");
        }

        if (!"COMPLETADA".equals(venta.getEstado())) {
            throw new IllegalStateException(
                    "Solo se puede descontar inventario de ventas completadas");
        }

        if (venta.getDetalles() == null
                || venta.getDetalles().isEmpty()) {

            throw new IllegalStateException(
                    "La venta no contiene detalles");
        }

        String origen = normalizar(venta.getOrigen());

        if (!origen.equals("WEB") && !origen.equals("ADMIN")) {
            throw new IllegalStateException(
                    "El origen de la venta no es válido para inventario");
        }

        // Comprobar que la venta no haya generado salidas anteriormente.
        List<MovimientoInventario> movimientosExistentes = movimientoInventarioRepository.findByVentaId(venta.getId());

        boolean yaDescontado = movimientosExistentes.stream()
                .anyMatch(m -> "SALIDA".equals(m.getTipo()));

        if (yaDescontado) {
            throw new IllegalStateException(
                    "El inventario de esta venta ya fue descontado");
        }

        // TreeMap mantiene los productos ordenados por ID.
        // Esto reduce el riesgo de interbloqueos al bloquear productos.
        Map<Long, Integer> cantidadesPorProducto = new TreeMap<>();

        for (DetalleVenta detalle : venta.getDetalles()) {

            if (detalle.getProducto() == null) {
                // Los servicios no afectan el inventario.
                continue;
            }

            if (detalle.getProducto().getId() == null) {
                throw new IllegalStateException(
                        "Se encontró un producto sin identificador");
            }

            if (detalle.getCantidad() == null
                    || detalle.getCantidad() <= 0) {

                throw new IllegalStateException(
                        "La cantidad de un producto de la venta no es válida");
            }

            Long productoId = detalle.getProducto().getId();

            Integer cantidadActual = cantidadesPorProducto.get(productoId);

            if (cantidadActual == null) {
                cantidadesPorProducto.put(productoId, detalle.getCantidad());
            } else {
                int nuevaCantidad = Math.addExact(
                        cantidadActual.intValue(),
                        detalle.getCantidad().intValue());

                cantidadesPorProducto.put(productoId, nuevaCantidad);
            }
        }

        // Registrar una salida por cada producto.
        for (Map.Entry<Long, Integer> entrada : cantidadesPorProducto.entrySet()) {

            Long productoId = entrada.getKey();
            Integer cantidad = entrada.getValue();

            MovimientoInventario movimiento = new MovimientoInventario();

            Producto referenciaProducto = new Producto();
            referenciaProducto.setId(productoId);

            movimiento.setProducto(referenciaProducto);
            movimiento.setVenta(venta);
            movimiento.setUsuario(venta.getUsuario());
            movimiento.setTipo("SALIDA");
            movimiento.setCantidad(cantidad);
            movimiento.setOrigen(origen);
            movimiento.setMotivo(
                    "Salida por venta #" + venta.getId());

            // Reutiliza la lógica central de actualización de stock.
            guardar(movimiento);
        }
    }

    // =========================================================
    // VALIDACIONES
    // =========================================================

    private String normalizar(String valor) {

        if (valor == null || valor.isBlank()) {
            return "";
        }

        return valor.trim().toUpperCase(Locale.ROOT);
    }

    private void validarTipo(String tipo) {

        if (!tipo.equals("ENTRADA")
                && !tipo.equals("SALIDA")
                && !tipo.equals("AJUSTE")) {

            throw new IllegalArgumentException(
                    "El tipo debe ser ENTRADA, SALIDA o AJUSTE");
        }
    }

    private void validarOrigen(String origen) {

        if (!origen.equals("ADMIN")
                && !origen.equals("WEB")
                && !origen.equals("SISTEMA")) {

            throw new IllegalArgumentException(
                    "El origen debe ser ADMIN, WEB o SISTEMA");
        }
    }

    private void validarCantidad(String tipo, Integer cantidad) {

        if (cantidad < 0) {
            throw new IllegalArgumentException(
                    "La cantidad no puede ser negativa");
        }

        if (!tipo.equals("AJUSTE") && cantidad == 0) {
            throw new IllegalArgumentException(
                    "La cantidad debe ser mayor que cero para ENTRADA y SALIDA");
        }
    }
}
