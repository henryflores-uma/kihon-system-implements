
package com.sunkku.sistema.kihonsystem.service;

import com.sunkku.sistema.kihonsystem.model.DetalleVenta;
import com.sunkku.sistema.kihonsystem.model.Inscripcion;
import com.sunkku.sistema.kihonsystem.model.Persona;
import com.sunkku.sistema.kihonsystem.model.Venta;

import com.sunkku.sistema.kihonsystem.repository.DetalleVentaRepository;
import com.sunkku.sistema.kihonsystem.repository.InscripcionRepository;
import com.sunkku.sistema.kihonsystem.repository.PersonaRepository;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InscripcionService {

    private static final String PENDIENTE = "PENDIENTE";
    private static final String CONFIRMADA = "CONFIRMADA";
    private static final String VENCIDA = "VENCIDA";
    private static final String CANCELADA = "CANCELADA";

    private final InscripcionRepository inscripcionRepository;
    private final DetalleVentaRepository detalleVentaRepository;
    private final PersonaRepository personaRepository;

    public InscripcionService(
            InscripcionRepository inscripcionRepository,
            DetalleVentaRepository detalleVentaRepository,
            PersonaRepository personaRepository) {

        this.inscripcionRepository = inscripcionRepository;
        this.detalleVentaRepository = detalleVentaRepository;
        this.personaRepository = personaRepository;
    }

    // LISTAR TODAS
    @Transactional(readOnly = true)
    public List<Inscripcion> listarTodas() {
        return inscripcionRepository.findAll();
    }

    // BUSCAR POR ID
    @Transactional(readOnly = true)
    public Inscripcion buscarPorId(Long id) {

        validarId(id);

        return inscripcionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La inscripción indicada no existe"));
    }

    // BUSCAR POR PERSONA
    @Transactional(readOnly = true)
    public List<Inscripcion> buscarPorPersona(Long personaId) {

        validarId(personaId);

        return inscripcionRepository
                .findByPersonaIdOrderByFechaInscripcionDesc(personaId);
    }

    // BUSCAR POR DETALLE DE VENTA
    @Transactional(readOnly = true)
    public List<Inscripcion> buscarPorDetalleVenta(Long detalleVentaId) {

        validarId(detalleVentaId);

        return inscripcionRepository.findByDetalleVentaId(detalleVentaId);
    }

    // BUSCAR POR ESTADO
    @Transactional(readOnly = true)
    public List<Inscripcion> buscarPorEstado(String estado) {

        if (estado == null || estado.isBlank()) {
            throw new IllegalArgumentException(
                    "Debes indicar el estado de la inscripción");
        }

        return inscripcionRepository
                .findByEstadoOrderByFechaInscripcionDesc(
                        estado.trim().toUpperCase());
    }

    // REGISTRAR INSCRIPCIÓN
    @Transactional
    public Inscripcion registrar(
            Long detalleVentaId,
            Long personaId,
            String observaciones) {

        validarId(detalleVentaId);
        validarId(personaId);

        DetalleVenta detalleVenta = detalleVentaRepository
                .findById(detalleVentaId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "El detalle de venta indicado no existe"));

        // Verificar que el detalle corresponda a un servicio.
        if (detalleVenta.getServicio() == null
                || detalleVenta.getProducto() != null) {

            throw new IllegalArgumentException(
                    "Solo se pueden generar inscripciones para servicios");
        }

        Venta venta = detalleVenta.getVenta();

        if (venta == null) {
            throw new IllegalArgumentException(
                    "El detalle de venta no tiene una venta asociada");
        }

        if (!PENDIENTE.equals(venta.getEstado())) {
            throw new IllegalArgumentException(
                    "Solo se pueden inscribir participantes en ventas pendientes");
        }

        if (venta.getFechaLimitePago() == null) {
            throw new IllegalStateException(
                    "La venta no tiene una fecha límite de pago");
        }

        if (!venta.getFechaLimitePago().isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "El plazo de pago de esta venta ya venció");
        }

        Persona persona = personaRepository.findById(personaId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "La persona que deseas inscribir no existe"));

        // Evitar inscripciones duplicadas.
        if (inscripcionRepository
                .existsByDetalleVentaIdAndPersonaId(
                        detalleVentaId,
                        personaId)) {

            throw new IllegalArgumentException(
                    "Esta persona ya está inscrita en este detalle de venta");
        }

        validarObservaciones(observaciones);

        Inscripcion inscripcion = new Inscripcion();

        inscripcion.setDetalleVenta(detalleVenta);
        inscripcion.setPersona(persona);
        inscripcion.setEstado(PENDIENTE);
        inscripcion.setFechaLimitePago(venta.getFechaLimitePago());

        if (observaciones != null && !observaciones.isBlank()) {
            inscripcion.setObservaciones(observaciones.trim());
        }

        return inscripcionRepository.save(inscripcion);
    }

    // CONFIRMAR INSCRIPCIÓN
    @Transactional
    public Inscripcion confirmar(Long id) {

        Inscripcion inscripcion = buscarPorId(id);

        if (!PENDIENTE.equals(inscripcion.getEstado())) {
            throw new IllegalArgumentException(
                    "Solo se pueden confirmar inscripciones pendientes");
        }

        if (!inscripcion.getFechaLimitePago().isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException(
                    "No se puede confirmar una inscripción cuyo plazo ya venció");
        }

        Venta venta = inscripcion.getDetalleVenta().getVenta();

        if (!"COMPLETADA".equals(venta.getEstado())) {
            throw new IllegalArgumentException(
                    "La venta debe estar completada para confirmar la inscripción");
        }

        inscripcion.setEstado(CONFIRMADA);
        inscripcion.setFechaConfirmacion(LocalDateTime.now());

        return inscripcionRepository.save(inscripcion);
    }

    // CANCELAR INSCRIPCIÓN PENDIENTE
    @Transactional
    public Inscripcion cancelar(Long id, String observaciones) {

        Inscripcion inscripcion = buscarPorId(id);

        if (!PENDIENTE.equals(inscripcion.getEstado())) {
            throw new IllegalArgumentException(
                    "Solo se pueden cancelar inscripciones pendientes");
        }

        validarObservaciones(observaciones);

        inscripcion.setEstado(CANCELADA);
        inscripcion.setFechaCancelacion(LocalDateTime.now());

        if (observaciones != null && !observaciones.isBlank()) {
            inscripcion.setObservaciones(observaciones.trim());
        }

        return inscripcionRepository.save(inscripcion);
    }

    // VENCER INSCRIPCIONES PENDIENTES
    @Transactional
    public int vencerPendientes() {

        LocalDateTime ahora = LocalDateTime.now();

        List<Inscripcion> vencidas = inscripcionRepository
                .findByEstadoAndFechaLimitePagoLessThanEqual(
                        PENDIENTE,
                        ahora);

        for (Inscripcion inscripcion : vencidas) {
            inscripcion.setEstado(VENCIDA);
        }

        inscripcionRepository.saveAll(vencidas);

        return vencidas.size();
    }

    // VALIDAR IDENTIFICADORES
    private void validarId(Long id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "El identificador indicado no es válido");
        }
    }

    // VALIDAR OBSERVACIONES
    private void validarObservaciones(String observaciones) {

        if (observaciones != null && observaciones.length() > 500) {
            throw new IllegalArgumentException(
                    "Las observaciones no pueden superar los 500 caracteres");
        }
    }
}
