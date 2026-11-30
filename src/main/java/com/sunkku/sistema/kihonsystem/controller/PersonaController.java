
package com.sunkku.sistema.kihonsystem.controller;

import com.sunkku.sistema.kihonsystem.dto.PersonaCheckoutDTO;
import com.sunkku.sistema.kihonsystem.model.Persona;
import com.sunkku.sistema.kihonsystem.service.PersonaService;
import com.sunkku.sistema.kihonsystem.service.TipoDocumentoService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/personas")
public class PersonaController {

    private final PersonaService personaService;
    private final TipoDocumentoService tipoDocumentoService;

    public PersonaController(
            PersonaService personaService,
            TipoDocumentoService tipoDocumentoService) {
        this.personaService = personaService;
        this.tipoDocumentoService = tipoDocumentoService;
    }

    @GetMapping
    public ResponseEntity<List<Persona>> listarTodas() {
        return ResponseEntity.ok(personaService.listarTodas());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Persona> buscarPorId(
            @PathVariable Long id) {

        return personaService.buscarPorId(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Buscar persona por tipo y número de documento
    @GetMapping("/buscar-documento")
    public ResponseEntity<?> buscarPorDocumento(
            @RequestParam Long tipoDocumentoId,
            @RequestParam String numeroDocumento) {

        if (tipoDocumentoId == null || tipoDocumentoId <= 0) {
            return ResponseEntity.badRequest()
                    .body("El tipo de documento no es válido.");
        }

        if (numeroDocumento == null || numeroDocumento.isBlank()) {
            return ResponseEntity.badRequest()
                    .body("Debe proporcionar un número de documento.");
        }

        var personaEncontrada = personaService.buscarPorDocumento(
                tipoDocumentoId,
                numeroDocumento);

        if (personaEncontrada.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("No se encontró una persona con ese documento.");
        }

        Persona persona = personaEncontrada.get();

        PersonaCheckoutDTO respuesta = new PersonaCheckoutDTO(
                persona.getId(),
                persona.getTipoDocumento().getId(),
                persona.getTipoDocumento().getNombre(),
                persona.getNumeroDocumento(),
                persona.getNombre(),
                persona.getApellido(),
                persona.getTelefono(),
                persona.getCorreo(),
                persona.getFechaNacimiento());

        return ResponseEntity.ok(respuesta);
    }

    @PostMapping
    public ResponseEntity<?> guardar(
            @Valid @RequestBody Persona persona) {

        if (persona.getTipoDocumento() == null
                || persona.getTipoDocumento().getId() == null) {
            return ResponseEntity.badRequest()
                    .body("Debe indicar el ID del tipo de documento.");
        }

        Long tipoId = persona.getTipoDocumento().getId();

        var tipoEncontrado = tipoDocumentoService.buscarPorId(tipoId);

        if (tipoEncontrado.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body("El tipo de documento indicado no existe.");
        }

        persona.setTipoDocumento(tipoEncontrado.get());

        return ResponseEntity.ok(personaService.guardar(persona));
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(
            @PathVariable Long id,
            @Valid @RequestBody Persona datos) {

        var personaEncontrada = personaService.buscarPorId(id);

        if (personaEncontrada.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        if (datos.getTipoDocumento() == null
                || datos.getTipoDocumento().getId() == null) {
            return ResponseEntity.badRequest()
                    .body("Debe indicar el ID del tipo de documento.");
        }

        var tipoEncontrado = tipoDocumentoService.buscarPorId(
                datos.getTipoDocumento().getId());

        if (tipoEncontrado.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body("El tipo de documento indicado no existe.");
        }

        Persona existente = personaEncontrada.get();

        existente.setNombre(datos.getNombre());
        existente.setApellido(datos.getApellido());
        existente.setTipoDocumento(tipoEncontrado.get());
        existente.setNumeroDocumento(datos.getNumeroDocumento());
        existente.setTelefono(datos.getTelefono());
        existente.setCorreo(datos.getCorreo());
        existente.setFechaNacimiento(datos.getFechaNacimiento());
        existente.setGenero(datos.getGenero());
        existente.setDireccion(datos.getDireccion());
        existente.setFoto(datos.getFoto());

        return ResponseEntity.ok(personaService.guardar(existente));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {

        return personaService.buscarPorId(id)
                .map(persona -> {
                    personaService.eliminar(id);
                    return ResponseEntity.noContent().<Void>build();
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
