package com.ok4ib.paride.persistence.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.ok4ib.paride.model.ParsingMethod;
import com.ok4ib.paride.model.WebSourceUri;
import com.ok4ib.paride.model.subscription.NewSubscription;
import com.ok4ib.paride.model.subscription.SavedSubscription;
import com.ok4ib.paride.persistence.PersistenceException;

public final class SubscriptionsDao {

    public SavedSubscription saveSubscription(Connection connection, NewSubscription newSubscription) {
        Objects.requireNonNull(connection, "connection cannot be null");
        Objects.requireNonNull(newSubscription, "newSubscription cannot be null");

        final String sql = """
            INSERT INTO subscriptions (source_uri, parsing_method, title, website_url)
            VALUES (?, ?, ?, ?)
            """;

        try (PreparedStatement statement = connection.prepareStatement(
                 sql, Statement.RETURN_GENERATED_KEYS
             )) {

            String title = normalizeNullableString(newSubscription.title());
            WebSourceUri websiteUrl = newSubscription.websiteUrl();

            statement.setString(1, newSubscription.sourceUri().toString());
            statement.setString(2, newSubscription.parsingMethod().name());
            statement.setString(3, title);
            statement.setString(4, websiteUrl != null ? websiteUrl.toString() : null);
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    return new NewSubscription(
                            newSubscription.sourceUri(),
                            newSubscription.parsingMethod(),
                            title,
                            websiteUrl
                    ).toSaved(keys.getLong(1));
                }

                throw new PersistenceException(
                        "Failed to retrieve generated ID for subscription: " + newSubscription.sourceUri()
                    );
            }
        } catch (SQLException e) {
            if (e.getMessage() != null && e.getMessage().contains("SQLITE_CONSTRAINT")) {
                throw new PersistenceException(
                        "A subscription with URI already exists: " + newSubscription.sourceUri(),
                        e
                    );
            }
            throw new PersistenceException(
                "Failed to save subscription into database for URI: " + newSubscription.sourceUri(),
                e
            );
        }
    }

    public List<SavedSubscription> findAll(Connection connection) {
        Objects.requireNonNull(connection, "connection cannot be null");

        final String sql = """
            SELECT id, source_uri, parsing_method, title, website_url
            FROM subscriptions
            ORDER BY id
            """;

        List<SavedSubscription> subscriptions = new ArrayList<>();

        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                String title = normalizeNullableString(resultSet.getString("title"));
                WebSourceUri websiteUrl = parseNullableUri(resultSet.getString("website_url"));
                String rawMethod = normalizeNullableString(resultSet.getString("parsing_method"));
                ParsingMethod method = rawMethod != null ? ParsingMethod.valueOf(rawMethod) : ParsingMethod.UNKNOWN;

                subscriptions.add(new SavedSubscription(
                        resultSet.getLong("id"),
                        WebSourceUri.parse(resultSet.getString("source_uri")),
                        method,
                        title,
                        websiteUrl,
                        null));
            }
        } catch (SQLException e) {
            throw new PersistenceException("Failed to retrieve all subscriptions from database", e);
        }

        return subscriptions;
    }
    
    public Optional<SavedSubscription> findByUri(Connection connection, WebSourceUri sourceUri) {
        Objects.requireNonNull(connection, "connection cannot be null");
        Objects.requireNonNull(sourceUri, "sourceUri cannot be null");

        final String sql = """
            SELECT id, source_uri, parsing_method, title, website_url
            FROM subscriptions
            WHERE source_uri = ?
            """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, sourceUri.toString());

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapSubscription(resultSet));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new PersistenceException(
                    "Failed to find subscription by URI: " + sourceUri,
                    e
            );
        }
    }

    public boolean deleteById(Connection connection, long id) {
        Objects.requireNonNull(connection, "connection cannot be null");
        if (id <= 0) {
            throw new IllegalArgumentException("id must be positive: " + id);
        }

        final String sql = """
            DELETE FROM subscriptions
            WHERE id = ?
            """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new PersistenceException(
                    "Failed to delete subscription with ID: " + id,
                    e
            );
        }
    }
    
    private SavedSubscription mapSubscription(ResultSet resultSet) throws SQLException {
        String title = normalizeNullableString(resultSet.getString("title"));
        WebSourceUri websiteUrl = parseNullableUri(resultSet.getString("website_url"));
        String rawMethod = normalizeNullableString(resultSet.getString("parsing_method"));
        ParsingMethod method = rawMethod != null ? ParsingMethod.valueOf(rawMethod) : ParsingMethod.UNKNOWN;

        return new SavedSubscription(
                resultSet.getLong("id"),
                WebSourceUri.parse(resultSet.getString("source_uri")),
                method,
                title,
                websiteUrl,
                null
        );
    }
    
    private String normalizeNullableString(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private WebSourceUri parseNullableUri(String rawUri) {
        String normalized = normalizeNullableString(rawUri);
        return normalized != null ? WebSourceUri.parse(normalized) : null;
    }
}