package com.byto.ms.inventario.excepcion;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Convierte las excepciones en respuestas JSON con el formato del contrato.
 * Así los controladores quedan limpios: solo lanzan la excepción y este manejador responde.
 */
@RestControllerAdvice
public class ManejadorErrores {

    private static final Logger log = LoggerFactory.getLogger(ManejadorErrores.class);

    /** Cualquier subclase de ErrorNegocio: cada una sabe su propio estado HTTP. */
    @ExceptionHandler(ErrorNegocio.class)
    public ResponseEntity<RespuestaError> negocio(ErrorNegocio e) {
        return ResponseEntity.status(e.estadoHttp()).body(new RespuestaError(e.getCodigo(), e.getMessage()));
    }

    /** Falló una anotación de validación (@NotBlank, @Pattern...) de un DTO. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<RespuestaError> validacion(MethodArgumentNotValidException e) {
        var campo = e.getBindingResult().getFieldError();
        String mensaje = campo == null ? "Datos inválidos." : campo.getField() + ": " + campo.getDefaultMessage();
        return ResponseEntity.badRequest().body(new RespuestaError("DATOS_INVALIDOS", mensaje));
    }

    /** JSON mal formado o con un valor de enum que no existe. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<RespuestaError> jsonInvalido(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(new RespuestaError("DATOS_INVALIDOS", "El cuerpo de la petición no es válido."));
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<RespuestaError> sinToken(MissingRequestHeaderException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(new RespuestaError("SIN_SESION", "Falta la cabecera Authorization."));
    }

    /**
     * Error inesperado: se registra para depurar y al cliente solo se le dice que falló,
     * sin detalles internos (no se filtra información del servidor).
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<RespuestaError> inesperado(Exception e) {
        log.error("Error inesperado", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new RespuestaError("ERROR_INTERNO", "Ocurrió un error en el servidor."));
    }
}
