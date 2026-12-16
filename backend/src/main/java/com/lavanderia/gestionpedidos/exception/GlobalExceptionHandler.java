package com.lavanderia.gestionpedidos.exception;

import java.util.Map;
import java.util.NoSuchElementException;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private ResponseEntity<?> error(int status, String mensaje) {
        return ResponseEntity.status(status).body(Map.of("estado",status,"mensaje",mensaje));
    }
    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<?> ausente(NoSuchElementException e) { return error(404,e.getMessage()); }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<?> invalido(IllegalArgumentException e) { return error(400,e.getMessage()); }

    @ExceptionHandler({HttpMessageNotReadableException.class,MethodArgumentNotValidException.class,
        org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class,
        org.springframework.web.bind.MissingServletRequestParameterException.class})
    public ResponseEntity<?> formato() { return error(400,"Revisa los datos enviados."); }

    @ExceptionHandler(Conflicto.class)
    public ResponseEntity<?> conflicto(Conflicto e) { return error(409,e.getMessage()); }

    @ExceptionHandler({DataIntegrityViolationException.class, org.hibernate.exception.ConstraintViolationException.class})
    public ResponseEntity<?> integridad() { return error(409,"Operación repetida o registro vinculado a otros datos."); }

    @ExceptionHandler(org.springframework.security.authentication.BadCredentialsException.class)
    public ResponseEntity<?> credenciales() { return error(401,"Usuario o contraseña incorrectos"); }
}
