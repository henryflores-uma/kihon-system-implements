
package com.sunkku.sistema.kihonsystem.exception;

import jakarta.persistence.EntityNotFoundException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

        private static final Logger logger = LoggerFactory.getLogger(GlobalExceptionHandler.class);

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<Map<String, Object>> manejarValidacion(
                        MethodArgumentNotValidException ex) {

                Map<String, String> errores = ex.getBindingResult()
                                .getFieldErrors()
                                .stream()
                                .collect(Collectors.toMap(
                                                error -> error.getField(),
                                                error -> error.getDefaultMessage() != null
                                                                ? error.getDefaultMessage()
                                                                : "Valor inválido",
                                                (primero, segundo) -> primero,
                                                LinkedHashMap::new));

                Map<String, Object> respuesta = new LinkedHashMap<>();
                respuesta.put("estado", HttpStatus.BAD_REQUEST.value());
                respuesta.put("error", "Error de validación");
                respuesta.put("detalles", errores);

                return ResponseEntity.badRequest().body(respuesta);
        }

        @ExceptionHandler(IllegalArgumentException.class)
        public ResponseEntity<Map<String, Object>> manejarArgumentoInvalido(
                        IllegalArgumentException ex) {

                return crearRespuesta(
                                HttpStatus.BAD_REQUEST,
                                "Solicitud inválida",
                                ex.getMessage());
        }

        @ExceptionHandler(IllegalStateException.class)
        public ResponseEntity<Map<String, Object>> manejarEstadoInvalido(
                        IllegalStateException ex) {

                return crearRespuesta(
                                HttpStatus.CONFLICT,
                                "Operación no permitida",
                                ex.getMessage());
        }

        @ExceptionHandler(EntityNotFoundException.class)
        public ResponseEntity<Map<String, Object>> manejarEntidadNoEncontrada(
                        EntityNotFoundException ex) {

                return crearRespuesta(
                                HttpStatus.NOT_FOUND,
                                "Recurso no encontrado",
                                "El registro solicitado no existe.");
        }

        @ExceptionHandler(DataIntegrityViolationException.class)
        public ResponseEntity<Map<String, Object>> manejarIntegridad(
                        DataIntegrityViolationException ex) {

                return crearRespuesta(
                                HttpStatus.CONFLICT,
                                "Conflicto de datos",
                                "La operación incumple una restricción de la base de datos.");
        }

        @ExceptionHandler(HttpMessageNotReadableException.class)
        public ResponseEntity<Map<String, Object>> manejarJsonInvalido(
                        HttpMessageNotReadableException ex) {

                return crearRespuesta(
                                HttpStatus.BAD_REQUEST,
                                "JSON inválido",
                                "Revisa el formato y los tipos de los datos enviados.");
        }

        @ExceptionHandler(Exception.class)
        public ResponseEntity<Map<String, Object>> manejarErrorGeneral(
                        Exception ex) {

                logger.error("Error interno no controlado", ex);

                return crearRespuesta(
                                HttpStatus.INTERNAL_SERVER_ERROR,
                                "Error interno",
                                "Ocurrió un error inesperado. Inténtalo nuevamente.");
        }

        private ResponseEntity<Map<String, Object>> crearRespuesta(
                        HttpStatus estado,
                        String error,
                        String mensaje) {

                Map<String, Object> respuesta = new LinkedHashMap<>();

                respuesta.put("estado", estado.value());
                respuesta.put("error", error);
                respuesta.put("mensaje", mensaje);

                return ResponseEntity.status(estado).body(respuesta);
        }
}
