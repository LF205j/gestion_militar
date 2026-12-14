package com.defensa.gestion_militar.Exceptions;

public class CredencialInvalidaException extends RuntimeException {

    public CredencialInvalidaException(String message) {
        super(message);
    }

    public CredencialInvalidaException(String message, Throwable cause) {
        super(message, cause);
    }
}
