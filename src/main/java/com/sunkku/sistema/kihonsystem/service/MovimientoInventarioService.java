package com.sunkku.sistema.kihonsystem.service;

import com.sunkku.sistema.kihonsystem.model.MovimientoInventario;
import com.sunkku.sistema.kihonsystem.model.Producto;
import com.sunkku.sistema.kihonsystem.repository.MovimientoInventarioRepository;
import com.sunkku.sistema.kihonsystem.repository.ProductoRepository;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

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

    @Transactional(readOnly = true)
    public List<MovimientoInventario> listarTodas() {
        return movimientoInventarioRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<MovimientoInventario> buscarPorId(Long id) {
        return movimientoInventarioRepository.findById(id);
    }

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

        // Este método registra movimientos nuevos.
        // No permite reutilizarlo para editar movimientos históricos.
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

        // Bloquea el producto hasta finalizar la transacción.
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

        // Actualiza el stock del producto.
        producto.setStockActual(nuevoStock);
        productoRepository.save(producto);

        // Asocia la entidad bloqueada al movimiento.
        movimiento.setProducto(producto);
        movimiento.setTipo(tipo);
        movimiento.setOrigen(origen);

        // Guarda el movimiento dentro de la misma transacción.
        return movimientoInventarioRepository.save(movimiento);
    }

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