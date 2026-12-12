package com.ok4ib.paride.model.entry;

import java.time.Instant;

import com.ok4ib.paride.model.subscription.SubscriptionId;

public sealed interface WebEntry permits NewWebEntry, StoredWebEntry {
  EntryData data();

  SubscriptionId subscriptionId();

  Instant fetchedAt();
}
