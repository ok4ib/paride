package com.ok4ib.paride.fingerprint;

import java.util.Objects;

public record EntryFingerprint(String value) {

    public EntryFingerprint {
        Objects.requireNonNull(value, "value cannot be null");

        if (!value.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException(
                "Fingerprint must be a 64-character SHA-256 hex string"
            );
        }
    }
}