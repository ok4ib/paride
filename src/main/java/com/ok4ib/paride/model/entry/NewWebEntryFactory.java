package com.ok4ib.paride.model.entry;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

import com.ok4ib.paride.fingerprint.EntryFingerprintService;
import com.ok4ib.paride.model.subscription.SubscriptionId;

public class NewWebEntryFactory {

    private final EntryFingerprintService fingerprintService;

    public NewWebEntryFactory(EntryFingerprintService fingerprintService) {
        this.fingerprintService = Objects.requireNonNull(
                fingerprintService,
                "fingerprintService cannot be null"
        );
    }

    public List<NewWebEntry> createAll(
            SubscriptionId subscriptionId,
            Instant fetchedAt,
            List<EntryData> entries) {

        return entries.stream()
                .map(entry -> create(subscriptionId, fetchedAt, entry))
                .toList();
    }

    public NewWebEntry create(
            SubscriptionId subscriptionId,
            Instant fetchedAt,
            EntryData entry) {

        var fingerprint = fingerprintService.calculate(entry);

        return new NewWebEntry(
                subscriptionId,
                fetchedAt,
                entry,
                fingerprint
        );
    }
}