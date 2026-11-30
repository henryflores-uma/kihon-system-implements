
package com.sunkku.sistema.kihonsystem.scheduler;

import com.sunkku.sistema.kihonsystem.service.VencimientoService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class VencimientoScheduler {

    private static final Logger logger = LoggerFactory.getLogger(VencimientoScheduler.class);

    private final VencimientoService vencimientoService;

    public VencimientoScheduler(
            VencimientoService vencimientoService) {

        this.vencimientoService = vencimientoService;
    }

    /**
     * Ejecuta el vencimiento automáticamente cada minuto.
     *
     * fixedDelay: espera 60 segundos después de terminar
     * la ejecución anterior.
     */
    @Scheduled(fixedDelay = 60000)
    public void ejecutarVencimiento() {

        try {

            int cantidad = vencimientoService.vencerVentasPendientes();

            if (cantidad > 0) {
                logger.info(
                        "Proceso de vencimiento finalizado. "
                                + "Ventas vencidas: {}",
                        cantidad);
            }

        } catch (Exception e) {

            logger.error(
                    "Error al ejecutar el proceso de vencimiento.",
                    e);
        }
    }
}
