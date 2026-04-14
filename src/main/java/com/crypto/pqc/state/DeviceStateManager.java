package com.crypto.pqc.state;

import com.crypto.pqc.PQCryptoUtils;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DeviceStateManager {

    public static final Path STATE_FILE = Path.of("device_state.json");
    public static final Path DB_FILE = Path.of("iot_database.db");

    private static final String JDBC_URL = "jdbc:sqlite:"
            + DB_FILE.toAbsolutePath().normalize().toString().replace('\\', '/');
    private static final String UPSERT_SQL = """
            INSERT INTO device_state (id, current_version, stored_hash) VALUES (1, ?, ?)
            ON CONFLICT(id) DO UPDATE SET
                current_version = excluded.current_version,
                stored_hash = excluded.stored_hash
            """;

    private final ObjectMapper mapper;

    public DeviceStateManager() {
        this.mapper = new ObjectMapper();
    }

    public boolean exists() {
        if (Files.isRegularFile(STATE_FILE)) {
            return true;
        }
        return databaseHasRow();
    }

    public DeviceState load() throws IOException {
        IOException sqlFailure = null;
        try (Connection c = openConnection()) {
            ensureSchema(c);
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT current_version, stored_hash FROM device_state WHERE id = 1")) {
                ResultSet rs = ps.executeQuery();
                if (rs.next()) {
                    String version = rs.getString("current_version");
                    String hex = rs.getString("stored_hash");
                    if (version != null && hex != null && !hex.isBlank()) {
                        try {
                            return new DeviceState(version, hexToBytes(hex.trim()));
                        } catch (IllegalArgumentException badHex) {
                            sqlFailure = new IOException("Invalid stored_hash in SQLite; trying JSON fallback", badHex);
                        }
                    }
                }
            }
        } catch (SQLException e) {
            sqlFailure = new IOException("SQLite read failed; attempting JSON fallback", e);
        }

        if (Files.isRegularFile(STATE_FILE)) {
            try {
                return mapper.readValue(STATE_FILE.toFile(), DeviceState.class);
            } catch (IOException jsonEx) {
                if (sqlFailure != null) {
                    jsonEx.addSuppressed(sqlFailure);
                }
                throw jsonEx;
            }
        }

        if (sqlFailure != null) {
            throw sqlFailure;
        }
        throw new IOException("No device state in SQLite or JSON");
    }

    public void save(DeviceState state) throws IOException {
        mapper.writerWithDefaultPrettyPrinter().writeValue(STATE_FILE.toFile(), state);

        String hashHex = PQCryptoUtils.bytesToHex(state.storedHash);
        try (Connection c = openConnection()) {
            ensureSchema(c);
            try (PreparedStatement ps = c.prepareStatement(UPSERT_SQL)) {
                ps.setString(1, state.currentVersion);
                ps.setString(2, hashHex);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new IOException("Failed to persist device state to SQLite (JSON was written)", e);
        }
    }

    public void delete() throws IOException {
        Files.deleteIfExists(STATE_FILE);

        if (!Files.isRegularFile(DB_FILE)) {
            return;
        }
        try (Connection c = openConnection()) {
            ensureSchema(c);
            try (Statement st = c.createStatement()) {
                st.executeUpdate("DELETE FROM device_state WHERE id = 1");
            }
        } catch (SQLException e) {
            throw new IOException("Failed to clear SQLite device state", e);
        }
    }

    private boolean databaseHasRow() {
        if (!Files.isRegularFile(DB_FILE)) {
            return false;
        }
        try (Connection c = openConnection()) {
            ensureSchema(c);
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT 1 FROM device_state WHERE id = 1")) {
                return ps.executeQuery().next();
            }
        } catch (SQLException e) {
            return false;
        }
    }

    private Connection openConnection() throws SQLException {
        return DriverManager.getConnection(JDBC_URL);
    }

    private void ensureSchema(Connection c) throws SQLException {
        try (Statement st = c.createStatement()) {
            st.execute("""
                    CREATE TABLE IF NOT EXISTS device_state (
                        id INTEGER PRIMARY KEY,
                        current_version TEXT,
                        stored_hash TEXT
                    )
                    """);
        }
    }

    private static byte[] hexToBytes(String hex) {
        String s = hex.startsWith("0x") || hex.startsWith("0X") ? hex.substring(2) : hex;
        if ((s.length() & 1) != 0) {
            throw new IllegalArgumentException("Invalid hex length for stored_hash");
        }
        int n = s.length() / 2;
        byte[] out = new byte[n];
        for (int i = 0; i < n; i++) {
            int hi = Character.digit(s.charAt(2 * i), 16);
            int lo = Character.digit(s.charAt(2 * i + 1), 16);
            if (hi < 0 || lo < 0) {
                throw new IllegalArgumentException("Invalid hex in stored_hash");
            }
            out[i] = (byte) ((hi << 4) | lo);
        }
        return out;
    }
}
