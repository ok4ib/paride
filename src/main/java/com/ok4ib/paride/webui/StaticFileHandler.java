package com.ok4ib.paride.webui;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

import com.ok4ib.paride.webui.cache.ClasspathResourceCache;
import com.sun.net.httpserver.HttpExchange;

public final class StaticFileHandler implements SafeHttpHandler {

  private static final String STATIC_ROOT = "/templates";

  private final String classpathResourcePath; // es. "/templates/css/style.css"
  private final String contentType; // es. "text/css; charset=UTF-8"

  public StaticFileHandler(String classpathResourcePath, String contentType) {
    Objects.requireNonNull(classpathResourcePath, "classpathResourcePath cannot be null");
    this.contentType = Objects.requireNonNull(contentType, "contentType cannot be null");

    String normalized = classpathResourcePath.trim();
    if (normalized.isEmpty() || normalized.contains("..") || normalized.contains("\\")) {
      throw new IllegalArgumentException("Invalid static resource path: " + classpathResourcePath);
    }
    String withLeadingSlash = normalized.startsWith("/") ? normalized : "/" + normalized;
    this.classpathResourcePath = STATIC_ROOT + withLeadingSlash;
  }

  @Override
  public void handle(HttpExchange exchange) throws Exception {
    String method = exchange.getRequestMethod();
    if (!"GET".equalsIgnoreCase(method)) {
      exchange.getResponseHeaders().set("Allow", "GET");
      exchange.sendResponseHeaders(405, -1);
      return;
    }
    handleGet(exchange);
  }

  private void handleGet(HttpExchange exchange) throws Exception {
    byte[] fileBytes;
    try {
      fileBytes = ClasspathResourceCache.getBytes(classpathResourcePath);
    } catch (IllegalStateException e) {
      byte[] errorBytes =
          ("File statico non trovato: " + classpathResourcePath).getBytes(StandardCharsets.UTF_8);
      exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
      exchange.sendResponseHeaders(404, errorBytes.length);
      try (var outputStream = exchange.getResponseBody()) {
        outputStream.write(errorBytes);
      }
      return;
    }

    exchange.getResponseHeaders().set("Content-Type", contentType);
    exchange.getResponseHeaders().set("Cache-Control", "public, max-age=3600");
    exchange.sendResponseHeaders(200, fileBytes.length);
    try (var os = exchange.getResponseBody()) {
      os.write(fileBytes);
    }
  }
}
