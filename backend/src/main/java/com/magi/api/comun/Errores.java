package com.magi.api.comun;

import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

/** Todos los errores salen igual: {"error": "mensaje para la persona"}. */
@RestControllerAdvice
public class Errores {

    public static ResponseStatusException error(HttpStatus estado, String mensaje) {
        return new ResponseStatusException(estado, mensaje);
    }

    @ExceptionHandler
    ResponseEntity<Map<String, String>> conocido(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode())
                .body(Map.of("error", e.getReason() == null ? "No se pudo completar" : e.getReason()));
    }

    @ExceptionHandler
    ResponseEntity<Map<String, String>> validacion(MethodArgumentNotValidException e) {
        var campo = e.getBindingResult().getFieldError();
        return ResponseEntity.badRequest()
                .body(Map.of("error", campo == null ? "Datos no válidos" : campo.getDefaultMessage()));
    }

    @ExceptionHandler
    ResponseEntity<Map<String, String>> ilegible(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(Map.of("error", "Datos no válidos"));
    }
}
