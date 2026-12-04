package com.ok4ib.paride.persistence.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.ok4ib.paride.model.WebSourceUri;
import com.ok4ib.paride.model.entry.EntryData;
import com.ok4ib.paride.model.entry.EntryId;
import com.ok4ib.paride.model.entry.NewWebEntry;
import com.ok4ib.paride.model.entry.ReadStatus;
import com.ok4ib.paride.model.entry.StoredWebEntry;
import com.ok4ib.paride.model.subscription.SubscriptionId;
import com.ok4ib.paride.persistence.PersistenceException;

public class EntriesDao {

	private static final String INSERT_SQL = """
		    INSERT INTO entries (
		        subscription_id,
		        title,
		        link,
		        summary,
		        content,
		        content_src,
		        published_at,
		        fetched_at,
		        is_read
		    )
		    VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
		    """;

	private static final String SELECT_BY_SUBSCRIPTION_SQL = """
		    SELECT
		        id,
		        subscription_id,
		        title,
		        link,
		        summary,
		        content,
		        content_src,
		        published_at,
		        fetched_at,
		        is_read
		    FROM entries
		    WHERE subscription_id = ?
		    ORDER BY id DESC
		    """;

    private static final String UPDATE_READ_SQL = """
            UPDATE entries
            SET is_read = ?
            WHERE id = ?
            """;

    private static final String SELECT_UNREAD_PAGED_SQL = """
    	    SELECT
    	        id,
    	        subscription_id,
    	        title,
    	        link,
    	        summary,
    	        content,
    	        content_src,
    	        published_at,
    	        fetched_at,
    	        is_read
    	    FROM entries
    	    WHERE is_read = 0
    	    ORDER BY published_at DESC, id DESC
    	    LIMIT ? OFFSET ?
    	    """;
    public StoredWebEntry saveEntry(Connection conn, NewWebEntry entry) {
        Objects.requireNonNull(conn, "conn cannot be null");
        Objects.requireNonNull(entry, "entry cannot be null");

        EntryData data = entry.data();
        ReadStatus initialStatus = ReadStatus.UNREAD;

        try (PreparedStatement ps = conn.prepareStatement(
                INSERT_SQL, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, entry.subscriptionId().value());
            ps.setString(2, data.title());

            if (data.link() == null) {
                ps.setNull(3, java.sql.Types.VARCHAR);
            } else {
                ps.setString(3, data.link().toString());
            }

            ps.setString(4, data.summary());
            ps.setString(5, data.content());
            ps.setString(6, data.contentSrc());

            if (data.publishedAt() == null) {
                ps.setNull(7, java.sql.Types.VARCHAR);
            } else {
                ps.setString(7, data.publishedAt().toString());
            }

            ps.setString(8, entry.fetchedAt().toString());
            ps.setInt(9, toDatabaseValue(initialStatus));

            int affected = ps.executeUpdate();

            if (affected != 1) {
                throw new PersistenceException(
                    "Inserting entry affected " + affected + " rows"
                );
            }

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new PersistenceException(
                        "Failed to retrieve generated ID for entry"
                    );
                }

                EntryId entryId = new EntryId(keys.getLong(1));

                return new StoredWebEntry(
                    entryId,
                    entry.subscriptionId(),
                    initialStatus,
                    entry.fetchedAt(),
                    data
                );
            }

        } catch (SQLException e) {
            throw new PersistenceException("Failed to save entry", e);
        }
    }
    
    public List<StoredWebEntry> saveAll(
            Connection conn,
            List<NewWebEntry> entries) {

        Objects.requireNonNull(conn, "conn cannot be null");
        Objects.requireNonNull(entries, "entries cannot be null");

        List<StoredWebEntry> saved = new ArrayList<>(entries.size());

        for (NewWebEntry entry : entries) {
            saved.add(saveEntry(conn, entry));
        }

        return saved;
    }

    public List<StoredWebEntry> findBySubscriptionId(
            Connection conn,
            SubscriptionId subscriptionId) {

        Objects.requireNonNull(conn, "conn cannot be null");
        Objects.requireNonNull(subscriptionId, "subscriptionId cannot be null");

        try (PreparedStatement ps = conn.prepareStatement(
                SELECT_BY_SUBSCRIPTION_SQL)) {

            ps.setLong(1, subscriptionId.value());

            try (ResultSet rs = ps.executeQuery()) {
                List<StoredWebEntry> result = new ArrayList<>();

                while (rs.next()) {
                    result.add(mapRow(rs));
                }

                return result;
            }

        } catch (SQLException e) {
            throw new PersistenceException(
                "Failed to load entries for subscription "
                    + subscriptionId.value(),
                e
            );
        }
    }
    
    public List<StoredWebEntry> findUnreadPage(
            Connection conn,
            int limit,
            int offset) {

        Objects.requireNonNull(conn, "conn cannot be null");

        if (limit <= 0) {
            throw new IllegalArgumentException("limit must be positive");
        }

        if (offset < 0) {
            throw new IllegalArgumentException("offset cannot be negative");
        }

        try (PreparedStatement ps = conn.prepareStatement(
                SELECT_UNREAD_PAGED_SQL)) {

            ps.setInt(1, limit);
            ps.setInt(2, offset);

            try (ResultSet rs = ps.executeQuery()) {
                List<StoredWebEntry> result = new ArrayList<>();

                while (rs.next()) {
                    result.add(mapRow(rs));
                }

                return result;
            }

        } catch (SQLException e) {
            throw new PersistenceException(
                "Failed to load unread entries page (limit="
                    + limit + ", offset=" + offset + ")",
                e
            );
        }
    }

    public void updateReadStatus(
            Connection conn,
            EntryId entryId,
            ReadStatus readStatus) {

        Objects.requireNonNull(conn, "conn cannot be null");
        Objects.requireNonNull(entryId, "entryId cannot be null");
        Objects.requireNonNull(readStatus, "readStatus cannot be null");

        try (PreparedStatement ps = conn.prepareStatement(UPDATE_READ_SQL)) {

        	ps.setInt(1, toDatabaseValue(readStatus));

            ps.setLong(2, entryId.value());

            int affected = ps.executeUpdate();

            if (affected != 1) {
                throw new PersistenceException(
                    "Expected to update one entry, but updated "
                        + affected + " rows (id=" + entryId.value() + ")"
                );
            }

        } catch (SQLException e) {
            throw new PersistenceException(
                "Failed to update read status for entry " + entryId.value(),
                e
            );
        }
    }

    private StoredWebEntry mapRow(ResultSet rs) throws SQLException {
        long id = rs.getLong("id");
        long subscriptionId = rs.getLong("subscription_id");

        String rawLink = rs.getString("link");
        WebSourceUri link = null;

        if (rawLink != null) {
            try {
                link = WebSourceUri.parse(rawLink);
            } catch (IllegalArgumentException e) {
                throw new PersistenceException(
                    "Invalid link for entry id=" + id, e
                );
            }
        }

        Instant publishedAt = parseNullableInstant(
            rs.getString("published_at"),
            "published_at",
            id
        );

        Instant fetchedAt = parseRequiredInstant(
            rs.getString("fetched_at"),
            "fetched_at",
            id
        );

        int readValue = rs.getInt("is_read");

        ReadStatus readStatus = switch (readValue) {
            case 0 -> ReadStatus.UNREAD;
            case 1 -> ReadStatus.READ;
            default -> throw new PersistenceException(
                "Invalid read status for entry id=" + id
            );
        };

        EntryData data;

        try {
            data = new EntryData(
                rs.getString("title"),
                link,
                rs.getString("summary"),
                rs.getString("content"),
                rs.getString("content_src"),
                publishedAt
            );
        } catch (IllegalArgumentException e) {
            throw new PersistenceException(
                "Invalid entry data for entry id=" + id, e
            );
        }

        return new StoredWebEntry(
            new EntryId(id),
            new SubscriptionId(subscriptionId),
            readStatus,
            fetchedAt,
            data
        );
    }

    private Instant parseNullableInstant(
            String raw,
            String column,
            long entryId) {

        if (raw == null) {
            return null;
        }

        return parseInstant(raw, column, entryId);
    }

    private Instant parseRequiredInstant(
            String raw,
            String column,
            long entryId) {

        if (raw == null || raw.isBlank()) {
            throw new PersistenceException(
                "Missing " + column + " for entry id=" + entryId
            );
        }

        return parseInstant(raw, column, entryId);
    }

    private Instant parseInstant(
            String raw,
            String column,
            long entryId) {

        try {
            return Instant.parse(raw);
        } catch (DateTimeParseException e) {
            throw new PersistenceException(
                "Invalid " + column + " for entry id=" + entryId,
                e
            );
        }
    }
    
    private int toDatabaseValue(ReadStatus status) {
        return switch (status) {
            case UNREAD -> 0;
            case READ -> 1;
        };
    }
}