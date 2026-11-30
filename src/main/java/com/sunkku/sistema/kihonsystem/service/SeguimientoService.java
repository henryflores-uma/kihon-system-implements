
package com.sunkku.sistema.kihonsystem.service;

import com.sunkku.sistema.kihonsystem.dto.EstadoPedidoResponseDTO;

import com.sunkku.sistema.kihonsystem.model.DetalleVenta;
import com.sunkku.sistema.kihonsystem.model.Pago;
import com.sunkku.sistema.kihonsystem.model.Venta;

import com.sunkku.sistema.kihonsystem.repository.PagoRepository;
import com.sunkku.sistema.kihonsystem.repository.VentaRepository;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;

@Service
public class SeguimientoService {

        private static final String CONFIRMADO = "CONFIRMADO";

        private final VentaRepository ventaRepository;
        private final PagoRepository pagoRepository;

        public SeguimientoService(
                        VentaRepository ventaRepository,
                        PagoRepository pagoRepository) {

                this.ventaRepository = ventaRepository;
                this.pagoRepository = pagoRepository;
        }

        // =========================================================
        // CONSULTAR EL ESTADO DE UN PEDIDO
        // =========================================================

        @Transactional(readOnly = true)
        public EstadoPedidoResponseDTO consultar(
                        Long ventaId,
                        String numeroDocumento) {

                if (ventaId == null || ventaId <= 0) {
                        throw new IllegalArgumentException(
                                        "El número de pedido no es válido");
                }

                if (numeroDocumento == null || numeroDocumento.isBlank()) {
                        throw new IllegalArgumentException(
                                        "El número de documento es obligatorio");
                }

                String documento = numeroDocumento.trim();

                Venta venta = ventaRepository.buscarVentaCompleta(ventaId)
                                .orElseThrow(() -> new EntityNotFoundException(
                                                "Pedido no encontrado"));

                // Verificar que el documento corresponda al comprador.
                String documentoVenta = venta.getCliente() != null
                                && venta.getCliente().getPersona() != null
                                                ? venta.getCliente()
                                                                .getPersona()
                                                                .getNumeroDocumento()
                                                : null;

                if (documentoVenta == null
                                || !documentoVenta.equalsIgnoreCase(documento)) {

                        throw new EntityNotFoundException(
                                        "Pedido no encontrado");
                }

                BigDecimal totalPagado = calcularTotalConfirmado(venta.getId());

                BigDecimal saldo = venta.getTotal() == null
                                ? dinero(BigDecimal.ZERO)
                                : dinero(venta.getTotal()
                                                .subtract(totalPagado)
                                                .max(BigDecimal.ZERO));

                List<Pago> pagos = pagoRepository
                                .findByVentaIdOrderByIdDesc(venta.getId());

                String formaPago = pagos.isEmpty()
                                || pagos.get(0).getFormaPago() == null
                                                ? null
                                                : pagos.get(0).getFormaPago().getNombre();

                boolean completado = saldo.compareTo(BigDecimal.ZERO) == 0
                                && venta.getTotal() != null
                                && venta.getTotal().compareTo(BigDecimal.ZERO) > 0;

                String estadoPago = completado ? CONFIRMADO : "PENDIENTE";

                List<EstadoPedidoResponseDTO.DetalleEstadoDTO> detalles =
                                venta.getDetalles() == null
                                                ? List.of()
                                                : venta.getDetalles().stream()
                                                                .map(this::convertirDetalle)
                                                                .toList();

                return new EstadoPedidoResponseDTO(
                                venta.getId(),
                                venta.getEstado(),
                                estadoPago,
                                dinero(venta.getSubtotal()),
                                dinero(venta.getDescuento()),
                                dinero(venta.getTotal()),
                                dinero(totalPagado),
                                saldo,
                                formaPago,
                                instruccionesPago(formaPago),
                                venta.getFechaVenta(),
                                venta.getFechaLimitePago(),
                                detalles);
        }

        // =========================================================
        // CONVERTIR DETALLE DE VENTA
        // =========================================================

        private EstadoPedidoResponseDTO.DetalleEstadoDTO convertirDetalle(
                        DetalleVenta detalle) {

                String nombre = detalle.getProducto() != null
                                ? detalle.getProducto().getNombre()
                                : detalle.getServicio() != null
                                                ? detalle.getServicio().getNombre()
                                                : "Artículo";

                return new EstadoPedidoResponseDTO.DetalleEstadoDTO(
                                nombre,
                                detalle.getCantidad(),
                                dinero(detalle.getSubtotal()));
        }

        // =========================================================
        // TOTAL CONFIRMADO
        // =========================================================

        private BigDecimal calcularTotalConfirmado(Long ventaId) {

                List<Pago> pagos = pagoRepository.findByVentaIdAndEstado(
                                ventaId,
                                CONFIRMADO);

                BigDecimal total = BigDecimal.ZERO;

                for (Pago pago : pagos) {

                        if (pago.getMonto() != null) {
                                total = total.add(pago.getMonto());
                        }
                }

                return dinero(total);
        }

        // =========================================================
        // INSTRUCCIONES DE PAGO
        // =========================================================

        private String instruccionesPago(String formaPago) {

                if (formaPago == null || formaPago.isBlank()) {
                        return "La academia confirmará tu pago una vez verificado.";
                }

                String forma = formaPago.toUpperCase(Locale.ROOT);

                if (forma.contains("YAPE")) {
                        return "Realiza tu abono por YAPE y la academia confirmará tu pedido una vez verificado el pago.";
                }

                if (forma.contains("PLIN")) {
                        return "Realiza tu abono por PLIN y la academia confirmará tu pedido una vez verificado el pago.";
                }

                if (forma.contains("EFECTIVO") || forma.contains("PRESENCIAL")) {
                        return "Acércate a la academia para realizar tu pago en efectivo.";
                }

                if (forma.contains("TARJETA")) {
                        return "La operación con tarjeta quedará pendiente de confirmación.";
                }

                if (forma.contains("TRANSFERENCIA") || forma.contains("BANCAR")) {
                        return "Realiza la transferencia bancaria y la academia confirmará tu pedido.";
                }

                return "La academia confirmará tu pago (" + formaPago + ") una vez verificado.";
        }

        // =========================================================
        // UTILIDADES
        // =========================================================

        private BigDecimal dinero(BigDecimal valor) {

                if (valor == null) {
                        return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
                }

                return valor.setScale(2, RoundingMode.HALF_UP);
        }
}
