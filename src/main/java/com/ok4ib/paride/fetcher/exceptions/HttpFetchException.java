package com.ok4ib.paride.fetcher.exceptions;

import java.io.IOException;

public class HttpFetchException extends IOException {

    private static final long serialVersionUID = 1L;

    public HttpFetchException(String message) {
        super(message);
    }

    public HttpFetchException(String message, Throwable cause) {
        super(message, cause);
    }
}