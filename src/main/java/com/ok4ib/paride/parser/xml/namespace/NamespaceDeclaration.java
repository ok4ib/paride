package com.ok4ib.paride.parser.xml.namespace;

import java.util.Objects;

/**
 * Represents an XML namespace declaration, associating a prefix with a namespace URI.
 *
 * <p>An empty prefix represents the default namespace, while an empty namespace URI represents a
 * namespace undeclaration.
 *
 * @param prefix the namespace prefix, or an empty string for the default namespace
 * @param uri the namespace URI, or an empty string for a namespace undeclaration
 * @throws NullPointerException if the namespace URI is null
 * @throws IllegalArgumentException if the namespace URI contains only whitespace
 */
public record NamespaceDeclaration(String prefix, String uri) {

  public NamespaceDeclaration {
    prefix = Objects.requireNonNullElse(prefix, "");
    Objects.requireNonNull(uri, "Namespace URI cannot be null");

    if (!uri.isEmpty() && uri.isBlank()) {
      throw new IllegalArgumentException("Namespace URI cannot contain only whitespace");
    }
  }
}
