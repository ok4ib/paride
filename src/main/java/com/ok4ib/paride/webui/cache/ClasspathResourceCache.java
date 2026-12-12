package com.ok4ib.paride.webui.cache;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

public final class ClasspathResourceCache {

  private static final Map<String, byte[]> CACHE = new ConcurrentHashMap<>();

  private ClasspathResourceCache() {}

  public static byte[] getBytes(String resourcePath) {
    String normalizedPath = validateAndNormalizePath(resourcePath);
    return CACHE.computeIfAbsent(normalizedPath, ClasspathResourceCache::readBytesFromClasspath);
  }

  public static String getString(String resourcePath) {
    return new String(getBytes(resourcePath), StandardCharsets.UTF_8);
  }

  static void clear() {
    CACHE.clear();
  }

  private static String validateAndNormalizePath(String resourcePath) {
    Objects.requireNonNull(resourcePath, "resourcePath cannot be null");
    String trimmed = resourcePath.trim();
    if (trimmed.isEmpty() || trimmed.contains("..") || trimmed.contains("\\")) {
      throw new IllegalArgumentException("Invalid resource path: " + resourcePath);
    }
    return trimmed.startsWith("/") ? trimmed : "/" + trimmed;
  }

  private static byte[] readBytesFromClasspath(String path) {
    try (InputStream inputStream = ClasspathResourceCache.class.getResourceAsStream(path)) {
      if (inputStream == null) {
        throw new IllegalStateException("Resource not found on classpath: " + path);
      }
      return inputStream.readAllBytes();
    } catch (IOException e) {
      throw new UncheckedIOException("Failed to load resource: " + path, e);
    }
  }
}
