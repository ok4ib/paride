package com.ok4ib.paride.model;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Objects;
import java.util.Optional;

public record WebSourceUri(URI value) {

    public WebSourceUri {
        Objects.requireNonNull(value, "URI cannot be null");

        String scheme = value.getScheme();
        if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) {
            throw new IllegalArgumentException("URL scheme must be http or https: " + value);
        }

        if (value.getHost() == null || value.getHost().isBlank()) {
            throw new IllegalArgumentException("URL must contain a valid host: " + value);
        }

        if (value.getUserInfo() != null) {
            throw new IllegalArgumentException("URL must not contain user credentials: " + value);
        }

        int port = value.getPort();
        if (port != -1 && (port < 1 || port > 65535)) {
            throw new IllegalArgumentException("Invalid port in URL: " + value);
        }
    }

    public static Optional<WebSourceUri> tryParse(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(parse(rawUrl));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
    
    public static WebSourceUri parse(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new IllegalArgumentException("URL cannot be blank");
        }
        try {
            URI parsed = new URI(rawUrl.trim());
            URI normalized = (parsed.getFragment() == null)
                ? parsed
                : new URI(
                    parsed.getScheme(),
                    parsed.getAuthority(),
                    parsed.getPath(),
                    parsed.getQuery(),
                    null
                );
            return new WebSourceUri(normalized);
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Malformed URL: " + rawUrl, e);
        }
    }

    @Override
    public String toString() {
        return value.toString();
    }
}