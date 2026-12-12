package com.ok4ib.paride.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import com.ok4ib.paride.mapper.FeedMappingService;
import com.ok4ib.paride.mapper.model.MappedFeed;
import com.ok4ib.paride.model.ParsingMethod;
import com.ok4ib.paride.model.PullAttempt;
import com.ok4ib.paride.model.WebSourceUri;
import com.ok4ib.paride.model.entry.EntryData;
import com.ok4ib.paride.model.entry.NewWebEntry;
import com.ok4ib.paride.model.entry.NewWebEntryFactory;
import com.ok4ib.paride.model.subscription.NewSubscription;
import com.ok4ib.paride.model.subscription.SavedSubscription;
import com.ok4ib.paride.model.subscription.SubscriptionId;
import com.ok4ib.paride.model.subscription.SubscriptionOptions;
import com.ok4ib.paride.normalizer.FeedEntryNormalizer;
import com.ok4ib.paride.persistence.ConnectionFactory;
import com.ok4ib.paride.persistence.PersistenceException;
import com.ok4ib.paride.persistence.dao.EntriesDao;
import com.ok4ib.paride.persistence.dao.PullAttemptsDao;
import com.ok4ib.paride.persistence.dao.SubscriptionsDao;
import com.ok4ib.paride.service.ValidationCache.PendingSubscription;

public class SubscriptionService {

	public record ValidationPreview(
	        String token,
	        PullAttempt pullAttempt,
	        MappedFeed mappedFeed
	) {}

	private final FeedMappingService feedMappingService;
	private final FeedEntryNormalizer feedEntryNormalizer;
	private final SubscriptionsDao subscriptionsDao;
	private final PullAttemptsDao pullAttemptsDao;
	private final EntriesDao entriesDao;
	private final ConnectionFactory connectionFactory;
	private final PullService pullService;
	private final ValidationCache validationCache;
	private final NewWebEntryFactory newWebEntryFactory;

	public SubscriptionService(
	        SubscriptionsDao subscriptionsDao,
	        PullAttemptsDao pullAttemptsDao,
	        EntriesDao entriesDao,
	        ConnectionFactory connectionFactory,
	        PullService pullService,
	        ValidationCache validationCache,
	        FeedMappingService feedMappingService,
	        FeedEntryNormalizer feedEntryNormalizer,
	        NewWebEntryFactory newWebEntryFactory) {
		this.subscriptionsDao = Objects.requireNonNull(subscriptionsDao);
		this.pullAttemptsDao = Objects.requireNonNull(pullAttemptsDao);
		this.entriesDao = Objects.requireNonNull(entriesDao);
		this.connectionFactory = Objects.requireNonNull(connectionFactory);
		this.pullService = Objects.requireNonNull(pullService);
		this.validationCache = Objects.requireNonNull(validationCache);
		this.feedMappingService = Objects.requireNonNull(feedMappingService);
		this.feedEntryNormalizer = Objects.requireNonNull(feedEntryNormalizer);
		this.newWebEntryFactory = Objects.requireNonNull(newWebEntryFactory);

	}

	// Restituisce la lista delle iscrizioni
	public List<SavedSubscription> getAllSubscriptions() {
		try (Connection conn = connectionFactory.getConnection()) {
			return subscriptionsDao.findAll(conn);
		} catch (SQLException e) {
			throw new PersistenceException("Failed to retrieve subscriptions", e);
		}
	}
	
	public Map<SubscriptionId, String> getSubscriptionTitles(
	        Collection<SubscriptionId> subscriptionIds
	) {
	    Objects.requireNonNull(
	            subscriptionIds,
	            "subscriptionIds cannot be null"
	    );

	    if (subscriptionIds.isEmpty()) {
	        return Map.of();
	    }

	    try (Connection conn = connectionFactory.getConnection()) {
	        return subscriptionsDao.findTitlesByIds(conn, subscriptionIds);
	    } catch (SQLException e) {
	        throw new PersistenceException(
	                "Failed to retrieve subscription titles",
	                e
	        );
	    }
	}

	public ValidationPreview previewSubscription(
	        WebSourceUri uri,
	        SubscriptionOptions subscriptionOptions) {

	    Objects.requireNonNull(uri, "uri must not be null");
	    subscriptionOptions = SubscriptionOptions.emptyIfNull(subscriptionOptions);

	    PullAttempt attempt = pullService.pullSource(uri);

	    MappedFeed mappedFeed = feedMappingService.map(
	        attempt.parsingAttempt().parsedXml()
	    );

	    String token = validationCache.put(
	        attempt,
	        mappedFeed,
	        subscriptionOptions
	    );

	    return new ValidationPreview(token, attempt, mappedFeed);
	}

	// Fase 2: consuma il token e salva la sottoscrizione senza rifare il pull HTTP
	public Optional<PullAttempt> confirmSubscription(String token, SubscriptionOptions subscriptionOptions) {
	    Objects.requireNonNull(token, "token must not be null");

	    Optional<PendingSubscription> cachedSubscription = validationCache.consume(token);
	    if (cachedSubscription.isEmpty()) {
	        return Optional.empty();
	    }

	    PendingSubscription pending = cachedSubscription.get();

	    PullAttempt attempt = pending.pullAttempt();
	    MappedFeed mappedFeed = pending.mappedFeed();

	    SubscriptionOptions explicit =
	        SubscriptionOptions.emptyIfNull(subscriptionOptions);

	    SubscriptionOptions cached =
	        SubscriptionOptions.emptyIfNull(pending.subscriptionOptions());

	    SubscriptionOptions effectiveOptions = mergeOptions(explicit, cached);

	    subscribe(attempt, mappedFeed, effectiveOptions);

	    return Optional.of(attempt);
	}

	public SavedSubscription subscribe(
	        PullAttempt pullAttempt,
	        SubscriptionOptions subscriptionOptions) {

	    Objects.requireNonNull(pullAttempt, "pullAttempt must not be null");

	    MappedFeed mappedFeed = feedMappingService.map(
	        pullAttempt.parsingAttempt().parsedXml()
	    );

	    return subscribe(pullAttempt, mappedFeed, subscriptionOptions);
	}
	
	private SavedSubscription subscribe(
	        PullAttempt pullAttempt,
	        MappedFeed mappedFeed,
	        SubscriptionOptions subscriptionOptions) {

	    Objects.requireNonNull(pullAttempt, "pullAttempt must not be null");
	    Objects.requireNonNull(mappedFeed, "mappedFeed must not be null");

	    SubscriptionOptions effectiveOptions =
	        SubscriptionOptions.emptyIfNull(subscriptionOptions);

	    NewSubscription subscription =
	        toNewSubscription(pullAttempt, mappedFeed, effectiveOptions);

	    try (Connection conn = connectionFactory.getConnection()) {
	        boolean previousAutoCommit = conn.getAutoCommit();
	        conn.setAutoCommit(false);

	        try {
	            SavedSubscription saved =
	                subscriptionsDao.saveSubscription(conn, subscription);

	            pullAttemptsDao.savePullAttempt(
	                conn,
	                new SubscriptionId(saved.id()),
	                pullAttempt
	            );

	            List<NewWebEntry> initialEntries = extractEntries(
	                new SubscriptionId(saved.id()),
	                pullAttempt.fetchedAt(),
	                mappedFeed
	            );

	            entriesDao.saveAll(conn, initialEntries);

	            conn.commit();
	            return saved;

	        } catch (Exception ex) {
	            try {
	                conn.rollback();
	            } catch (SQLException rollbackEx) {
	                ex.addSuppressed(rollbackEx);
	            }

	            if (ex instanceof SQLException sqlEx) {
	                throw new PersistenceException(
	                    "Failed to register the feed", sqlEx
	                );
	            }

	            throw ex;

	        } finally {
	            try {
	                conn.setAutoCommit(previousAutoCommit);
	            } catch (SQLException ignored) {}
	        }

	    } catch (SQLException e) {
	        throw new PersistenceException("Failed to register the feed", e);
	    }
	}

	
	private SubscriptionOptions mergeOptions(SubscriptionOptions primary, SubscriptionOptions fallback) {
	    String customTitle = toTrimmedString(primary.customTitle()) != null
	    		? toTrimmedString(primary.customTitle())
	    		: toTrimmedString(fallback.customTitle());

	    WebSourceUri customWebsite = primary.customWebsite() != null
	            ? primary.customWebsite()
	            : fallback.customWebsite();

	    return new SubscriptionOptions(customTitle, customWebsite);
	}

	private List<NewWebEntry> extractEntries(
	        SubscriptionId subscriptionId,
	        Instant fetchedAt,
	        MappedFeed mappedFeed) {

	    List<EntryData> normalizedEntries =
	            feedEntryNormalizer.normalizeAll(mappedFeed.entries());

	    return newWebEntryFactory.createAll(
	            subscriptionId,
	            fetchedAt,
	            normalizedEntries
	    );
	}
	
	private NewSubscription toNewSubscription(
	        PullAttempt attempt,
	        MappedFeed mappedFeed,
	        SubscriptionOptions options) {

	    ParsingMethod parsingMethod =
	        attempt.parsingAttempt().parsingReport().detectedMethod();

	    WebSourceUri sourceUri = attempt.httpReport().requestedUri();

	    String title = resolveTitle(mappedFeed, options);
	    WebSourceUri websiteUrl = resolveWebsiteUrl(mappedFeed, options);

	    return new NewSubscription(sourceUri, parsingMethod, title, websiteUrl);
	}

	private String resolveTitle(MappedFeed mappedFeed, SubscriptionOptions options) {
	    String fromOptions = toTrimmedString(options.customTitle());

	    if (fromOptions != null) {
	        return fromOptions;
	    }

	    return toTrimmedString(mappedFeed.title());
	}

	private WebSourceUri resolveWebsiteUrl(
	        MappedFeed mappedFeed,
	        SubscriptionOptions options) {

	    if (options.customWebsite() != null) {
	        return options.customWebsite();
	    }

	    return WebSourceUri.tryParse(mappedFeed.websiteUrl()).orElse(null);
	}

	private String toTrimmedString(Object value) {
	    if (value == null) {
	        return null;
	    }
	    String s = value.toString().trim();
	    return s.isEmpty() ? null : s;
	}
}