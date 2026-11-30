
package com.sunkku.sistema.kihonsystem.service;

import com.sunkku.sistema.kihonsystem.model.FormaPago;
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

    private final PagoRepository pagoRepository;
    private final VentaRepository ventaRepository;
    private final FormaPagoService formaPagoService;

    public PagoService(
            PagoRepository pagoRepository,
            VentaRepository ventaRepository,
            FormaPagoService formaPagoService) {

        this.pagoRepository = pagoRepository;
        this.ventaRepository = ventaRepository;
        this.formaPagoService = formaPagoService;
    }

    // =========================================================
    // LISTADOS Y CONSULTAS
    // =========================================================

    // Listar todos los pagos
    @Transactional(readOnly = true)
    public List<Pago> listarTodas() {
        return pagoRepository.findAll();
    }

    // Buscar un pago por ID
    @Transactional(readOnly = true)
    public Optional<Pago> buscarPorId(Long id) {

        validarId(id);

        return pagoRepository.findById(id);
    }

    // Buscar todos los pagos de una venta
    @Transactional(readOnly = true)
    public List<Pago> listarPorVenta(Long ventaId) {

        validarId(ventaId);

        return pagoRepository.findByVentaIdOrderByIdDesc(ventaId);
    }

    // =========================================================
    // CÁLCULO DE PAGOS Y SALDOS
    // =========================================================

    // Calcular el total de pagos confirmados de una venta
    @Transactional(readOnly = true)
    public BigDecimal calcularTotalPagado(Long ventaId) {

        validarId(ventaId);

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

    // Calcular el saldo pendiente de una venta
    @Transactional(readOnly = true)
    public BigDecimal calcularSaldoPendiente(Long ventaId) {

        validarId(ventaId);

        Venta venta = ventaRepository.findById(ventaId)
                .orElseThrow(() -> new EntityNotFoundException("Venta no encontrada"));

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

    // =========================================================
    // REGISTRAR PAGOS Y ABONOS
    // =========================================================

    // Registrar un nuevo pago o abono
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

        // Bloquear la venta para evitar operaciones concurrentes
        Venta venta = ventaRepository.buscarPorIdConBloqueo(
                pago.getVenta().getId()).orElseThrow(() -> new EntityNotFoundException("Venta no encontrada"));

        validarVentaPendiente(venta);

        // Verificar que la forma de pago esté activa
        FormaPago formaPago = formaPagoService.buscarActivaPorId(
                pago.getFormaPago().getId());

        // Calcular el saldo disponible
        BigDecimal saldo = calcularSaldoPendiente(venta.getId());

        if (saldo.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException(
                    "La venta ya se encuentra completamente pagada");
        }

        if (pago.getMonto().compareTo(saldo) > 0) {
            throw new IllegalArgumentException(
                    "El pago supera el saldo pendiente: " + saldo);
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

    // Confirmar un pago o abono
    @Transactional
    public Pago confirmar(Long pagoId) {

        validarId(pagoId);

        Pago pagoExistente = pagoRepository.findById(pagoId)
                .orElseThrow(() -> new EntityNotFoundException("Pago no encontrado"));

        if (pagoExistente.getVenta() == null
                || pagoExistente.getVenta().getId() == null) {

            throw new IllegalStateException(
                    "El pago no tiene una venta asociada");
        }

        // Bloquear la venta antes de confirmar el pago
        Venta venta = ventaRepository.buscarPorIdConBloqueo(
                pagoExistente.getVenta().getId()).orElseThrow(() -> new EntityNotFoundException("Venta no encontrada"));

        // Volver a obtener el pago dentro de la transacción
        Pago pago = pagoRepository.findById(pagoId)
                .orElseThrow(() -> new EntityNotFoundException("Pago no encontrado"));

        if (!PENDIENTE.equals(pago.getEstado())) {
            throw new IllegalStateException(
                    "Solo se pueden confirmar pagos pendientes");
        }

        validarVentaPendiente(venta);

        BigDecimal totalPagado = calcularTotalPagado(venta.getId());

        BigDecimal saldo = venta.getTotal().subtract(totalPagado);

        if (pago.getMonto().compareTo(saldo) > 0) {
            throw new IllegalStateException(
                    "El pago supera el saldo pendiente");
        }

        // Registrar confirmación
        LocalDateTime ahora = LocalDateTime.now();

        pago.setEstado(CONFIRMADO);
        pago.setFechaPago(ahora);
        pago.setFechaConfirmacion(ahora);

        pagoRepository.save(pago);

        // Calcular el nuevo total pagado
        BigDecimal nuevoTotalPagado = totalPagado.add(pago.getMonto());

        // Completar la venta cuando se cubra el total
        if (nuevoTotalPagado.compareTo(venta.getTotal()) == 0) {

            venta.setEstado(COMPLETADA);

            ventaRepository.save(venta);
        }

        return pago;
    }

    // =========================================================
    // ANULAR PAGOS
    // =========================================================

    // Anular un pago pendiente
    @Transactional
    public Pago anular(Long pagoId) {

        validarId(pagoId);

        Pago pagoExistente = pagoRepository.findById(pagoId)
                .orElseThrow(() -> new EntityNotFoundException("Pago no encontrado"));

        if (pagoExistente.getVenta() == null
                || pagoExistente.getVenta().getId() == null) {

            throw new IllegalStateException(
                    "El pago no tiene una venta asociada");
        }

        // Bloquear la venta para evitar conflictos con confirmaciones
        ventaRepository.buscarPorIdConBloqueo(
                pagoExistente.getVenta().getId()).orElseThrow(() -> new EntityNotFoundException("Venta no encontrada"));

        Pago pago = pagoRepository.findById(pagoId)
                .orElseThrow(() -> new EntityNotFoundException("Pago no encontrado"));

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

    // Validar que la venta siga pendiente y dentro del plazo
    private void validarVentaPendiente(Venta venta) {

        if (!PENDIENTE.equals(venta.getEstado())) {
            throw new IllegalStateException(
                    "Solo se pueden gestionar pagos de ventas pendientes");
        }

        if (venta.getFechaLimitePago() != null
                && !venta.getFechaLimitePago().isAfter(LocalDateTime.now())) {

            throw new IllegalStateException(
                    "El plazo de pago de esta venta ha vencido");
        }

        if (venta.getTotal() == null
                || venta.getTotal().compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalStateException(
                    "El total de la venta debe ser mayor que cero");
        }
    }

    // Validar los datos del pago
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
                && pagoRepository.existsByReferencia(pago.getReferencia())) {

            throw new IllegalArgumentException(
                    "La referencia del pago ya se encuentra registrada");
        }
    }

    // Validar identificadores
    private void validarId(Long id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "El ID proporcionado no es válido");
        }
    }
}
