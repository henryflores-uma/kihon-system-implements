
package com.sunkku.sistema.kihonsystem.service;

import com.sunkku.sistema.kihonsystem.model.Venta;
import com.sunkku.sistema.kihonsystem.repository.VentaRepository;

import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VencimientoService {

    private static final Logger logger = LoggerFactory.getLogger(VencimientoService.class);

    private static final String PENDIENTE = "PENDIENTE";

    private final VentaRepository ventaRepository;
    private final VencimientoVentaService vencimientoVentaService;

    public VencimientoService(
            VentaRepository ventaRepository,
            VencimientoVentaService vencimientoVentaService) {

        this.ventaRepository = ventaRepository;
        this.vencimientoVentaService = vencimientoVentaService;
    }

    /**
     * Busca y procesa las ventas pendientes vencidas.
     *
     * Cada venta se procesa en una transacción independiente.
     *
     * @return cantidad de ventas vencidas correctamente
     */
    @Transactional(readOnly = true)
    public int vencerVentasPendientes() {

        LocalDateTime ahora = LocalDateTime.now();

        List<Venta> ventasVencidas = ventaRepository.findByEstadoAndFechaLimitePagoLessThanEqual(
                PENDIENTE,
                ahora);

        int cantidadVencidas = 0;

        for (Venta candidata : ventasVencidas) {

            Long ventaId = candidata.getId();

            if (ventaId == null) {
                continue;
            }

            try {

                boolean vencida = vencimientoVentaService.procesarVenta(ventaId);

                if (vencida) {
                    cantidadVencidas++;
                    logger.info(
                            "Venta {} vencida correctamente.",
                            ventaId);
                }

            } catch (Exception e) {

                logger.error(
                        "No se pudo procesar el vencimiento de la venta {}. "
                                + "Se continuará con las demás ventas.",
                        ventaId,
                        e);
            }
        }

        return cantidadVencidas;
    }
}
