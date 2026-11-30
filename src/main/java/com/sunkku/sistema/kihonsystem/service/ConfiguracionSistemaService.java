
package com.sunkku.sistema.kihonsystem.service;

import com.sunkku.sistema.kihonsystem.model.ConfiguracionSistema;
import com.sunkku.sistema.kihonsystem.repository.ConfiguracionSistemaRepository;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConfiguracionSistemaService {

    private static final String HORAS_LIMITE_PAGO = "HORAS_LIMITE_PAGO";
    private static final int HORAS_POR_DEFECTO = 48;

    private final ConfiguracionSistemaRepository configuracionRepository;

    public ConfiguracionSistemaService(
            ConfiguracionSistemaRepository configuracionRepository) {

        this.configuracionRepository = configuracionRepository;
    }

    // LISTAR TODAS LAS CONFIGURACIONES
    @Transactional(readOnly = true)
    public List<ConfiguracionSistema> listarTodas() {
        return configuracionRepository.findAll();
    }

    // BUSCAR POR ID
    @Transactional(readOnly = true)
    public ConfiguracionSistema buscarPorId(Long id) {

        validarId(id);

        return configuracionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La configuración indicada no existe"));
    }

    // BUSCAR POR CLAVE
    @Transactional(readOnly = true)
    public ConfiguracionSistema buscarPorClave(String clave) {

        validarClave(clave);

        return configuracionRepository.findByClave(clave.trim())
                .orElseThrow(() -> new IllegalArgumentException(
                        "No existe la configuración: " + clave));
    }

    // OBTENER VALOR POR CLAVE
    @Transactional(readOnly = true)
    public String obtenerValor(String clave) {
        return buscarPorClave(clave).getValor();
    }

    // OBTENER HORAS LÍMITE DE PAGO
    @Transactional(readOnly = true)
    public int obtenerHorasLimitePago() {

        return configuracionRepository
                .findByClave(HORAS_LIMITE_PAGO)
                .map(configuracion -> convertirHoras(
                        configuracion.getValor()))
                .orElse(HORAS_POR_DEFECTO);
    }

    // GUARDAR CONFIGURACIÓN
    @Transactional
    public ConfiguracionSistema guardar(
            ConfiguracionSistema configuracion) {

        if (configuracion == null) {
            throw new IllegalArgumentException(
                    "La configuración no puede ser nula");
        }

        validarClave(configuracion.getClave());

        if (configuracion.getValor() == null
                || configuracion.getValor().isBlank()) {

            throw new IllegalArgumentException(
                    "El valor de la configuración es obligatorio");
        }

        String clave = configuracion.getClave().trim();
        String valor = configuracion.getValor().trim();

        if (HORAS_LIMITE_PAGO.equals(clave)) {
            convertirHoras(valor);
        }

        configuracion.setClave(clave);
        configuracion.setValor(valor);

        boolean existe = configuracionRepository.existsByClave(clave);

        if (existe) {

            ConfiguracionSistema existente = configuracionRepository
                    .findByClave(clave)
                    .orElseThrow(() -> new IllegalStateException(
                            "No se pudo recuperar la configuración"));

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

    // ACTUALIZAR HORAS LÍMITE DE PAGO
    @Transactional
    public ConfiguracionSistema actualizarHorasLimitePago(int horas) {

        if (horas <= 0) {
            throw new IllegalArgumentException(
                    "Las horas límite de pago deben ser mayores que cero");
        }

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

    // CONVERTIR Y VALIDAR HORAS
    private int convertirHoras(String valor) {

        try {

            int horas = Integer.parseInt(valor);

            if (horas <= 0) {
                throw new IllegalArgumentException(
                        "Las horas límite deben ser mayores que cero");
            }

            return horas;

        } catch (NumberFormatException e) {

            throw new IllegalStateException(
                    "La configuración HORAS_LIMITE_PAGO debe contener un número entero válido");
        }
    }

    // VALIDAR CLAVE
    private void validarClave(String clave) {

        if (clave == null || clave.isBlank()) {
            throw new IllegalArgumentException(
                    "La clave de configuración es obligatoria");
        }
    }

    // VALIDAR ID
    private void validarId(Long id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "El identificador indicado no es válido");
        }
    }
}
