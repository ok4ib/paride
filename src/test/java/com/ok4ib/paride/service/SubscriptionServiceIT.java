
package com.ok4ib.paride.service;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.net.http.HttpHeaders;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.ok4ib.paride.fetcher.HttpFetcher;
import com.ok4ib.paride.fingerprint.EntryFingerprintService;
import com.ok4ib.paride.mapper.FeedMappingService;
import com.ok4ib.paride.model.PullAttempt;
import com.ok4ib.paride.model.WebSourceUri;
import com.ok4ib.paride.model.http.HttpReport;
import com.ok4ib.paride.model.entry.NewWebEntryFactory;
import com.ok4ib.paride.model.subscription.SavedSubscription;
import com.ok4ib.paride.model.subscription.SubscriptionOptions;
import com.ok4ib.paride.normalizer.FeedEntryNormalizer;
import com.ok4ib.paride.parser.XmlSourceParser;
import com.ok4ib.paride.persistence.ConnectionFactory;
import com.ok4ib.paride.persistence.DatabaseInitializer;
import com.ok4ib.paride.persistence.dao.EntriesDao;
import com.ok4ib.paride.persistence.dao.PullAttemptsDao;
import com.ok4ib.paride.persistence.dao.SubscriptionsDao;

class SubscriptionServiceIT {

    private static final String FEED_XML = """
        <?xml version="1.0" encoding="UTF-8"?>
        <rss version="2.0">
            <channel>
                <title>Example Feed</title>
                <link>https://example.com/</link>
                <description>Example description</description>
            </channel>
        </rss>
        """;

    private static final WebSourceUri SOURCE_URI =
        WebSourceUri.parse("https://example.com/feed.xml");

    private static final WebSourceUri WEBSITE_URI =
        WebSourceUri.parse("https://example.com/");

    @TempDir
    Path tempDir;

    private SubscriptionService service;

    @BeforeEach
    void setUp() {
        ConnectionFactory connectionFactory =
            new ConnectionFactory(tempDir.resolve("test.db"));

        DatabaseInitializer.createSchemaIfNeeded(connectionFactory);

        service = new SubscriptionService(
            new SubscriptionsDao(),
            new PullAttemptsDao(),
            new EntriesDao(),
            connectionFactory,
            new PullService(new HttpFetcher(), new XmlSourceParser()),
            new ValidationCache(),
            new FeedMappingService(),
            new FeedEntryNormalizer(),
            new NewWebEntryFactory(new EntryFingerprintService())
        );
    }

    @Test
    void shouldPersistWebsiteUrl() throws Exception {
        SavedSubscription saved = subscribeFeed();

        SavedSubscription persisted = findSubscription(saved.id());

        assertEquals(WEBSITE_URI, persisted.websiteUrl());
    }

    @Test
    void shouldPersistSubscriptionTitle() throws Exception {
        SavedSubscription saved = subscribeFeed();

        SavedSubscription persisted = findSubscription(saved.id());

        assertEquals("Example Feed", persisted.title());
    }

    @Test
    void shouldPersistSubscriptionSourceUri() throws Exception {
        SavedSubscription saved = subscribeFeed();

        SavedSubscription persisted = findSubscription(saved.id());

        assertEquals(SOURCE_URI, persisted.sourceUri());
    }

    private SavedSubscription subscribeFeed() throws Exception {
        var parsingAttempt = new XmlSourceParser().parse(
            new ByteArrayInputStream(
                FEED_XML.getBytes(StandardCharsets.UTF_8)
            )
        );

        HttpReport httpReport = new HttpReport(
            SOURCE_URI,
            200,
            null,
            HttpHeaders.of(Map.of(), SubscriptionServiceIT::acceptAllHeaders),
            Duration.ZERO
        );

        PullAttempt pullAttempt = new PullAttempt(
            httpReport,
            parsingAttempt,
            Instant.now()
        );

        return service.subscribe(
            pullAttempt,
            new SubscriptionOptions(null, null)
        );
    }

    private SavedSubscription findSubscription(long id) {
        return service.getAllSubscriptions()
            .stream()
            .filter(subscription -> subscription.id() == id)
            .findFirst()
            .orElseThrow();
    }
    
    private static boolean acceptAllHeaders(String name, String value) {
        return true;
    }
}
