
package com.ok4ib.paride.fetcher.exceptions;

public class HostResolutionException extends HttpTransportException {

    private static final long serialVersionUID = 1L;

    public HostResolutionException(String message, Throwable cause) {
        super(message, cause);
    }
}
