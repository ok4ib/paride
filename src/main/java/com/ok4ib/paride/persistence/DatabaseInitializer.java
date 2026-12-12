package com.ok4ib.paride.persistence;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

public final class DatabaseInitializer {

  private DatabaseInitializer() {}

  public static void createSchemaIfNeeded(ConnectionFactory connectionFactory) {
    Objects.requireNonNull(connectionFactory, "connectionFactory cannot be null");
    try (Connection connection = connectionFactory.getConnection()) {
      createSchemaIfNeeded(connection);
    } catch (SQLException e) {
      throw new PersistenceException("Cannot initialize database schema", e);
    }
  }

  public static void createSchemaIfNeeded(Connection connection) throws SQLException {
    Objects.requireNonNull(connection, "connection cannot be null");

    final String createSubscriptionsTableSql =
        """
        CREATE TABLE IF NOT EXISTS subscriptions (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            source_uri TEXT NOT NULL UNIQUE,
            parsing_method TEXT CHECK(parsing_method IN ('ATOM', 'RSS', 'XPATH', 'UNKNOWN')),
            title TEXT,
            website_url TEXT,
            last_fetch_attempt_at TEXT
        );
        """;

    final String createEntriesTableSql =
        """
        				CREATE TABLE IF NOT EXISTS entries (
            id INTEGER PRIMARY KEY AUTOINCREMENT,

            subscription_id INTEGER NOT NULL,

            title TEXT,
            link TEXT,
            summary TEXT,
            content TEXT,
            content_src TEXT,

            published_at TEXT,
            fetched_at TEXT NOT NULL,

            is_read INTEGER NOT NULL DEFAULT 0
                CHECK (is_read IN (0, 1)),

            CHECK (
                title IS NOT NULL
                OR link IS NOT NULL
                OR summary IS NOT NULL
                OR content IS NOT NULL
            ),

            FOREIGN KEY (subscription_id)
                REFERENCES subscriptions(id)
                ON DELETE CASCADE
        );
        """;

    final String createPullAttemptsTableSql =
        """
        CREATE TABLE IF NOT EXISTS pull_attempts (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            subscription_id INTEGER,
            attempted_at TEXT,
            status_code INTEGER,
            elapsed_ms INTEGER NOT NULL,
            requested_uri TEXT NOT NULL,
            final_uri TEXT,
            etag TEXT,
            last_modified TEXT,
            cache_control TEXT,
            expires TEXT,
            retry_after TEXT,
            parsing_format TEXT CHECK(parsing_format IN ('ATOM', 'RSS', 'XPATH', 'UNKNOWN')),
            entry_count INTEGER DEFAULT 0,
            incomplete_document INTEGER DEFAULT 0,
            FOREIGN KEY (subscription_id) REFERENCES subscriptions(id) ON DELETE CASCADE
        );
        """;

    final String createIndexesSql =
        """
        				CREATE INDEX IF NOT EXISTS idx_pull_attempts_subscription
        				    ON pull_attempts(subscription_id, id DESC);
        				CREATE INDEX IF NOT EXISTS idx_entries_subscription
        ON entries(subscription_id, id DESC);
        CREATE INDEX IF NOT EXISTS idx_entries_unread
        ON entries(is_read, published_at DESC, id DESC);
        """;

    try (Statement statement = connection.createStatement()) {
      statement.execute("PRAGMA journal_mode = WAL;");
      statement.execute(createSubscriptionsTableSql);
      statement.execute(createPullAttemptsTableSql);
      statement.execute(createEntriesTableSql);
      statement.execute(createIndexesSql);
    }
  }
}
