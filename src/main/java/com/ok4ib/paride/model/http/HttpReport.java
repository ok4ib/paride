package com.ok4ib.paride.model.http;

import java.net.http.HttpHeaders;
import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

import com.ok4ib.paride.model.WebSourceUri;

public record HttpReport(
		WebSourceUri requestedUri,
        int statusCode,
        WebSourceUri finalUri,
        HttpHeaders headers,
        Duration elapsed
) {

    public boolean wasRedirected() {
        return redirectedUrl().isPresent();
    }
    public Optional<WebSourceUri> redirectedUrl() {
        if (finalUri == null || Objects.equals(requestedUri, finalUri)) {
            return Optional.empty();
        }
        return Optional.of(finalUri);
    }

    public Optional<String> declaredContentType() {
        return headers == null ? Optional.empty() : headers.firstValue("Content-Type");
    }

    public Optional<String> etag() {
        return headers == null ? Optional.empty() : headers.firstValue("ETag");
    }

    public Optional<String> lastModified() {
        return headers == null ? Optional.empty() : headers.firstValue("Last-Modified");
    }

    public Optional<String> cacheControl() {
        return headers == null ? Optional.empty() : headers.firstValue("Cache-Control");
    }

    public Optional<String> expires() {
        return headers == null ? Optional.empty() : headers.firstValue("Expires");
    }

    public Optional<String> retryAfter() {
        return headers == null ? Optional.empty() : headers.firstValue("Retry-After");
    }

    public boolean supportsConditionalGet() {
        return etag().isPresent() || lastModified().isPresent();
    }
}