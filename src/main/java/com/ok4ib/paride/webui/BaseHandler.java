package com.ok4ib.paride.webui;

import com.ok4ib.paride.io.SizeLimitedInputStream;
import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public abstract class BaseHandler implements SafeHttpHandler {
  private static final long MAX_REQUEST_BODY_SIZE = 64 * 1024; // 64 KiB

  protected static String extractFormParam(String body, String paramName) {
    if (body == null || body.isBlank() || paramName == null) {
      return null;
    }
    for (String pair : body.split("&")) {
      if (pair.isEmpty()) {
        continue;
      }
      String[] keyValue = pair.split("=", 2);
      String key = URLDecoder.decode(keyValue[0], StandardCharsets.UTF_8);
      if (paramName.equals(key)) {
        String rawVal = keyValue.length == 2 ? keyValue[1] : "";
        return URLDecoder.decode(rawVal, StandardCharsets.UTF_8);
      }
    }
    return null;
  }

  protected static String readBodyUtf8(HttpExchange exchange) throws IOException {
    try (InputStream is =
        new SizeLimitedInputStream(exchange.getRequestBody(), MAX_REQUEST_BODY_SIZE)) {
      return new String(is.readAllBytes(), StandardCharsets.UTF_8);
    }
  }

  protected static void sendHtml(HttpExchange exchange, int statusCode, String html)
      throws IOException {
    byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
    exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
    exchange.sendResponseHeaders(statusCode, bytes.length);
    try (var os = exchange.getResponseBody()) {
      os.write(bytes);
    }
  }

  protected static String extractFormParamOrEmpty(String body, String paramName) {
    String val = extractFormParam(body, paramName);
    return val != null ? val : "";
  }

  protected static void sendRedirect(HttpExchange exchange, String location) throws IOException {
    exchange.getResponseHeaders().set("Location", location);
    exchange.sendResponseHeaders(303, -1);
    exchange.close();
  }

  protected static boolean isMethodAllowed(HttpExchange exchange, String... allowedMethods)
      throws IOException {
    String requestMethod = exchange.getRequestMethod();

    for (String allowedMethod : allowedMethods) {
      if (allowedMethod.equalsIgnoreCase(requestMethod)) {
        return true;
      }
    }

    exchange.getResponseHeaders().set("Allow", String.join(", ", allowedMethods));
    exchange.sendResponseHeaders(405, -1);
    exchange.close();

    return false;
  }

  protected static Locale resolveLocale(HttpExchange exchange, LocaleResolver localeResolver) {
    String acceptLanguage = exchange.getRequestHeaders().getFirst("Accept-Language");

    return localeResolver.resolve(acceptLanguage);
  }

  protected int parsePageParam(HttpExchange exchange) {
    return getQueryParam(exchange, "page")
        .map(value -> {
          try {
            return Math.max(1, Integer.parseInt(value));
          } catch (NumberFormatException ignored) {
            return 1;
          }
        })
        .orElse(1);
  }

  protected Optional<String> getQueryParam(HttpExchange exchange, String paramName) {
    Objects.requireNonNull(exchange, "exchange");
    Objects.requireNonNull(paramName, "paramName");

    if (paramName.isBlank()) {
      throw new IllegalArgumentException("paramName must not be blank");
    }

    String query = exchange.getRequestURI().getRawQuery();

    if (query == null || query.isBlank()) {
      return Optional.empty();
    }

    for (String param : query.split("&")) {
      String[] pair = param.split("=", 2);

      if (pair.length == 2 && paramName.equals(pair[0])) {
        return Optional.of(URLDecoder.decode(pair[1], StandardCharsets.UTF_8));
      }
    }

    return Optional.empty();
  }
}
