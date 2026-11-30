package com.sunkku.sistema.kihonsystem.dto;

public record CompradorVentaDTO(
        Long clienteId,
        Long personaId,
        String nombreCompleto,
        String tipoDocumento,
        String numeroDocumento,
        String telefono,
        String correo) {
}