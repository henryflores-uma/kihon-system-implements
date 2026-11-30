
package com.sunkku.sistema.kihonsystem.service;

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
public class VentaService {

    private static final String PENDIENTE = "PENDIENTE";
    private static final String COMPLETADA = "COMPLETADA";
    private static final String ANULADA = "ANULADA";

    private static final String PAGO_CONFIRMADO = "CONFIRMADO";
    private static final String PAGO_PENDIENTE = "PENDIENTE";
    private static final String PAGO_ANULADO = "ANULADO";

    private final VentaRepository ventaRepository;
    private final PagoRepository pagoRepository;
    private final InscripcionService inscripcionService;

    public VentaService(
            VentaRepository ventaRepository,
            PagoRepository pagoRepository,
            InscripcionService inscripcionService) {

        this.ventaRepository = ventaRepository;
        this.pagoRepository = pagoRepository;
        this.inscripcionService = inscripcionService;
    }

    // =========================================================
    // CONSULTAS
    // =========================================================

    // Listar todas las ventas
    @Transactional(readOnly = true)
    public List<Venta> listarTodas() {
        return ventaRepository.findAll();
    }

    // Buscar una venta por ID
    @Transactional(readOnly = true)
    public Optional<Venta> buscarPorId(Long id) {

        validarId(id);

        return ventaRepository.findById(id);
    }

    // Buscar una venta con sus detalles
    @Transactional(readOnly = true)
    public Optional<Venta> buscarConDetalles(Long id) {

        validarId(id);

        return ventaRepository.buscarVentaConDetalles(id);
    }

    // Buscar ventas por estado
    @Transactional(readOnly = true)
    public List<Venta> listarPorEstado(String estado) {

        validarEstado(estado);

        return ventaRepository.findByEstadoOrderByFechaVentaDesc(estado);
    }

    // =========================================================
    // REGISTRO
    // =========================================================

    // Registrar una nueva venta
    @Transactional
    public Venta guardar(Venta venta) {

        if (venta == null) {
            throw new IllegalArgumentException(
                    "La venta no puede ser nula");
        }

        if (venta.getId() != null) {
            throw new IllegalArgumentException(
                    "Para modificar una venta existente debe utilizarse un proceso específico");
        }

        validarMontos(venta);

        if (venta.getEstado() == null || venta.getEstado().isBlank()) {
            venta.setEstado(PENDIENTE);
        }

        if (!PENDIENTE.equals(venta.getEstado())) {
            throw new IllegalArgumentException(
                    "Una venta nueva debe registrarse como PENDIENTE");
        }

        if (venta.getFechaLimitePago() != null
                && !venta.getFechaLimitePago().isAfter(LocalDateTime.now())) {

            throw new IllegalArgumentException(
                    "La fecha límite de pago debe ser futura");
        }

        if (venta.getOrigen() == null || venta.getOrigen().isBlank()) {
            throw new IllegalArgumentException(
                    "Debe indicar el origen de la venta");
        }

        if (!"WEB".equals(venta.getOrigen())
                && !"ADMIN".equals(venta.getOrigen())) {

            throw new IllegalArgumentException(
                    "El origen debe ser WEB o ADMIN");
        }

        return ventaRepository.save(venta);
    }

    // =========================================================
    // ANULACIÓN
    // =========================================================

    // Anular una venta pendiente y sus operaciones relacionadas
    @Transactional
    public Venta anular(Long id) {

        validarId(id);

        // 1. Bloquear la venta para evitar modificaciones concurrentes.
        ventaRepository.buscarPorIdConBloqueo(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Venta no encontrada"));

        // 2. Recuperar la venta con sus detalles.
        Venta venta = ventaRepository.buscarVentaConDetalles(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "No se pudieron recuperar los detalles de la venta"));

        if (!PENDIENTE.equals(venta.getEstado())) {
            throw new IllegalStateException(
                    "Solo se pueden anular ventas pendientes");
        }

        // 3. No permitir anular si existen pagos confirmados.
        boolean tienePagosConfirmados = pagoRepository.existsByVentaIdAndEstado(
                id,
                PAGO_CONFIRMADO);

        if (tienePagosConfirmados) {
            throw new IllegalStateException(
                    "La venta tiene pagos confirmados. "
                            + "Debe gestionarse la devolución antes de anularla");
        }

        // 4. Anular todos los pagos que todavía estén pendientes.
        List<Pago> pagosPendientes = pagoRepository.findByVentaIdAndEstadoOrderByIdDesc(
                id,
                PAGO_PENDIENTE);

        for (Pago pago : pagosPendientes) {
            pago.setEstado(PAGO_ANULADO);
        }

        if (!pagosPendientes.isEmpty()) {
            pagoRepository.saveAll(pagosPendientes);
        }

        // 5. Cancelar todas las inscripciones pendientes.
        inscripcionService.cancelarPendientesDeVenta(
                venta,
                "Inscripción cancelada por anulación de la venta");

        // 6. Finalmente, anular la venta.
        venta.setEstado(ANULADA);

        return ventaRepository.save(venta);
    }

    // =========================================================
    // CÁLCULO DE SALDOS
    // =========================================================

    // Calcular el saldo pendiente de una venta
    @Transactional(readOnly = true)
    public BigDecimal calcularSaldoPendiente(
            Long ventaId,
            BigDecimal totalPagado) {

        validarId(ventaId);

        if (totalPagado == null
                || totalPagado.compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException(
                    "El total pagado no puede ser negativo ni nulo");
        }

        Venta venta = ventaRepository.findById(ventaId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Venta no encontrada"));

        validarMontos(venta);

        BigDecimal saldo = venta.getTotal().subtract(totalPagado);

        return saldo.max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);
    }

    // =========================================================
    // VALIDACIONES
    // =========================================================

    private void validarMontos(Venta venta) {

        if (venta.getSubtotal() == null
                || venta.getDescuento() == null
                || venta.getTotal() == null) {

            throw new IllegalArgumentException(
                    "Los montos de la venta son obligatorios");
        }

        if (venta.getSubtotal().compareTo(BigDecimal.ZERO) < 0
                || venta.getDescuento().compareTo(BigDecimal.ZERO) < 0
                || venta.getTotal().compareTo(BigDecimal.ZERO) < 0) {

            throw new IllegalArgumentException(
                    "Los montos de la venta no pueden ser negativos");
        }

        BigDecimal totalCalculado = venta.getSubtotal()
                .subtract(venta.getDescuento())
                .setScale(2, RoundingMode.HALF_UP);

        if (totalCalculado.compareTo(venta.getTotal()) != 0) {
            throw new IllegalArgumentException(
                    "El total de la venta no coincide con subtotal menos descuento");
        }
    }

    private void validarEstado(String estado) {

        if (estado == null || estado.isBlank()) {
            throw new IllegalArgumentException(
                    "Debe indicar un estado válido");
        }

        if (!PENDIENTE.equals(estado)
                && !COMPLETADA.equals(estado)
                && !ANULADA.equals(estado)) {

            throw new IllegalArgumentException(
                    "El estado de la venta no es válido");
        }
    }

    private void validarId(Long id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "El ID de la venta no es válido");
        }
    }
}
