package com.ok4ib.paride.persistence;

import java.io.Serial;

/**
 * Eccezione a runtime personalizzata per incapsulare gli errori di persistenza 
 * (es. problemi con SQLite, errori SQL o I/O del database), evitando 
 * di propagare eccezioni verificate (checked exceptions) nei layer superiori.
 */
public class PersistenceException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public PersistenceException(String message) {
        super(message);
    }

    public PersistenceException(String message, Throwable cause) {
        super(message, cause);
    }

    public PersistenceException(Throwable cause) {
        super(cause);
    }
}