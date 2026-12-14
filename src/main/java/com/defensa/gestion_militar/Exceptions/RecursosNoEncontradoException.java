package com.defensa.gestion_militar.Exceptions;

public class RecursosNoEncontradoException extends RuntimeException {

    public RecursosNoEncontradoException(String message) {
        super(message);
    }

    public RecursosNoEncontradoException(String message, Throwable cause) {
        super(message, cause);
    }
}
