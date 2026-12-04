package com.ok4ib.paride.model.entry;

import java.time.Instant;
import java.util.Objects;

import com.ok4ib.paride.model.subscription.SubscriptionId;

public record StoredWebEntry(
		EntryId entryId,
		SubscriptionId subscriptionId,
		ReadStatus readStatus,
		Instant fetchedAt,
		EntryData data
) implements WebEntry {
	public StoredWebEntry {
        Objects.requireNonNull(entryId, "entryId cannot be null");
        Objects.requireNonNull(readStatus, "readStatus cannot be null");
        Objects.requireNonNull(subscriptionId, "subscriptionId cannot be null");
        Objects.requireNonNull(fetchedAt, "fetchedAt cannot be null");
        Objects.requireNonNull(data, "data cannot be null");
    }
	
	@Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }

        if (!(obj instanceof StoredWebEntry other)) {
            return false;
        }

        return entryId.equals(other.entryId);
    }

    @Override
    public int hashCode() {
        return entryId.hashCode();
    }
}
