package com.ok4ib.paride.model.parsing;

public record NamespaceDeclaration(String prefix, String uri) {

    public NamespaceDeclaration {
        if (prefix == null) {
            prefix = "";
        }

        if (uri == null || uri.isBlank()) {
            throw new IllegalArgumentException("Namespace URI cannot be null or blank");
        }
    }
}