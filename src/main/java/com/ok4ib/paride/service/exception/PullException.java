package com.ok4ib.paride.service.exception; // O nel package dei servizi/eccezioni che preferisci

import java.io.Serial;

/**
 * Eccezione a runtime lanciata quando si verifica un errore durante 
 * il processo di pull (download HTTP o parsing) di una sorgente RSS/Atom.
 */
public class PullException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    public PullException(String message) {
        super(message);
    }

    public PullException(String message, Throwable cause) {
        super(message, cause);
    }

    public PullException(Throwable cause) {
        super(cause);
    }
}