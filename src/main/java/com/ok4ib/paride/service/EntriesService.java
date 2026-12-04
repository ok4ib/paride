package com.ok4ib.paride.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import java.util.Objects;

import com.ok4ib.paride.model.entry.NewWebEntry;
import com.ok4ib.paride.model.entry.ReadStatus;
import com.ok4ib.paride.model.entry.StoredWebEntry;
import com.ok4ib.paride.model.subscription.SubscriptionId;
import com.ok4ib.paride.persistence.ConnectionFactory;
import com.ok4ib.paride.persistence.PersistenceException;
import com.ok4ib.paride.persistence.dao.EntriesDao;

public class EntriesService {

    private final ConnectionFactory connectionFactory;
    private final EntriesDao entriesDao;

    public EntriesService(
            ConnectionFactory connectionFactory,
            EntriesDao entriesDao) {

        this.connectionFactory =
            Objects.requireNonNull(connectionFactory);

        this.entriesDao =
            Objects.requireNonNull(entriesDao);
    }

    public List<StoredWebEntry> loadBySubscriptionId(
            SubscriptionId subscriptionId) {

        Objects.requireNonNull(subscriptionId, "subscriptionId cannot be null");

        try (Connection conn = connectionFactory.getConnection()) {
            return entriesDao.findBySubscriptionId(conn, subscriptionId);
        } catch (SQLException e) {
            throw new PersistenceException(
                "Failed to load entries for subscription " + subscriptionId, e
            );
        }
    }

    public List<StoredWebEntry> saveAll(List<NewWebEntry> entries) {
        Objects.requireNonNull(entries, "entries cannot be null");

        if (entries.isEmpty()) {
            return List.of();
        }

        try (Connection conn = connectionFactory.getConnection()) {
            return entriesDao.saveAll(conn, entries);
        } catch (SQLException e) {
            throw new PersistenceException("Failed to save entries", e);
        }
    }

    public List<StoredWebEntry> loadUnreadPage(int page, int pageSize) {
        if (page < 1) {
            throw new IllegalArgumentException("page must be greater than or equal to 1");
        }

        if (pageSize <= 0) {
            throw new IllegalArgumentException("pageSize must be positive");
        }

        int offset = Math.multiplyExact(page - 1, pageSize);

        try (Connection conn = connectionFactory.getConnection()) {
            return entriesDao.findUnreadPage(conn, pageSize, offset);
        } catch (SQLException e) {
            throw new PersistenceException(
                "Failed to load unread entries for page " + page, e
            );
        }
    }

    public StoredWebEntry markAsRead(StoredWebEntry entry) {
        return setEntryReadStatus(entry, ReadStatus.READ);
    }

    public StoredWebEntry markAsUnread(StoredWebEntry entry) {
        return setEntryReadStatus(entry, ReadStatus.UNREAD);
    }

    private StoredWebEntry setEntryReadStatus(
            StoredWebEntry entry,
            ReadStatus readStatus) {

        Objects.requireNonNull(entry, "entry cannot be null");
        Objects.requireNonNull(readStatus, "readStatus cannot be null");

        try (Connection conn = connectionFactory.getConnection()) {
            entriesDao.updateReadStatus(conn, entry.entryId(), readStatus);

            return new StoredWebEntry(
                entry.entryId(),
                entry.subscriptionId(),
                readStatus,
                entry.fetchedAt(),
                entry.data()
            );

        } catch (SQLException e) {
            throw new PersistenceException(
                "Failed to update read status for entry " + entry.entryId(), e
            );
        }
    }
}