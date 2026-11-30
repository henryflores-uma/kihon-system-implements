
package com.sunkku.sistema.kihonsystem.service;

import com.sunkku.sistema.kihonsystem.model.DetalleVenta;
import com.sunkku.sistema.kihonsystem.model.FormaPago;
import com.sunkku.sistema.kihonsystem.model.Inscripcion;
import com.sunkku.sistema.kihonsystem.model.Pago;
import com.sunkku.sistema.kihonsystem.model.Venta;

import com.sunkku.sistema.kihonsystem.repository.PagoRepository;
import com.sunkku.sistema.kihonsystem.repository.VentaRepository;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class PagoService {

    private static final String PENDIENTE = "PENDIENTE";
    private static final String CONFIRMADO = "CONFIRMADO";
    private static final String ANULADO = "ANULADO";
    private static final String COMPLETADA = "COMPLETADA";

    private static final String INSCRIPCION_PENDIENTE = "PENDIENTE";

    private final PagoRepository pagoRepository;
    private final VentaRepository ventaRepository;
    private final FormaPagoService formaPagoService;
    private final InscripcionService inscripcionService;
    private final MovimientoInventarioService movimientoInventarioService;

    public PagoService(
            PagoRepository pagoRepository,
            VentaRepository ventaRepository,
            FormaPagoService formaPagoService,
            InscripcionService inscripcionService,
            MovimientoInventarioService movimientoInventarioService) {

        this.pagoRepository = pagoRepository;
        this.ventaRepository = ventaRepository;
        this.formaPagoService = formaPagoService;
        this.inscripcionService = inscripcionService;
        this.movimientoInventarioService = movimientoInventarioService;
    }

    // =========================================================
    // LISTADOS Y CONSULTAS
    // =========================================================

    @Transactional(readOnly = true)
    public List<Pago> listarTodas() {
        return pagoRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Optional<Pago> buscarPorId(Long id) {

        validarId(id);

        return pagoRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public List<Pago> listarPorVenta(Long ventaId) {

        validarId(ventaId);

        return pagoRepository.findByVentaIdOrderByIdDesc(ventaId);
    }

    // =========================================================
    // CÁLCULO DE PAGOS Y SALDOS
    // =========================================================

    @Transactional(readOnly = true)
    public BigDecimal calcularTotalPagado(Long ventaId) {

        validarId(ventaId);

        // Verificar que la venta exista.
        if (!ventaRepository.existsById(ventaId)) {
            throw new EntityNotFoundException(
                    "Venta no encontrada");
        }

        List<Pago> pagos = pagoRepository
                .findByVentaIdAndEstado(ventaId, CONFIRMADO);

        BigDecimal totalPagado = BigDecimal.ZERO;

        for (Pago pago : pagos) {

            if (pago.getMonto() == null) {
                throw new IllegalStateException(
                        "Se encontró un pago confirmado sin monto");
            }

            totalPagado = totalPagado.add(pago.getMonto());
        }

        return totalPagado.setScale(2, RoundingMode.HALF_UP);
    }

    @Transactional(readOnly = true)
    public BigDecimal calcularSaldoPendiente(Long ventaId) {

        validarId(ventaId);

        Venta venta = ventaRepository.findById(ventaId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Venta no encontrada"));

        if (venta.getTotal() == null
                || venta.getTotal().compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalStateException(
                    "La venta tiene un total inválido");
        }

        BigDecimal totalPagado = calcularTotalPagado(ventaId);

        BigDecimal saldo = venta.getTotal().subtract(totalPagado);

        return saldo.max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Calcula los importes comprometidos de una venta.
     *
     * Incluye pagos PENDIENTES y CONFIRMADOS.
     * Excluye pagos ANULADOS.
     */
    private BigDecimal calcularTotalComprometido(Long ventaId) {

        List<Pago> pagos = pagoRepository
                .findByVentaIdOrderByIdDesc(ventaId);

        BigDecimal total = BigDecimal.ZERO;

        for (Pago pago : pagos) {

            if (CONFIRMADO.equals(pago.getEstado())
                    || PENDIENTE.equals(pago.getEstado())) {

                if (pago.getMonto() == null) {
                    throw new IllegalStateException(
                            "Se encontró un pago sin monto");
                }

                total = total.add(pago.getMonto());
            }
        }

        return total.setScale(2, RoundingMode.HALF_UP);
    }

    // =========================================================
    // REGISTRAR PAGOS Y ABONOS
    // =========================================================

    @Transactional
    public Pago guardar(Pago pago) {

        validarPago(pago);

        if (pago.getId() != null) {
            throw new IllegalArgumentException(
                    "No se permite registrar un pago con ID existente");
        }

        if (pago.getVenta() == null
                || pago.getVenta().getId() == null) {

            throw new IllegalArgumentException(
                    "Debe indicar una venta válida");
        }

        if (pago.getFormaPago() == null
                || pago.getFormaPago().getId() == null) {

            throw new IllegalArgumentException(
                    "Debe seleccionar una forma de pago");
        }

        // Bloquear la venta para evitar operaciones concurrentes.
        Venta venta = ventaRepository.buscarPorIdConBloqueo(
                pago.getVenta().getId())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Venta no encontrada"));

        validarVentaPendiente(venta);

        // Verificar que la forma de pago esté activa.
        FormaPago formaPago = formaPagoService.buscarActivaPorId(
                pago.getFormaPago().getId());

        // Calcular el importe ya comprometido.
        BigDecimal totalComprometido = calcularTotalComprometido(venta.getId());

        BigDecimal saldo = venta.getTotal()
                .subtract(totalComprometido);

        if (saldo.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException(
                    "La venta ya tiene comprometido el importe total");
        }

        if (pago.getMonto().compareTo(saldo) > 0) {
            throw new IllegalArgumentException(
                    "El pago supera el saldo disponible: " + saldo);
        }

        pago.setVenta(venta);
        pago.setFormaPago(formaPago);
        pago.setEstado(PENDIENTE);
        pago.setFechaPago(null);
        pago.setFechaConfirmacion(null);

        return pagoRepository.save(pago);
    }

    // =========================================================
    // CONFIRMAR PAGOS
    // =========================================================

    @Transactional
    public Pago confirmar(Long pagoId) {

        validarId(pagoId);

        // 1. Obtener inicialmente el pago para conocer su venta.
        Pago pagoExistente = pagoRepository.findById(pagoId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Pago no encontrado"));

        if (pagoExistente.getVenta() == null
                || pagoExistente.getVenta().getId() == null) {

            throw new IllegalStateException(
                    "El pago no tiene una venta asociada");
        }

        Long ventaId = pagoExistente.getVenta().getId();

        // 2. Bloquear la venta.
        Venta venta = ventaRepository.buscarPorIdConBloqueo(ventaId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Venta no encontrada"));

        // 3. Recuperar nuevamente el pago después del bloqueo.
        Pago pago = pagoRepository.findById(pagoId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Pago no encontrado"));

        // Verificar que el pago siga asociado a la venta bloqueada.
        if (pago.getVenta() == null
                || !venta.getId().equals(pago.getVenta().getId())) {

            throw new IllegalStateException(
                    "El pago no corresponde a la venta indicada");
        }

        if (!PENDIENTE.equals(pago.getEstado())) {
            throw new IllegalStateException(
                    "Solo se pueden confirmar pagos pendientes");
        }

        validarVentaPendiente(venta);

        if (pago.getMonto() == null
                || pago.getMonto().compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalStateException(
                    "El monto del pago es inválido");
        }

        // 4. Calcular el total confirmado hasta el momento.
        BigDecimal totalPagado = calcularTotalPagado(venta.getId());

        BigDecimal saldo = venta.getTotal().subtract(totalPagado);

        if (pago.getMonto().compareTo(saldo) > 0) {
            throw new IllegalStateException(
                    "El pago supera el saldo pendiente");
        }

        BigDecimal nuevoTotalPagado = totalPagado.add(pago.getMonto());

        boolean completaVenta = nuevoTotalPagado.compareTo(venta.getTotal()) == 0;

        Venta ventaConDetalles = null;

        // 5. Si el pago completa la venta, validar las inscripciones.
        if (completaVenta) {

            ventaConDetalles = ventaRepository
                    .buscarVentaConDetalles(venta.getId())
                    .orElseThrow(() -> new EntityNotFoundException(
                            "No se encontraron los detalles de la venta"));

            validarInscripcionesVenta(ventaConDetalles);
        }

        // 6. Confirmar el pago.
        LocalDateTime ahora = LocalDateTime.now();

        pago.setEstado(CONFIRMADO);
        pago.setFechaPago(ahora);
        pago.setFechaConfirmacion(ahora);

        pagoRepository.save(pago);

        // 7. Completar la venta si se alcanzó el importe total.
        if (completaVenta) {

            venta.setEstado(COMPLETADA);

            ventaRepository.save(venta);

            // 8. Registrar las salidas de inventario.
            // Solo se descuentan productos.
            movimientoInventarioService.registrarSalidasVenta(
                    ventaConDetalles);

            // 9. Confirmar las inscripciones.
            confirmarInscripcionesVenta(ventaConDetalles);
        }

        return pago;
    }

    // =========================================================
    // VALIDAR INSCRIPCIONES ANTES DE COMPLETAR LA VENTA
    // =========================================================

    private void validarInscripcionesVenta(Venta venta) {

        if (venta.getDetalles() == null
                || venta.getDetalles().isEmpty()) {

            throw new IllegalStateException(
                    "La venta no contiene detalles");
        }

        LocalDateTime ahora = LocalDateTime.now();

        for (DetalleVenta detalle : venta.getDetalles()) {

            // Los productos no necesitan inscripciones.
            if (detalle.getServicio() == null) {
                continue;
            }

            if (detalle.getId() == null) {
                throw new IllegalStateException(
                        "Se encontró un detalle de servicio sin identificador");
            }

            if (detalle.getCantidad() == null
                    || detalle.getCantidad() <= 0) {

                throw new IllegalStateException(
                        "La cantidad del servicio es inválida");
            }

            List<Inscripcion> inscripciones = inscripcionService.buscarPorDetalleVenta(
                    detalle.getId());

            if (inscripciones.size() != detalle.getCantidad()) {
                throw new IllegalStateException(
                        "La cantidad de inscripciones no coincide con "
                                + "la cantidad de servicios contratados");
            }

            for (Inscripcion inscripcion : inscripciones) {

                if (!INSCRIPCION_PENDIENTE.equals(
                        inscripcion.getEstado())) {

                    throw new IllegalStateException(
                            "No se puede completar la venta porque "
                                    + "existe una inscripción que no está pendiente");
                }

                if (inscripcion.getFechaLimitePago() == null
                        || !inscripcion.getFechaLimitePago().isAfter(ahora)) {

                    throw new IllegalStateException(
                            "No se puede completar la venta porque "
                                    + "el plazo de una inscripción ha vencido");
                }
            }
        }
    }

    // =========================================================
    // CONFIRMAR INSCRIPCIONES DE UNA VENTA
    // =========================================================

    private void confirmarInscripcionesVenta(Venta venta) {

        if (venta.getDetalles() == null
                || venta.getDetalles().isEmpty()) {
            return;
        }

        for (DetalleVenta detalle : venta.getDetalles()) {

            if (detalle.getId() == null
                    || detalle.getServicio() == null) {
                continue;
            }

            List<Inscripcion> inscripciones = inscripcionService.buscarPorDetalleVenta(
                    detalle.getId());

            for (Inscripcion inscripcion : inscripciones) {

                if (INSCRIPCION_PENDIENTE.equals(
                        inscripcion.getEstado())) {

                    inscripcionService.confirmar(inscripcion.getId());
                }
            }
        }
    }

    // =========================================================
    // ANULAR PAGOS
    // =========================================================

    @Transactional
    public Pago anular(Long pagoId) {

        validarId(pagoId);

        Pago pagoExistente = pagoRepository.findById(pagoId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Pago no encontrado"));

        if (pagoExistente.getVenta() == null
                || pagoExistente.getVenta().getId() == null) {

            throw new IllegalStateException(
                    "El pago no tiene una venta asociada");
        }

        // Bloquear la venta para evitar conflictos.
        Venta venta = ventaRepository.buscarPorIdConBloqueo(
                pagoExistente.getVenta().getId())
                .orElseThrow(() -> new EntityNotFoundException(
                        "Venta no encontrada"));

        // Volver a obtener el pago después del bloqueo.
        Pago pago = pagoRepository.findById(pagoId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Pago no encontrado"));

        if (pago.getVenta() == null
                || !venta.getId().equals(pago.getVenta().getId())) {

            throw new IllegalStateException(
                    "El pago no corresponde a la venta indicada");
        }

        if (!PENDIENTE.equals(venta.getEstado())) {
            throw new IllegalStateException(
                    "Solo se pueden anular pagos de ventas pendientes");
        }

        if (!PENDIENTE.equals(pago.getEstado())) {
            throw new IllegalStateException(
                    "Solo se pueden anular pagos pendientes");
        }

        pago.setEstado(ANULADO);

        return pagoRepository.save(pago);
    }

    // =========================================================
    // VALIDACIONES
    // =========================================================

    private void validarVentaPendiente(Venta venta) {

        if (!PENDIENTE.equals(venta.getEstado())) {
            throw new IllegalStateException(
                    "Solo se pueden gestionar pagos de ventas pendientes");
        }

        if (venta.getFechaLimitePago() == null) {
            throw new IllegalStateException(
                    "La venta no tiene una fecha límite de pago");
        }

        if (!venta.getFechaLimitePago().isAfter(
                LocalDateTime.now())) {

            throw new IllegalStateException(
                    "El plazo de pago de esta venta ha vencido");
        }

        if (venta.getTotal() == null
                || venta.getTotal().compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalStateException(
                    "El total de la venta debe ser mayor que cero");
        }
    }

    private void validarPago(Pago pago) {

        if (pago == null) {
            throw new IllegalArgumentException(
                    "El pago no puede ser nulo");
        }

        if (pago.getMonto() == null
                || pago.getMonto().compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "El monto del pago debe ser mayor que cero");
        }

        if (pago.getMonto().scale() > 2) {
            throw new IllegalArgumentException(
                    "El monto del pago no puede tener más de dos decimales");
        }

        if (pago.getReferencia() != null) {

            pago.setReferencia(pago.getReferencia().trim());

            if (pago.getReferencia().isBlank()) {
                pago.setReferencia(null);
            }
        }

        if (pago.getReferencia() != null
                && pagoRepository.existsByReferencia(
                        pago.getReferencia())) {

            throw new IllegalArgumentException(
                    "La referencia del pago ya se encuentra registrada");
        }
    }

    private void validarId(Long id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "El ID proporcionado no es válido");
        }
    }
}
