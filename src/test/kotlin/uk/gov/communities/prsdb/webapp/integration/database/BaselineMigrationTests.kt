package uk.gov.communities.prsdb.webapp.integration.database

import org.flywaydb.core.Flyway
import org.flywaydb.core.api.migration.baseline.BaselineMigrationConfigurationExtension
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.testcontainers.postgresql.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName
import java.sql.DriverManager

class BaselineMigrationTests {
    @Test
    fun `the baseline migration builds the same database as the versioned migrations`() {
        PostgreSQLContainer(DockerImageName.parse(DEPLOYED_POSTGRES_IMAGE)).use { postgres ->
            postgres.start()
            val versionedDatabase = postgres.createDatabase("versioned_migrations")
            val baselineDatabase = postgres.createDatabase("baseline_migration")

            postgres
                .flyway(versionedDatabase)
                .apply {
                    getConfigurationExtension(BaselineMigrationConfigurationExtension::class.java)
                        .baselineMigrationPrefix = UNUSED_MIGRATION_PREFIX
                }.migrate()
            postgres.flyway(baselineDatabase).migrate()

            assertEquals(FIRST_VERSIONED_MIGRATION, postgres.firstAppliedVersion(versionedDatabase))
            assertEquals(BASELINE_MIGRATION, postgres.firstAppliedVersion(baselineDatabase))
            assertEquals(postgres.dump(versionedDatabase), postgres.dump(baselineDatabase))
        }
    }

    private fun PostgreSQLContainer.createDatabase(name: String): String {
        DriverManager.getConnection(jdbcUrl, username, password).use { connection ->
            connection.createStatement().use { it.execute("CREATE DATABASE $name") }
        }
        return name
    }

    private fun PostgreSQLContainer.jdbcUrlFor(database: String) =
        "jdbc:postgresql://$host:${getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT)}/$database"

    private fun PostgreSQLContainer.flyway(database: String) =
        Flyway
            .configure()
            .dataSource(jdbcUrlFor(database), username, password)
            .locations("classpath:db/migrations")
            .load()

    private fun PostgreSQLContainer.firstAppliedVersion(database: String): String =
        DriverManager.getConnection(jdbcUrlFor(database), username, password).use { connection ->
            connection.createStatement().use { statement ->
                statement
                    .executeQuery("SELECT version FROM flyway_schema_history ORDER BY installed_rank LIMIT 1")
                    .use { result ->
                        result.next()
                        result.getString(1)
                    }
            }
        }

    private fun PostgreSQLContainer.dump(database: String): String {
        val result =
            execInContainer(
                "pg_dump",
                "--username=$username",
                "--dbname=$database",
                "--no-owner",
                "--no-privileges",
                "--exclude-table=flyway_schema_history",
            )
        assertEquals(0, result.exitCode, result.stderr)
        return result.stdout
            .lines()
            .filterNot { it.startsWith("\\restrict ") || it.startsWith("\\unrestrict ") }
            .joinToString("\n")
            .replace(MIGRATION_TIMESTAMP, "<timestamp>")
    }

    companion object {
        private const val DEPLOYED_POSTGRES_IMAGE = "postgres:16"
        private const val UNUSED_MIGRATION_PREFIX = "UNUSED_PREFIX_"
        private const val FIRST_VERSIONED_MIGRATION = "1.0.0"
        private const val BASELINE_MIGRATION = "2.0.0"

        // Reference data rows take their created_date from when the migration ran
        private val MIGRATION_TIMESTAMP = Regex("""\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}(\.\d+)?[+-]\d{2}""")
    }
}
