
package com.sunkku.sistema.kihonsystem.service;

import com.sunkku.sistema.kihonsystem.model.Pago;
import com.sunkku.sistema.kihonsystem.model.Venta;

import com.sunkku.sistema.kihonsystem.repository.VentaRepository;
import com.sunkku.sistema.kihonsystem.repository.PagoRepository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VencimientoVentaService {

    private static final String PENDIENTE = "PENDIENTE";
    private static final String ANULADA = "ANULADA";
    private static final String ANULADO = "ANULADO";

    private final VentaRepository ventaRepository;
    private final PagoRepository pagoRepository;
    private final InscripcionService inscripcionService;

    public VencimientoVentaService(
            VentaRepository ventaRepository,
            PagoRepository pagoRepository,
            InscripcionService inscripcionService) {

        this.ventaRepository = ventaRepository;
        this.pagoRepository = pagoRepository;
        this.inscripcionService = inscripcionService;
    }

    /**
     * Procesa individualmente una venta vencida.
     *
     * La operación completa se ejecuta dentro de una transacción.
     *
     * @param ventaId identificador de la venta
     * @return true si la venta fue vencida
     */
    @Transactional
    public boolean procesarVenta(Long ventaId) {

        if (ventaId == null || ventaId <= 0) {
            return false;
        }

        // 1. Bloquear la venta para evitar conflictos
        // con operaciones concurrentes de PagoService.
        Venta venta = ventaRepository
                .buscarPorIdConBloqueo(ventaId)
                .orElse(null);

        if (venta == null) {
            return false;
        }

        LocalDateTime ahora = LocalDateTime.now();

        // 2. Comprobar nuevamente el estado después del bloqueo.
        if (!PENDIENTE.equals(venta.getEstado())) {
            return false;
        }

        if (venta.getFechaLimitePago() == null
                || venta.getFechaLimitePago().isAfter(ahora)) {

            return false;
        }

        // 3. Recuperar los detalles de la venta.
        Venta ventaConDetalles = ventaRepository
                .buscarVentaConDetalles(ventaId)
                .orElseThrow(() -> new IllegalStateException(
                        "No se pudieron recuperar los detalles de la venta "
                                + ventaId));

        // 4. Anular únicamente los pagos pendientes.
        List<Pago> pagosPendientes = pagoRepository
                .findByVentaIdAndEstado(
                        ventaId,
                        PENDIENTE);

        for (Pago pago : pagosPendientes) {
            pago.setEstado(ANULADO);
        }

        if (!pagosPendientes.isEmpty()) {
            pagoRepository.saveAll(pagosPendientes);
        }

        // 5. Vencer todas las inscripciones pendientes
        // relacionadas con los detalles de esta venta.
        inscripcionService.vencerPendientesDeVenta(ventaConDetalles);

        // 6. Anular la venta.
        venta.setEstado(ANULADA);

        ventaRepository.save(venta);

        return true;
    }
}
