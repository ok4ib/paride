
package com.ok4ib.paride.service;

import java.util.List;
import java.util.Objects;

import com.ok4ib.paride.mapper.FeedMappingService;
import com.ok4ib.paride.mapper.model.MappedFeed;
import com.ok4ib.paride.model.PullAttempt;
import com.ok4ib.paride.model.entry.EntryData;
import com.ok4ib.paride.model.entry.NewWebEntryFactory;
import com.ok4ib.paride.model.subscription.RefreshResult;
import com.ok4ib.paride.model.subscription.SavedSubscription;
import com.ok4ib.paride.normalizer.FeedEntryNormalizer;

public class SubscriptionRefreshService {

    private final PullService pullService;
    private final FeedMappingService feedMappingService;
    private final FeedEntryNormalizer feedEntryNormalizer;
    private final NewWebEntryFactory newWebEntryFactory;

    public SubscriptionRefreshService(
            PullService pullService,
            FeedMappingService feedMappingService,
            FeedEntryNormalizer feedEntryNormalizer,
            NewWebEntryFactory newWebEntryFactory) {

        this.pullService = Objects.requireNonNull(pullService);
        this.feedMappingService = Objects.requireNonNull(feedMappingService);
        this.feedEntryNormalizer = Objects.requireNonNull(feedEntryNormalizer);
        this.newWebEntryFactory = Objects.requireNonNull(newWebEntryFactory);
    }

    public RefreshResult refresh(SavedSubscription subscription) {
        Objects.requireNonNull(subscription, "subscription cannot be null");

        // Recupera il feed e ne esegue il parsing
        PullAttempt pullAttempt = pullService.pullSource(subscription);

        // Mapping
        MappedFeed mappedFeed = feedMappingService.map(
                pullAttempt.parsingAttempt().parsedXml()
        );

        // Normalizzazione
        List<EntryData> normalizedEntries =
                feedEntryNormalizer.normalizeAll(mappedFeed.entries());

        // Costruzione degli articoli con fingerprint
        var entries = newWebEntryFactory.createAll(
                new com.ok4ib.paride.model.subscription.SubscriptionId(
                        subscription.id()
                ),
                pullAttempt.fetchedAt(),
                normalizedEntries
        );

        // Risultato dell'aggiornamento
        return new RefreshResult(
                entries,
                pullAttempt.httpReport(),
                pullAttempt.parsingAttempt().parsingReport()
        );
    }
}
