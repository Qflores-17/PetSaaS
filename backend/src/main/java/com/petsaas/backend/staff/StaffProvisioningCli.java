package com.petsaas.backend.staff;

import java.io.Console;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.Arrays;
import java.util.Locale;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;

public final class StaffProvisioningCli {
    public static void main(String[] args) throws Exception {
        Console console = System.console();
        if (console == null) throw new IllegalStateException("Run in a real Terminal");

        String url = System.getenv("PETSAAS_PROVISION_DB_URL");
        String dbUser = System.getenv("PETSAAS_PROVISION_DB_USER");
        if (url == null || !url.matches("jdbc:postgresql://127\\.0\\.0\\.1:5432/petsaas_security_[A-Za-z0-9_]+")
                || dbUser == null || dbUser.isBlank()) {
            throw new IllegalArgumentException("Explicit local sandbox database and DB user required");
        }
        String database = url.substring(url.lastIndexOf('/') + 1);
        if (!database.equals(console.readLine("Confirm database name (%s): ", database))) {
            throw new IllegalArgumentException("Database confirmation did not match");
        }
        String username = console.readLine("Staff username: ").trim().toLowerCase(Locale.ROOT);
        if (!username.matches("[a-z0-9._%+@-]{1,254}")) {
            throw new IllegalArgumentException("Invalid username");
        }
        long clinicId = Long.parseLong(console.readLine("Clinic ID: "));
        if (clinicId < 1) throw new IllegalArgumentException("Invalid clinic ID");
        StaffRole role = StaffRole.valueOf(console.readLine("Role (RECEPTIONIST, VETERINARIAN, ADMIN): ").trim().toUpperCase(Locale.ROOT));
        char[] password = console.readPassword("New staff password (14+ characters): ");
        char[] confirmation = console.readPassword("Confirm staff password: ");
        char[] databasePassword = null;
        try {
            if (password == null || confirmation == null || password.length < 14
                    || StandardCharsets.UTF_8.encode(CharBuffer.wrap(password)).remaining() > 72
                    || !Arrays.equals(password, confirmation)) {
                throw new IllegalArgumentException("Passwords must match and contain 14+ characters, at most 72 UTF-8 bytes");
            }
            String hash = PasswordEncoderFactories.createDelegatingPasswordEncoder().encode(CharBuffer.wrap(password));
            databasePassword = console.readPassword("PostgreSQL password (Enter if local trust): ");
            try (Connection connection = DriverManager.getConnection(url, dbUser, new String(databasePassword))) {
                if (!database.equals(connection.getCatalog())) throw new IllegalStateException("Wrong database");
                connection.setAutoCommit(false);
                try {
                    long staffId;
                    try (PreparedStatement statement = connection.prepareStatement(
                            "INSERT INTO public.staff_accounts (username,password_hash,clinic_id,enabled) VALUES (?,?,?,true) RETURNING id")) {
                        statement.setString(1, username);
                        statement.setString(2, hash);
                        statement.setLong(3, clinicId);
                        try (ResultSet result = statement.executeQuery()) {
                            if (!result.next()) throw new SQLException("No staff ID returned");
                            staffId = result.getLong(1);
                        }
                    }
                    try (PreparedStatement statement = connection.prepareStatement(
                            "INSERT INTO public.staff_roles (staff_id,role) VALUES (?,?)")) {
                        statement.setLong(1, staffId);
                        statement.setString(2, role.name());
                        statement.executeUpdate();
                    }
                    connection.commit();
                    console.printf("Staff account created: %s, clinic %d, role %s%n", username, clinicId, role);
                } catch (SQLException ex) {
                    connection.rollback();
                    throw new IllegalStateException("Provisioning failed; rolled back (SQL state " + ex.getSQLState() + ")");
                }
            }
        } finally {
            if (password != null) Arrays.fill(password, (char) 0);
            if (confirmation != null) Arrays.fill(confirmation, (char) 0);
            if (databasePassword != null) Arrays.fill(databasePassword, (char) 0);
        }
    }
}
