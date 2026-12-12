package com.ok4ib.paride.persistence;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

public final class ConnectionFactory {

  private static final Path DEFAULT_DB_FILE = Path.of("data", "feed.db");
  private static final int BUSY_TIMEOUT_MS = 5000;

  private final Path preferredDbFile;

  public ConnectionFactory() {
    this(DEFAULT_DB_FILE);
  }

  public ConnectionFactory(Path preferredDbFile) {
    this.preferredDbFile =
        Objects.requireNonNull(preferredDbFile, "preferredDbFile cannot be null");
  }

  public Connection getConnection() {
    Path absoluteDbFile = preferredDbFile.toAbsolutePath();
    Path parentDir = absoluteDbFile.getParent();
    if (parentDir != null) {
      try {
        Files.createDirectories(parentDir);
      } catch (IOException e) {
        throw new PersistenceException("Unable to create database directory: " + parentDir, e);
      }
    }

    String jdbcUrl = "jdbc:sqlite:" + absoluteDbFile;
    try {
      Connection conn = DriverManager.getConnection(jdbcUrl);

      try (Statement stmt = conn.createStatement()) {
        stmt.execute("PRAGMA foreign_keys = ON;");
        stmt.execute("PRAGMA busy_timeout = " + BUSY_TIMEOUT_MS + ";");
      }

      return conn;
    } catch (SQLException e) {
      throw new PersistenceException(
          "Failed to establish database connection to " + absoluteDbFile, e);
    }
  }
}
