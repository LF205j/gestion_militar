package com.defensa.gestion_militar.Exceptions;

public class AccesoDenegadoException extends RuntimeException {

    public AccesoDenegadoException(String message) {
        super(message);
    }

    public AccesoDenegadoException(String message, Throwable cause) {
        super(message, cause);
    }
}
