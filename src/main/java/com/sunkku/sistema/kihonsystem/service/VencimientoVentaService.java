
package com.sunkku.sistema.kihonsystem.service;

import com.sunkku.sistema.kihonsystem.model.DetalleVenta;
import com.sunkku.sistema.kihonsystem.model.Inscripcion;
import com.sunkku.sistema.kihonsystem.model.Pago;
import com.sunkku.sistema.kihonsystem.model.Venta;

import com.sunkku.sistema.kihonsystem.repository.VentaRepository;
import com.sunkku.sistema.kihonsystem.repository.PagoRepository;
import com.sunkku.sistema.kihonsystem.repository.InscripcionRepository;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VencimientoVentaService {

    private static final String PENDIENTE = "PENDIENTE";
    private static final String ANULADA = "ANULADA";
    private static final String ANULADO = "ANULADO";
    private static final String VENCIDA = "VENCIDA";

    private final VentaRepository ventaRepository;
    private final PagoRepository pagoRepository;
    private final InscripcionRepository inscripcionRepository;

    public VencimientoVentaService(
            VentaRepository ventaRepository,
            PagoRepository pagoRepository,
            InscripcionRepository inscripcionRepository) {

        this.ventaRepository = ventaRepository;
        this.pagoRepository = pagoRepository;
        this.inscripcionRepository = inscripcionRepository;
    }

    /**
     * Procesa individualmente una venta vencida.
     *
     * Cada ejecución tiene su propia transacción.
     *
     * @param ventaId identificador de la venta
     * @return true si la venta fue vencida
     */
    @Transactional
    public boolean procesarVenta(Long ventaId) {

        if (ventaId == null || ventaId <= 0) {
            return false;
        }

        // Bloquear la venta para evitar conflictos con PagoService.
        Venta venta = ventaRepository
                .buscarPorIdConBloqueo(ventaId)
                .orElse(null);

        if (venta == null) {
            return false;
        }

        LocalDateTime ahora = LocalDateTime.now();

        // Comprobar nuevamente el estado después del bloqueo.
        if (!PENDIENTE.equals(venta.getEstado())) {
            return false;
        }

        if (venta.getFechaLimitePago() == null
                || venta.getFechaLimitePago().isAfter(ahora)) {
            return false;
        }

        // Recuperar los detalles de la venta.
        Venta ventaConDetalles = ventaRepository
                .buscarVentaConDetalles(ventaId)
                .orElseThrow(() -> new IllegalStateException(
                        "No se pudieron recuperar los detalles de la venta "
                                + ventaId));

        // Anular únicamente los pagos pendientes.
        List<Pago> pagosPendientes = pagoRepository
                .findByVentaIdAndEstado(ventaId, PENDIENTE);

        for (Pago pago : pagosPendientes) {
            pago.setEstado(ANULADO);
        }

        if (!pagosPendientes.isEmpty()) {
            pagoRepository.saveAll(pagosPendientes);
        }

        // Vencer las inscripciones pendientes.
        List<Inscripcion> inscripcionesVencidas = new ArrayList<>();

        for (DetalleVenta detalle : ventaConDetalles.getDetalles()) {

            List<Inscripcion> inscripciones = inscripcionRepository
                    .findByDetalleVentaIdAndEstado(
                            detalle.getId(),
                            PENDIENTE);

            for (Inscripcion inscripcion : inscripciones) {
                inscripcion.setEstado(VENCIDA);
                inscripcionesVencidas.add(inscripcion);
            }
        }

        if (!inscripcionesVencidas.isEmpty()) {
            inscripcionRepository.saveAll(inscripcionesVencidas);
        }

        // Anular la venta.
        venta.setEstado(ANULADA);
        ventaRepository.save(venta);

        return true;
    }
}
