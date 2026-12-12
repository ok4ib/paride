package com.ok4ib.paride.model.subscription;

import java.time.Instant;
import java.util.Objects;

import com.ok4ib.paride.model.ParsingMethod;
import com.ok4ib.paride.model.WebSourceUri;

public record SavedSubscription(
    long id,
    WebSourceUri sourceUri,
    ParsingMethod parsingMethod,
    String title,
    WebSourceUri websiteUrl,
    Instant lastFetchAttemptAt) {
  public SavedSubscription {
    if (id <= 0) throw new IllegalArgumentException("id must be positive");

    Objects.requireNonNull(sourceUri, "sourceUri cannot be null");
    Objects.requireNonNull(parsingMethod, "parsingMethod cannot be null");
  }
}
