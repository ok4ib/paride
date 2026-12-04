package com.ok4ib.paride.model.entry;

import java.time.Instant;
import java.util.Objects;

import com.ok4ib.paride.fingerprint.EntryFingerprint;
import com.ok4ib.paride.model.subscription.SubscriptionId;

public record NewWebEntry(
        SubscriptionId subscriptionId,
        Instant fetchedAt,
        EntryData data,
        EntryFingerprint fingerprint
) implements WebEntry {
    public NewWebEntry {
        Objects.requireNonNull(subscriptionId, "subscriptionId cannot be null");
        Objects.requireNonNull(fetchedAt, "fetchedAt cannot be null");
        Objects.requireNonNull(data, "data cannot be null");
        Objects.requireNonNull(fingerprint, "fingerprint cannot be null");
    }
}