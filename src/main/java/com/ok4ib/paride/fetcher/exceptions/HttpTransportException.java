
package com.ok4ib.paride.fetcher.exceptions;

public class HttpTransportException extends HttpFetchException {

    private static final long serialVersionUID = 1L;

    public HttpTransportException(String message, Throwable cause) {
        super(message, cause);
    }
}
