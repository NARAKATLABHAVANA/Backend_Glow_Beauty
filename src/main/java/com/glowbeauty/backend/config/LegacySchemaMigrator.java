package com.glowbeauty.backend.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.orm.jpa.EntityManagerFactoryDependsOnPostProcessor;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Ensures any legacy 5-column `users` table in MySQL has the newer
 * `role`, `email_verified`, `active`, `verified_at`, and `created_at` columns
 * with valid defaults before Hibernate `ddl-auto=update` runs.
 */
@Component("legacySchemaMigrator")
public class LegacySchemaMigrator {

    private static final Logger log = LoggerFactory.getLogger(LegacySchemaMigrator.class);

    public LegacySchemaMigrator(DataSource dataSource) {
        migrateLegacyUsersTable(dataSource);
    }

    private void migrateLegacyUsersTable(DataSource dataSource) {
        try (Connection conn = dataSource.getConnection()) {
            String product = conn.getMetaData().getDatabaseProductName().toLowerCase(Locale.ROOT);
            if (!product.contains("mysql") && !product.contains("tidb")) {
                return;
            }

            String catalog = conn.getCatalog();
            Set<String> cols = readTableColumns(conn.getMetaData(), catalog, "users");
            if (cols.isEmpty()) {
                return;
            }

            try (Statement st = conn.createStatement()) {
                if (!cols.contains("role")) {
                    st.execute("ALTER TABLE users ADD COLUMN role VARCHAR(30) NOT NULL DEFAULT 'CUSTOMER'");
                    log.info("Added missing `role` column to `users` table.");
                }
                if (!cols.contains("email_verified")) {
                    st.execute("ALTER TABLE users ADD COLUMN email_verified BOOLEAN NOT NULL DEFAULT TRUE");
                    log.info("Added missing `email_verified` column to `users` table.");
                }
                if (!cols.contains("active")) {
                    st.execute("ALTER TABLE users ADD COLUMN active BOOLEAN NOT NULL DEFAULT TRUE");
                    log.info("Added missing `active` column to `users` table.");
                }
                if (!cols.contains("verified_at")) {
                    st.execute("ALTER TABLE users ADD COLUMN verified_at DATETIME(6) NULL");
                    st.execute("UPDATE users SET verified_at = NOW(6) WHERE verified_at IS NULL");
                    log.info("Added missing `verified_at` column to `users` table.");
                }
                if (!cols.contains("created_at")) {
                    st.execute("ALTER TABLE users ADD COLUMN created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)");
                    log.info("Added missing `created_at` column to `users` table.");
                }
            }
        } catch (Exception ex) {
            log.warn("Pre-Hibernate users table check skipped: {}", ex.getMessage());
        }
    }

    private Set<String> readTableColumns(DatabaseMetaData meta, String catalog, String tableName) throws Exception {
        Set<String> cols = new HashSet<>();
        try (ResultSet rs = meta.getColumns(catalog, null, tableName, null)) {
            while (rs.next()) {
                cols.add(rs.getString("COLUMN_NAME").toLowerCase(Locale.ROOT));
            }
        }
        return cols;
    }

    @Configuration
    static class EntityManagerDependsOnMigrator extends EntityManagerFactoryDependsOnPostProcessor {
        EntityManagerDependsOnMigrator() {
            super("legacySchemaMigrator");
        }
    }
}
