package com.ok4ib.paride.application;

import java.net.InetAddress;

import com.ok4ib.paride.fetcher.HttpFetcher;
import com.ok4ib.paride.fingerprint.EntryFingerprintService;
import com.ok4ib.paride.mapper.FeedMappingService;
import com.ok4ib.paride.normalizer.FeedEntryNormalizer;
import com.ok4ib.paride.parser.XmlSourceParser;
import com.ok4ib.paride.persistence.ConnectionFactory;
import com.ok4ib.paride.persistence.DatabaseInitializer;
import com.ok4ib.paride.persistence.dao.EntriesDao;
import com.ok4ib.paride.persistence.dao.PullAttemptsDao;
import com.ok4ib.paride.persistence.dao.SubscriptionsDao;
import com.ok4ib.paride.service.EntriesService;
import com.ok4ib.paride.service.PullService;
import com.ok4ib.paride.service.SubscriptionService;
import com.ok4ib.paride.service.ValidationCache;
import com.ok4ib.paride.model.entry.NewWebEntryFactory;
import com.ok4ib.paride.webui.LocalHttpServer;
import com.ok4ib.paride.webui.LocaleResolver;
import com.ok4ib.paride.webui.WebRouter;

public final class Application {

    private Application() {
    }

    public static void main(String[] args) {
        try {
            ConnectionFactory connectionFactory = new ConnectionFactory();
            DatabaseInitializer.createSchemaIfNeeded(connectionFactory);

            SubscriptionsDao subscriptionsDao = new SubscriptionsDao();
            PullAttemptsDao pullAttemptsDao = new PullAttemptsDao();
            EntriesDao entriesDao = new EntriesDao();

            HttpFetcher httpFetcher = new HttpFetcher();
            XmlSourceParser webSourceParser = new XmlSourceParser();
            PullService pullService = new PullService(httpFetcher, webSourceParser);

            FeedMappingService feedMappingService = new FeedMappingService();
            FeedEntryNormalizer feedEntryNormalizer = new FeedEntryNormalizer();

            EntryFingerprintService fingerprintService = new EntryFingerprintService();
            LocaleResolver localeResolver = new LocaleResolver();
            NewWebEntryFactory newWebEntryFactory =
                    new NewWebEntryFactory(fingerprintService);

            ValidationCache validationCache = new ValidationCache();

            SubscriptionService subscriptionService = new SubscriptionService(
                    subscriptionsDao,
                    pullAttemptsDao,
                    entriesDao,
                    connectionFactory,
                    pullService,
                    validationCache,
                    feedMappingService,
                    feedEntryNormalizer,
                    newWebEntryFactory
            );

            EntriesService entriesService =
                    new EntriesService(connectionFactory, entriesDao);

            LocalHttpServer server = new LocalHttpServer(InetAddress.getLoopbackAddress(), 0);
            new WebRouter(server, subscriptionService, entriesService, localeResolver);

            server.start();

			System.out.println("Web UI active on http://127.0.0.1:" + server.getPort() + "/");

        } catch (Exception e) {
            System.err.println("Critical Error during Paride startup:");
            e.printStackTrace();
            System.exit(1);
        }
    }
}