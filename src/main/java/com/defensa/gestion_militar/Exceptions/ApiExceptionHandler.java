package com.defensa.gestion_militar.Exceptions;

import com.defensa.gestion_militar.DTOs.Response.ErrorResponseDTO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.stream.Collectors;

/**
 * Manejador global de excepciones para controladores REST (@RestController).
 * Garantiza que todo error en los endpoints REST (@RestController) devuelva
 * siempre JSON
 * estandarizado con ErrorResponseDTO y el código HTTP correspondiente.
 */
@RestControllerAdvice(annotations = RestController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiExceptionHandler {

        @ExceptionHandler(CredencialInvalidaException.class)
        public ResponseEntity<ErrorResponseDTO> handleCredencialInvalida(
                        CredencialInvalidaException ex, HttpServletRequest request) {
                return buildResponse(HttpStatus.UNAUTHORIZED, ex.getMessage(), request);
        }

        @ExceptionHandler(AccesoDenegadoException.class)
        public ResponseEntity<ErrorResponseDTO> handleAccesoDenegado(
                        AccesoDenegadoException ex, HttpServletRequest request) {
                return buildResponse(HttpStatus.FORBIDDEN, ex.getMessage(), request);
        }

        @ExceptionHandler(RecursosNoEncontradoException.class)
        public ResponseEntity<ErrorResponseDTO> handleRecursoNoEncontrado(
                        RecursosNoEncontradoException ex, HttpServletRequest request) {
                return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage(), request);
        }

        @ExceptionHandler(NoResourceFoundException.class)
        public ResponseEntity<ErrorResponseDTO> handleNoResourceFound(
                        NoResourceFoundException ex, HttpServletRequest request) {
                return buildResponse(HttpStatus.NOT_FOUND,
                                "Endpoint o recurso no encontrado: " + request.getRequestURI(), request);
        }

        @ExceptionHandler(ReglaNegocioException.class)
        public ResponseEntity<ErrorResponseDTO> handleReglaNegocio(
                        ReglaNegocioException ex, HttpServletRequest request) {
                return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
        }

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ErrorResponseDTO> handleValidationErrors(
                        MethodArgumentNotValidException ex, HttpServletRequest request) {
                String detalles = ex.getBindingResult().getFieldErrors().stream()
                                .map(err -> err.getField() + ": " + err.getDefaultMessage())
                                .collect(Collectors.joining("; "));
                return buildResponse(HttpStatus.BAD_REQUEST,
                                detalles.isBlank() ? "Datos de entrada inválidos." : detalles,
                                request);
        }

        @ExceptionHandler(HttpMessageNotReadableException.class)
        public ResponseEntity<ErrorResponseDTO> handleUnreadableBody(
                        HttpMessageNotReadableException ex, HttpServletRequest request) {
                return buildResponse(HttpStatus.BAD_REQUEST,
                                "El cuerpo JSON de la petición es inválido o está mal formado.", request);
        }

        @ExceptionHandler(MissingServletRequestParameterException.class)
        public ResponseEntity<ErrorResponseDTO> handleMissingParam(
                        MissingServletRequestParameterException ex, HttpServletRequest request) {
                return buildResponse(HttpStatus.BAD_REQUEST,
                                "Falta el parámetro obligatorio: " + ex.getParameterName(), request);
        }

        @ExceptionHandler(MethodArgumentTypeMismatchException.class)
        public ResponseEntity<ErrorResponseDTO> handleTypeMismatch(
                        MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
                return buildResponse(HttpStatus.BAD_REQUEST,
                                "Tipo de dato inválido para el parámetro '" + ex.getName() + "'.", request);
        }

        @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
        public ResponseEntity<ErrorResponseDTO> handleMethodNotSupported(
                        HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
                return buildResponse(HttpStatus.METHOD_NOT_ALLOWED,
                                "Método HTTP no permitido (" + ex.getMethod() + ") para esta ruta.", request);
        }

        @ExceptionHandler(IllegalArgumentException.class)
        public ResponseEntity<ErrorResponseDTO> handleIllegalArgument(
                        IllegalArgumentException ex, HttpServletRequest request) {
                return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
        }

        @ExceptionHandler(Exception.class)
        public ResponseEntity<ErrorResponseDTO> handleGenericException(
                        Exception ex, HttpServletRequest request) {
                return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR,
                                "Ocurrió un error interno inesperado en el servidor.", request);
        }

    private ResponseEntity<ErrorResponseDTO> buildResponse(
            HttpStatus status, String mensaje, HttpServletRequest request) {
        ErrorResponseDTO body = ErrorResponseDTO.of(
                status.value(),
                status.getReasonPhrase(),
                mensaje != null ? mensaje : status.getReasonPhrase(),
                request.getRequestURI());
        return ResponseEntity.status(status).body(body);
    }
}
