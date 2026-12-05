package com.ok4ib.paride.persistence.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;
import java.util.Objects;

import com.ok4ib.paride.model.PullAttempt;
import com.ok4ib.paride.model.subscription.SubscriptionId;
import com.ok4ib.paride.persistence.PersistenceException;

public final class PullAttemptsDao {

    public void savePullAttempt(
            Connection conn,
            SubscriptionId subscriptionId,
            PullAttempt attempt) {

        Objects.requireNonNull(conn, "conn cannot be null");
        Objects.requireNonNull(attempt, "attempt cannot be null");

        var httpReport = attempt.httpReport();
        var parsingReport = attempt.parsingAttempt().parsingReport();

        final String insertSql = """
            INSERT INTO pull_attempts (
                subscription_id,
                attempted_at,
                status_code,
                elapsed_ms,
                requested_uri,
                final_uri,
                etag,
                last_modified,
                cache_control,
                expires,
                retry_after,
                parsing_format,
                entry_count,
                incomplete_document
            )
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

        try (PreparedStatement stmt = conn.prepareStatement(insertSql)) {

            if (subscriptionId != null) {
                stmt.setLong(1, subscriptionId.value());
            } else {
                stmt.setNull(1, Types.INTEGER);
            }

            stmt.setString(2, attempt.fetchedAt().toString());

            if (httpReport.statusCode() != 0) {
                stmt.setInt(3, httpReport.statusCode());
            } else {
                stmt.setNull(3, Types.INTEGER);
            }

            stmt.setLong(4, httpReport.elapsed().toMillis());
            stmt.setString(5, httpReport.requestedUri().toString());

            if (httpReport.finalUri() != null) {
                stmt.setString(6, httpReport.finalUri().toString());
            } else {
                stmt.setNull(6, Types.VARCHAR);
            }

            stmt.setString(7, httpReport.etag().orElse(null));
            stmt.setString(8, httpReport.lastModified().orElse(null));
            stmt.setString(9, httpReport.cacheControl().orElse(null));
            stmt.setString(10, httpReport.expires().orElse(null));
            stmt.setString(11, httpReport.retryAfter().orElse(null));

            stmt.setString(12, parsingReport.detectedMethod().name());
            stmt.setInt(13, parsingReport.numberOfEntries());
            stmt.setInt(14, parsingReport.incompleteDocument() ? 1 : 0);

            stmt.executeUpdate();

        } catch (SQLException e) {
            throw new PersistenceException(
                "Failed to save pull attempt for subscription ID: " + subscriptionId,
                e
            );
        }
    }
}