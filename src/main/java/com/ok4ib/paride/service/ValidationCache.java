package com.ok4ib.paride.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import com.ok4ib.paride.mapper.model.MappedFeed;
import com.ok4ib.paride.model.PullAttempt;
import com.ok4ib.paride.model.subscription.SubscriptionOptions;

public final class ValidationCache {

	public record PendingSubscription(
	        SubscriptionOptions subscriptionOptions,
	        PullAttempt pullAttempt,
	        MappedFeed mappedFeed,
	        Instant expiresAt
	) {
	    public PendingSubscription {
	        subscriptionOptions = SubscriptionOptions.emptyIfNull(subscriptionOptions);
	        Objects.requireNonNull(pullAttempt, "pullAttempt must not be null");
	        Objects.requireNonNull(mappedFeed, "mappedFeed must not be null");
	        Objects.requireNonNull(expiresAt, "expiresAt must not be null");
	    }

	    public boolean isExpired() {
	        return Instant.now().isAfter(expiresAt);
	    }
	}

    private static final Duration DEFAULT_TTL = Duration.ofMinutes(5);
    private static final int MAX_ENTRIES = 256;

    private final Map<String, PendingSubscription> entries = Collections.synchronizedMap(
            new LinkedHashMap<>(16, 0.75f, false) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, PendingSubscription> eldest) {
                    return size() > MAX_ENTRIES;
                }
            }
    );

    public String put(
            PullAttempt pullAttempt,
            MappedFeed mappedFeed,
            SubscriptionOptions subscriptionOptions) {

        Objects.requireNonNull(pullAttempt, "pullAttempt must not be null");
        Objects.requireNonNull(mappedFeed, "mappedFeed must not be null");

        subscriptionOptions = SubscriptionOptions.emptyIfNull(subscriptionOptions);

        String token = UUID.randomUUID().toString();

        entries.put(token, new PendingSubscription(
                subscriptionOptions,
                pullAttempt,
                mappedFeed,
                Instant.now().plus(DEFAULT_TTL)
        ));

        evictExpired();
        return token;
    }

    public Optional<PendingSubscription> consume(String token) {
        if (token == null || token.isBlank()) {
            return Optional.empty();
        }
        PendingSubscription item = entries.remove(token.trim());
        if (item == null || item.isExpired()) {
            return Optional.empty();
        }
        return Optional.of(item);
    }

    private void evictExpired() {
        synchronized (entries) {
            entries.entrySet().removeIf(entry -> entry.getValue().isExpired());
        }
    }
}