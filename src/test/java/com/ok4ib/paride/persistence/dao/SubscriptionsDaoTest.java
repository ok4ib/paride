package com.ok4ib.paride.persistence.dao;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.sql.Connection;
import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.ok4ib.paride.model.ParsingMethod;
import com.ok4ib.paride.model.WebSourceUri;
import com.ok4ib.paride.model.subscription.NewSubscription;
import com.ok4ib.paride.model.subscription.SavedSubscription;
import com.ok4ib.paride.persistence.ConnectionFactory;
import com.ok4ib.paride.persistence.DatabaseInitializer;
import com.ok4ib.paride.persistence.PersistenceException;

class SubscriptionsDaoTest {

    @TempDir
    Path tempDir;

    private ConnectionFactory connectionFactory;
    private SubscriptionsDao dao;

    @BeforeEach
    void setUp() {
        connectionFactory = new ConnectionFactory(tempDir.resolve("test.db"));
        DatabaseInitializer.createSchemaIfNeeded(connectionFactory);
        dao = new SubscriptionsDao();
    }
    
    @Test
    void saveSubscription_shouldPersistSubscription() {
        NewSubscription newSubscription = new NewSubscription(
                WebSourceUri.parse("https://example.com/feed.xml"),
                ParsingMethod.RSS,
                "Example feed",
                WebSourceUri.parse("https://example.com")
        );

        try (Connection connection = connectionFactory.getConnection()) {
            SavedSubscription saved = dao.saveSubscription(connection, newSubscription);

            assertTrue(saved.id() > 0);
            assertEquals(newSubscription.sourceUri(), saved.sourceUri());
            assertEquals(newSubscription.parsingMethod(), saved.parsingMethod());
            assertEquals(newSubscription.title(), saved.title());
            assertEquals(newSubscription.websiteUrl(), saved.websiteUrl());
            assertNull(saved.lastFetchAttemptAt());

            var found = dao.findByUri(connection, newSubscription.sourceUri());

            assertTrue(found.isPresent());
            assertEquals(saved, found.get());
        } catch (java.sql.SQLException e) {
            fail("Unexpected database error", e);
        }
    }
    
    @Test
    void saveSubscription_shouldAllowNullOptionalFields() {
        NewSubscription newSubscription = new NewSubscription(
                WebSourceUri.parse("https://example.com/feed.xml"),
                ParsingMethod.UNKNOWN,
                null,
                null
        );

        try (Connection connection = connectionFactory.getConnection()) {
            SavedSubscription saved = dao.saveSubscription(connection, newSubscription);

            assertTrue(saved.id() > 0);
            assertNull(saved.title());
            assertNull(saved.websiteUrl());
            assertNull(saved.lastFetchAttemptAt());

            var found = dao.findByUri(connection, newSubscription.sourceUri());

            assertTrue(found.isPresent());
            assertNull(found.get().title());
            assertNull(found.get().websiteUrl());
        } catch (java.sql.SQLException e) {
            fail("Unexpected database error", e);
        }
    }
    
    @Test
    void saveSubscription_shouldRejectDuplicateSourceUri() {
        NewSubscription first = new NewSubscription(
                WebSourceUri.parse("https://example.com/feed.xml"),
                ParsingMethod.RSS,
                "First feed",
                null
        );

        NewSubscription duplicate = new NewSubscription(
                WebSourceUri.parse("https://example.com/feed.xml"),
                ParsingMethod.ATOM,
                "Second feed",
                null
        );

        try (Connection connection = connectionFactory.getConnection()) {
            dao.saveSubscription(connection, first);

            assertThrows(
                    PersistenceException.class,
                    () -> dao.saveSubscription(connection, duplicate)
            );
        } catch (java.sql.SQLException e) {
            fail("Unexpected database error", e);
        }
    }
    
    @Test
    void updateLastFetchAttemptAt_shouldPersistTimestamp() {
        NewSubscription newSubscription = new NewSubscription(
                WebSourceUri.parse("https://example.com/feed.xml"),
                ParsingMethod.RSS,
                "Example feed",
                null
        );

        Instant timestamp = Instant.parse("2026-12-11T09:30:00Z");

        try (Connection connection = connectionFactory.getConnection()) {
            SavedSubscription saved = dao.saveSubscription(connection, newSubscription);

            dao.updateLastFetchAttemptAt(connection, saved.id(), timestamp);

            var found = dao.findByUri(connection, newSubscription.sourceUri());

            assertTrue(found.isPresent());
            assertEquals(timestamp, found.get().lastFetchAttemptAt());
        } catch (java.sql.SQLException e) {
            fail("Unexpected database error", e);
        }
    }
    
    @Test
    void updateLastFetchAttemptAt_shouldThrowWhenSubscriptionDoesNotExist() {
        Instant timestamp = Instant.parse("2026-12-11T09:30:00Z");

        try (Connection connection = connectionFactory.getConnection()) {
            assertThrows(
                    PersistenceException.class,
                    () -> dao.updateLastFetchAttemptAt(connection, 999L, timestamp)
            );
        } catch (java.sql.SQLException e) {
            fail("Unexpected database error", e);
        }
    }
    
    @Test
    void updateLastFetchAttemptAt_shouldRejectNonPositiveId() {
        Instant timestamp = Instant.parse("2026-12-11T09:30:00Z");

        try (Connection connection = connectionFactory.getConnection()) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> dao.updateLastFetchAttemptAt(connection, 0L, timestamp)
            );

            assertThrows(
                    IllegalArgumentException.class,
                    () -> dao.updateLastFetchAttemptAt(connection, -1L, timestamp)
            );
        } catch (java.sql.SQLException e) {
            fail("Unexpected database error", e);
        }
    }
    
    @Test
    void updateLastFetchAttemptAt_shouldRejectNullTimestamp() {
        try (Connection connection = connectionFactory.getConnection()) {
            assertThrows(
                    NullPointerException.class,
                    () -> dao.updateLastFetchAttemptAt(connection, 1L, null)
            );
        } catch (java.sql.SQLException e) {
            fail("Unexpected database error", e);
        }
    }
    
    @Test
    void findAll_shouldReturnEmptyListWhenDatabaseIsEmpty() {
        try (Connection connection = connectionFactory.getConnection()) {
            var subscriptions = dao.findAll(connection);

            assertNotNull(subscriptions);
            assertTrue(subscriptions.isEmpty());
        } catch (java.sql.SQLException e) {
            fail("Unexpected database error", e);
        }
    }
    
    @Test
    void findAll_shouldReturnAllSubscriptions() {
        NewSubscription first = new NewSubscription(
                WebSourceUri.parse("https://example.com/feed.xml"),
                ParsingMethod.RSS,
                "Example",
                WebSourceUri.parse("https://example.com")
        );

        NewSubscription second = new NewSubscription(
                WebSourceUri.parse("https://example.org/atom.xml"),
                ParsingMethod.ATOM,
                "Example Org",
                null
        );

        Instant timestamp = Instant.parse("2026-12-11T09:30:00Z");

        try (Connection connection = connectionFactory.getConnection()) {
            SavedSubscription savedFirst = dao.saveSubscription(connection, first);
            SavedSubscription savedSecond = dao.saveSubscription(connection, second);

            dao.updateLastFetchAttemptAt(connection, savedFirst.id(), timestamp);

            var subscriptions = dao.findAll(connection);

            assertEquals(2, subscriptions.size());

            assertEquals(savedFirst.id(), subscriptions.get(0).id());
            assertEquals(timestamp, subscriptions.get(0).lastFetchAttemptAt());

            assertEquals(savedSecond.id(), subscriptions.get(1).id());
            assertNull(subscriptions.get(1).lastFetchAttemptAt());

        } catch (java.sql.SQLException e) {
            fail("Unexpected database error", e);
        }
    }
    
    @Test
    void findByUri_shouldReturnEmptyWhenSubscriptionDoesNotExist() {
        WebSourceUri sourceUri = WebSourceUri.parse("https://example.com/unknown.xml");

        try (Connection connection = connectionFactory.getConnection()) {
            var result = dao.findByUri(connection, sourceUri);

            assertTrue(result.isEmpty());
        } catch (java.sql.SQLException e) {
            fail("Unexpected database error", e);
        }
    }
    
    @Test
    void deleteById_shouldDeleteExistingSubscription() {
        NewSubscription newSubscription = new NewSubscription(
                WebSourceUri.parse("https://example.com/feed.xml"),
                ParsingMethod.RSS,
                "Example feed",
                null
        );

        try (Connection connection = connectionFactory.getConnection()) {
            SavedSubscription saved = dao.saveSubscription(connection, newSubscription);

            boolean deleted = dao.deleteById(connection, saved.id());

            assertTrue(deleted);
            assertTrue(dao.findAll(connection).isEmpty());
        } catch (java.sql.SQLException e) {
            fail("Unexpected database error", e);
        }
    }
    
    @Test
    void deleteById_shouldReturnFalseWhenSubscriptionDoesNotExist() {
        try (Connection connection = connectionFactory.getConnection()) {
            boolean deleted = dao.deleteById(connection, 999L);

            assertFalse(deleted);
        } catch (java.sql.SQLException e) {
            fail("Unexpected database error", e);
        }
    }
    
    @Test
    void deleteById_shouldRejectNonPositiveId() {
        try (Connection connection = connectionFactory.getConnection()) {
            assertThrows(
                    IllegalArgumentException.class,
                    () -> dao.deleteById(connection, 0L)
            );

            assertThrows(
                    IllegalArgumentException.class,
                    () -> dao.deleteById(connection, -1L)
            );
        } catch (java.sql.SQLException e) {
            fail("Unexpected database error", e);
        }
    }
    
    @Test
    void findAll_shouldThrowWhenTimestampIsInvalid() {
        NewSubscription newSubscription = new NewSubscription(
                WebSourceUri.parse("https://example.com/feed.xml"),
                ParsingMethod.RSS,
                "Example feed",
                null
        );

        try (Connection connection = connectionFactory.getConnection()) {
            SavedSubscription saved = dao.saveSubscription(connection, newSubscription);

            try (var statement = connection.prepareStatement("""
                    UPDATE subscriptions
                    SET last_fetch_attempt_at = ?
                    WHERE id = ?
                    """)) {
                statement.setString(1, "not-a-valid-timestamp");
                statement.setLong(2, saved.id());
                statement.executeUpdate();
            }

            assertThrows(
                    PersistenceException.class,
                    () -> dao.findAll(connection)
            );
        } catch (java.sql.SQLException e) {
            fail("Unexpected database error", e);
        }
    }
    
    @Test
    void findByUri_shouldReturnSubscriptionWhenItExists() {
        NewSubscription newSubscription = new NewSubscription(
                WebSourceUri.parse("https://example.com/feed.xml"),
                ParsingMethod.RSS,
                "Example feed",
                WebSourceUri.parse("https://example.com")
        );

        Instant timestamp = Instant.parse("2026-12-11T09:30:00Z");

        try (Connection connection = connectionFactory.getConnection()) {
            SavedSubscription saved = dao.saveSubscription(connection, newSubscription);
            dao.updateLastFetchAttemptAt(connection, saved.id(), timestamp);

            var result = dao.findByUri(connection, newSubscription.sourceUri());

            assertTrue(result.isPresent());
            assertEquals(saved.id(), result.get().id());
            assertEquals(newSubscription.sourceUri(), result.get().sourceUri());
            assertEquals(newSubscription.title(), result.get().title());
            assertEquals(newSubscription.websiteUrl(), result.get().websiteUrl());
            assertEquals(timestamp, result.get().lastFetchAttemptAt());
        } catch (java.sql.SQLException e) {
            fail("Unexpected database error", e);
        }
    }
    
    @Test
    void saveSubscription_shouldRejectNullConnection() {
        NewSubscription subscription = new NewSubscription(
                WebSourceUri.parse("https://example.com/feed.xml"),
                ParsingMethod.RSS,
                "Example feed",
                null
        );

        assertThrows(
                NullPointerException.class,
                () -> dao.saveSubscription(null, subscription)
        );
    }
    
    @Test
    void saveSubscription_shouldRejectNullSubscription() {
        try (Connection connection = connectionFactory.getConnection()) {
            assertThrows(
                    NullPointerException.class,
                    () -> dao.saveSubscription(connection, null)
            );
        } catch (java.sql.SQLException e) {
            fail("Unexpected database error", e);
        }
    }
    
    @Test
    void updateLastFetchAttemptAt_shouldRejectNullConnection() {
        Instant timestamp = Instant.parse("2026-12-11T09:30:00Z");

        assertThrows(
                NullPointerException.class,
                () -> dao.updateLastFetchAttemptAt(null, 1L, timestamp)
        );
    }
    
    @Test
    void findAll_shouldRejectNullConnection() {
        assertThrows(
                NullPointerException.class,
                () -> dao.findAll(null)
        );
    }
    
    @Test
    void findByUri_shouldRejectNullConnection() {
        WebSourceUri sourceUri = WebSourceUri.parse("https://example.com/feed.xml");

        assertThrows(
                NullPointerException.class,
                () -> dao.findByUri(null, sourceUri)
        );
    }
    
    @Test
    void findByUri_shouldRejectNullSourceUri() {
        try (Connection connection = connectionFactory.getConnection()) {
            assertThrows(
                    NullPointerException.class,
                    () -> dao.findByUri(connection, null)
            );
        } catch (java.sql.SQLException e) {
            fail("Unexpected database error", e);
        }
    }
    
    @Test
    void deleteById_shouldRejectNullConnection() {
        assertThrows(
                NullPointerException.class,
                () -> dao.deleteById(null, 1L)
        );
    }
}