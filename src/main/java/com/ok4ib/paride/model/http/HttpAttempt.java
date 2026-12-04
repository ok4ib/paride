package com.ok4ib.paride.model.http;

import java.io.IOException;
import java.io.InputStream;
import java.util.Objects;

/**
 * Represents the response received from an HTTP fetch operation, exposing the
 * status code, final resolved URI, response headers, and the body stream.
 */
public record HttpAttempt(
        HttpReport httpReport,
        InputStream bodyInputStream
) implements AutoCloseable {

    public HttpAttempt {
        Objects.requireNonNull(httpReport, "httpReport must not be null");
        Objects.requireNonNull(bodyInputStream, "bodyInputStream must not be null");
    }

    @Override
    public void close() throws IOException {
        bodyInputStream.close();
    }
}