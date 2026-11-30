
package com.sunkku.sistema.kihonsystem.service;

import com.sunkku.sistema.kihonsystem.model.FormaPago;
import com.sunkku.sistema.kihonsystem.repository.FormaPagoRepository;

import jakarta.persistence.EntityNotFoundException;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FormaPagoService {

    private static final String ACTIVO = "ACTIVO";

    private final FormaPagoRepository formaPagoRepository;

    public FormaPagoService(FormaPagoRepository formaPagoRepository) {
        this.formaPagoRepository = formaPagoRepository;
    }

    // Listar todas las formas de pago
    @Transactional(readOnly = true)
    public List<FormaPago> listarTodas() {
        return formaPagoRepository.findAll();
    }

    // Listar únicamente las formas de pago activas
    @Transactional(readOnly = true)
    public List<FormaPago> listarActivas() {
        return formaPagoRepository.findByEstadoIgnoreCaseOrderByNombreAsc(ACTIVO);
    }

    // Buscar una forma de pago por ID
    @Transactional(readOnly = true)
    public Optional<FormaPago> buscarPorId(Long id) {
        return formaPagoRepository.findById(id);
    }

    // Buscar una forma de pago activa por ID
    @Transactional(readOnly = true)
    public FormaPago buscarActivaPorId(Long id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "El ID de la forma de pago no es válido");
        }

        FormaPago formaPago = formaPagoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Forma de pago no encontrada"));

        if (!ACTIVO.equalsIgnoreCase(formaPago.getEstado())) {
            throw new IllegalStateException(
                    "La forma de pago seleccionada no está activa");
        }

        return formaPago;
    }

    // Guardar una forma de pago
    @Transactional
    public FormaPago guardar(FormaPago formaPago) {

        if (formaPago == null) {
            throw new IllegalArgumentException(
                    "La forma de pago no puede ser nula");
        }

        if (formaPago.getNombre() == null
                || formaPago.getNombre().isBlank()) {
            throw new IllegalArgumentException(
                    "El nombre de la forma de pago es obligatorio");
        }

        if (formaPago.getEstado() == null
                || formaPago.getEstado().isBlank()) {
            throw new IllegalArgumentException(
                    "El estado de la forma de pago es obligatorio");
        }

        Optional<FormaPago> existente = formaPagoRepository
                .findByNombreIgnoreCase(formaPago.getNombre().trim());

        if (existente.isPresent()
                && !existente.get().getId().equals(formaPago.getId())) {
            throw new IllegalArgumentException(
                    "Ya existe una forma de pago con ese nombre");
        }

        formaPago.setNombre(formaPago.getNombre().trim());

        return formaPagoRepository.save(formaPago);
    }

    // Eliminar una forma de pago
    @Transactional
    public void eliminar(Long id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException(
                    "El ID de la forma de pago no es válido");
        }

        FormaPago formaPago = formaPagoRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Forma de pago no encontrada"));

        formaPago.setEstado("INACTIVO");

        formaPagoRepository.save(formaPago);
    }
}
