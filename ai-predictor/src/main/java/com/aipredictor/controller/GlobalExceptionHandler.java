package com.aipredictor.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

/**
 * ============================================================
 * MANEJADOR GLOBAL DE EXCEPCIONES: GlobalExceptionHandler
 * ============================================================
 *
 * Intercepta excepciones lanzadas en cualquier controlador REST
 * y las convierte en respuestas JSON con estructura uniforme.
 *
 * Sin este handler, Spring devolvería stack traces en HTML,
 * lo cual no es apropiado para una API REST.
 *
 * Patrón: @RestControllerAdvice = AOP + ResponseEntityExceptionHandler
 * Principio: Responsabilidad Única - centraliza el manejo de errores
 * ============================================================
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Maneja errores de validación de Bean Validation (@Valid).
     * Ejemplo: TrainingRequest con lista vacía de dataPoints.
     *
     * Devuelve 400 Bad Request con detalle de los campos inválidos.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationErrors(
            MethodArgumentNotValidException ex) {

        Map<String, String> fieldErrors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String field   = ((FieldError) error).getField();
            String message = error.getDefaultMessage();
            fieldErrors.put(field, message);
        });

        log.warn("Error de validación: {}", fieldErrors);

        return ResponseEntity.badRequest().body(Map.of(
            "error",       "Validation Error",
            "message",     "Los datos de entrada no son válidos",
            "fieldErrors", fieldErrors,
            "status",      400,
            "timestamp",   currentTimestamp()
        ));
    }

    /**
     * Maneja argumentos ilegales (datos inválidos para el modelo).
     * Devuelve 400 Bad Request.
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(
            IllegalArgumentException ex) {

        log.warn("Argumento inválido: {}", ex.getMessage());

        return ResponseEntity.badRequest().body(Map.of(
            "error",     "Bad Request",
            "message",   ex.getMessage(),
            "status",    400,
            "timestamp", currentTimestamp()
        ));
    }

    /**
     * Maneja estados ilegales (ej: predecir sin haber entrenado).
     * Devuelve 409 Conflict.
     */
    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalState(
            IllegalStateException ex) {

        log.warn("Estado inválido: {}", ex.getMessage());

        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of(
            "error",     "Conflict",
            "message",   ex.getMessage(),
            "status",    409,
            "timestamp", currentTimestamp()
        ));
    }

    /**
     * Manejador catch-all para cualquier otra excepción no esperada.
     * Devuelve 500 Internal Server Error.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGenericException(Exception ex) {
        log.error("Error inesperado: {}", ex.getMessage(), ex);

        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
            "error",     "Internal Server Error",
            "message",   "Ocurrió un error interno. Revise los logs.",
            "detail",    ex.getMessage(),
            "status",    500,
            "timestamp", currentTimestamp()
        ));
    }

    /**
     * Genera un timestamp formateado para las respuestas de error.
     */
    private String currentTimestamp() {
        return LocalDateTime.now()
            .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
    }
}
