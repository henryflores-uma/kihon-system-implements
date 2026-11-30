
package com.sunkku.sistema.kihonsystem.service;

import com.sunkku.sistema.kihonsystem.model.ConfiguracionSistema;
import com.sunkku.sistema.kihonsystem.repository.ConfiguracionSistemaRepository;

import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConfiguracionSistemaService {

    private static final String HORAS_LIMITE_PAGO = "HORAS_LIMITE_PAGO";
    private static final int HORAS_POR_DEFECTO = 48;
    private static final int HORAS_MAXIMAS = 8760;

    private final ConfiguracionSistemaRepository configuracionRepository;

    public ConfiguracionSistemaService(
            ConfiguracionSistemaRepository configuracionRepository) {

        this.configuracionRepository = configuracionRepository;
    }

    // =========================================================
    // LISTAR TODAS LAS CONFIGURACIONES
    // =========================================================

    @Transactional(readOnly = true)
    public List<ConfiguracionSistema> listarTodas() {
        return configuracionRepository.findAll();
    }

    // =========================================================
    // BUSCAR POR ID
    // =========================================================

    @Transactional(readOnly = true)
    public ConfiguracionSistema buscarPorId(Long id) {

        validarId(id);

        return configuracionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La configuración indicada no existe"));
    }

    // =========================================================
    // BUSCAR POR CLAVE
    // =========================================================

    @Transactional(readOnly = true)
    public ConfiguracionSistema buscarPorClave(String clave) {

        String claveNormalizada = normalizarClave(clave);

        return configuracionRepository.findByClave(claveNormalizada)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No existe la configuración: " + claveNormalizada));
    }

    // =========================================================
    // OBTENER VALOR POR CLAVE
    // =========================================================

    @Transactional(readOnly = true)
    public String obtenerValor(String clave) {
        return buscarPorClave(clave).getValor();
    }

    // =========================================================
    // OBTENER HORAS LÍMITE DE PAGO
    // =========================================================

    @Transactional(readOnly = true)
    public int obtenerHorasLimitePago() {

        return configuracionRepository
                .findByClave(HORAS_LIMITE_PAGO)
                .map(configuracion -> convertirHoras(
                        configuracion.getValor()))
                .orElse(HORAS_POR_DEFECTO);
    }

    // =========================================================
    // GUARDAR CONFIGURACIÓN
    // =========================================================

    @Transactional
    public ConfiguracionSistema guardar(
            ConfiguracionSistema configuracion) {

        if (configuracion == null) {
            throw new IllegalArgumentException(
                    "La configuración no puede ser nula");
        }

        String clave = normalizarClave(configuracion.getClave());

        if (configuracion.getValor() == null
                || configuracion.getValor().isBlank()) {

            throw new IllegalArgumentException(
                    "El valor de la configuración es obligatorio");
        }

        String valor = configuracion.getValor().trim();

        if (HORAS_LIMITE_PAGO.equals(clave)) {
            convertirHoras(valor);
        }

        configuracion.setClave(clave);
        configuracion.setValor(valor);

        ConfiguracionSistema existente = configuracionRepository
                .findByClave(clave)
                .orElse(null);

        if (existente != null) {

            if (configuracion.getId() != null
                    && !existente.getId().equals(configuracion.getId())) {

                throw new IllegalArgumentException(
                        "La clave pertenece a otra configuración");
            }

            existente.setValor(valor);
            existente.setDescripcion(configuracion.getDescripcion());

            return configuracionRepository.save(existente);
        }

        if (configuracion.getId() != null) {

            throw new IllegalArgumentException(
                    "No existe una configuración con el ID indicado");
        }

        return configuracionRepository.save(configuracion);
    }

    // =========================================================
    // ACTUALIZAR HORAS LÍMITE DE PAGO
    // =========================================================

    @Transactional
    public ConfiguracionSistema actualizarHorasLimitePago(int horas) {

        validarHoras(horas);

        ConfiguracionSistema configuracion = configuracionRepository
                .findByClave(HORAS_LIMITE_PAGO)
                .orElseGet(() -> {

                    ConfiguracionSistema nueva = new ConfiguracionSistema();

                    nueva.setClave(HORAS_LIMITE_PAGO);
                    nueva.setDescripcion(
                            "Cantidad de horas disponibles para completar el pago");

                    return nueva;
                });

        configuracion.setValor(String.valueOf(horas));

        return configuracionRepository.save(configuracion);
    }

    // =========================================================
    // CONVERTIR Y VALIDAR HORAS
    // =========================================================

    private int convertirHoras(String valor) {

        if (valor == null || valor.isBlank()) {
            throw new IllegalStateException(
                    "La configuración HORAS_LIMITE_PAGO está vacía");
        }

        try {

            int horas = Integer.parseInt(valor.trim());

            validarHoras(horas);

            return horas;

        } catch (NumberFormatException e) {

            throw new IllegalStateException(
                    "La configuración HORAS_LIMITE_PAGO debe contener "
                            + "un número entero válido");
        }
    }

    private void validarHoras(int horas) {

        if (horas <= 0 || horas > HORAS_MAXIMAS) {

            throw new IllegalArgumentException(
                    "Las horas límite deben estar entre 1 y "
                            + HORAS_MAXIMAS);
        }
    }

    // =========================================================
    // NORMALIZAR CLAVE
    // =========================================================

    private String normalizarClave(String clave) {

        if (clave == null || clave.isBlank()) {
            throw new IllegalArgumentException(
                    "La clave de configuración es obligatoria");
        }

        return clave.trim().toUpperCase(Locale.ROOT);
    }

    // =========================================================
    // VALIDAR ID
    // =========================================================

    private void validarId(Long id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "El identificador indicado no es válido");
        }
    }
}
