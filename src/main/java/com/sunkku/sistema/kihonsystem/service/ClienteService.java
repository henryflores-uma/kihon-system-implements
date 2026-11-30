
package com.sunkku.sistema.kihonsystem.service;

import com.sunkku.sistema.kihonsystem.model.Cliente;
import com.sunkku.sistema.kihonsystem.model.Persona;
import com.sunkku.sistema.kihonsystem.repository.ClienteRepository;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClienteService {

    private final ClienteRepository clienteRepository;

    public ClienteService(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    public List<Cliente> listarTodas() {
        return clienteRepository.findAll();
    }

    public Optional<Cliente> buscarPorId(Long id) {
        return clienteRepository.findById(id);
    }

    public Cliente guardar(Cliente cliente) {
        return clienteRepository.save(cliente);
    }

    public void eliminar(Long id) {
        clienteRepository.deleteById(id);
    }

    public boolean existePorPersonaId(Long personaId) {
        return clienteRepository.existsByPersonaId(personaId);
    }

    // Buscar cliente mediante el ID de su persona
    public Optional<Cliente> buscarPorPersonaId(Long personaId) {
        return clienteRepository.findByPersonaId(personaId);
    }

    // Obtener un cliente existente o registrarlo si no existe
    @Transactional
    public Cliente obtenerOCrearCliente(Persona persona) {

        if (persona == null || persona.getId() == null) {
            throw new IllegalArgumentException(
                    "Debe proporcionar una persona previamente registrada.");
        }

        Optional<Cliente> clienteExistente = clienteRepository.findByPersonaId(persona.getId());

        if (clienteExistente.isPresent()) {
            return clienteExistente.get();
        }

        Cliente nuevoCliente = new Cliente();

        nuevoCliente.setPersona(persona);
        nuevoCliente.setEstado("ACTIVO");

        return clienteRepository.save(nuevoCliente);
    }
}
