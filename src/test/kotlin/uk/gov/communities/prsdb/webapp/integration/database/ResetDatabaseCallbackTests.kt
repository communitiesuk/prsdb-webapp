package uk.gov.communities.prsdb.webapp.integration.database

import org.flywaydb.core.Flyway
import org.flywaydb.core.api.FlywayException
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.testcontainers.postgresql.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName
import java.io.File
import java.sql.DriverManager
import java.sql.SQLException

class ResetDatabaseCallbackTests {
    @Test
    fun `a reset keeps the address data and rebuilds everything else from the migrations`() {
        val freshDatabase = createMigratedDatabase("fresh")
        val database = createMigratedDatabase("reset_keeps_addresses")
        val addressId = database.insertAddress()
        database.execute("COMMENT ON TABLE address IS '$LOADER_PROGRESS_COMMENT'")

        database.clean()
        database.migrateWithCallbacks()

        assertEquals("1", database.query("SELECT count(*) FROM address WHERE id = $addressId"))
        assertEquals(LOADER_PROGRESS_COMMENT, database.query("SELECT obj_description('public.address'::regclass)"))
        assertFalse(database.schemaExists("temp"))
        assertEquals(dumpSchema(freshDatabase), dumpSchema(database))
    }

    @Test
    fun `a reset fails and keeps the stashed tables when the local councils do not match`() {
        val database = createMigratedDatabase("reset_council_mismatch")
        database.execute("UPDATE local_council SET custodian_code = 'changed' WHERE custodian_code = '114'")

        database.clean()

        assertStashError(assertThrows<FlywayException> { database.migrateWithCallbacks() })
        assertTrue(database.tableExists("temp", "address"))
        assertTrue(database.tableExists("temp", "local_council"))
    }

    @Test
    fun `a reset fails and keeps the stashed tables when the address table has changed shape`() {
        val database = createMigratedDatabase("reset_address_mismatch")
        database.execute("ALTER TABLE address ADD COLUMN unexpected_column TEXT")

        database.clean()

        assertStashError(assertThrows<FlywayException> { database.migrateWithCallbacks() })
        assertTrue(database.tableExists("temp", "address"))
        assertTrue(database.tableExists("temp", "local_council"))
    }

    @Test
    fun `a re-run reset reuses the stash from a failed reset once it has been fixed`() {
        val database = createMigratedDatabase("reset_reuses_stash")
        val addressId = database.insertAddress()
        database.execute("ALTER TABLE address ADD COLUMN unexpected_column TEXT")
        database.clean()
        assertThrows<FlywayException> { database.migrateWithCallbacks() }

        database.execute("ALTER TABLE temp.address DROP COLUMN unexpected_column")
        database.clean()
        database.migrateWithCallbacks()

        assertEquals("1", database.query("SELECT count(*) FROM address WHERE id = $addressId"))
        assertFalse(database.schemaExists("temp"))
    }

    @Test
    fun `a re-run reset reuses the stash once the recovery guide's script has remapped the local councils`() {
        val database = createMigratedDatabase("reset_remaps_councils")
        val addressId = database.insertAddress()
        val otherCode =
            database.query("SELECT custodian_code FROM local_council WHERE custodian_code <> '114' ORDER BY id LIMIT 1")
        // Swapping two councils' custodian codes makes the stash's ids mean different councils from the migrated ones
        database.execute(
            """
            UPDATE local_council SET custodian_code = 'x' WHERE custodian_code = '114';
            UPDATE local_council SET custodian_code = '114' WHERE custodian_code = '$otherCode';
            UPDATE local_council SET custodian_code = '$otherCode' WHERE custodian_code = 'x';
            """,
        )
        database.clean()
        assertStashError(assertThrows<FlywayException> { database.migrateWithCallbacks() })

        database.execute(recoveryGuideScript())
        database.clean()
        database.migrateWithCallbacks()

        assertEquals(otherCode, database.councilCodeOfAddress(addressId))
        assertFalse(database.schemaExists("temp"))
    }

    @Test
    fun `the recovery guide's script moves a removed council's stashed addresses to the council it is mapped to`() {
        val database = createMigratedDatabase("reset_maps_removed_council")
        val addressId = database.insertAddress()
        val otherCode =
            database.query("SELECT custodian_code FROM local_council WHERE custodian_code <> '114' ORDER BY id LIMIT 1")
        database.stashAddressesForRemovedCouncil()

        database.execute(recoveryGuideScript(removedCouncils = """{"removed": "$otherCode"}"""))
        database.clean()
        database.migrateWithCallbacks()

        assertEquals(otherCode, database.councilCodeOfAddress(addressId))
    }

    @Test
    fun `the recovery guide's script leaves a removed council's stashed addresses without a council when mapped to null`() {
        val database = createMigratedDatabase("reset_nulls_removed_council")
        val addressId = database.insertAddress()
        database.stashAddressesForRemovedCouncil()

        database.execute(recoveryGuideScript(removedCouncils = """{"removed": null}"""))
        database.clean()
        database.migrateWithCallbacks()

        assertEquals("t", database.query("SELECT local_council_id IS NULL FROM address WHERE id = $addressId"))
    }

    private fun String.stashAddressesForRemovedCouncil() {
        execute("UPDATE local_council SET custodian_code = 'removed' WHERE custodian_code = '114'")
        clean()
        assertStashError(assertThrows<FlywayException> { migrateWithCallbacks() })
        val unmappedError = assertThrows<SQLException> { execute(recoveryGuideScript()) }
        assertTrue(unmappedError.message!!.contains("add them to removed_councils: removed"), unmappedError.message)
    }

    private fun String.councilCodeOfAddress(addressId: String) =
        query("SELECT c.custodian_code FROM address a JOIN local_council c ON c.id = a.local_council_id WHERE a.id = $addressId")

    @Test
    fun `a reset does not clean when the stash from an earlier reset is incomplete`() {
        val database = createMigratedDatabase("reset_stash_incomplete")
        database.execute("CREATE SCHEMA temp")

        assertStashError(assertThrows<FlywayException> { database.clean() })
        assertTrue(database.tableExists("public", "address"))
    }

    @Test
    fun `a reset does not clean when both the stash and the public address table hold addresses`() {
        val database = createMigratedDatabase("reset_two_address_copies")
        database.execute(
            """
            CREATE SCHEMA temp;
            CREATE TABLE temp.address (LIKE public.address INCLUDING ALL);
            CREATE TABLE temp.local_council (LIKE public.local_council INCLUDING ALL);
            """,
        )
        database.insertAddress()

        assertStashError(assertThrows<FlywayException> { database.clean() })
        assertEquals("1", database.query("SELECT count(*) FROM public.address"))
    }

    private fun assertStashError(exception: FlywayException) =
        assertTrue(
            exception.message!!.contains("NGD address stash:"),
            exception.message,
        )

    private fun recoveryGuideScript(removedCouncils: String = "{}"): String {
        val firstLine = "-- Remap the stashed addresses to the migrated local council ids"
        val guide = File("docs/DatabaseResetRecoveryReadMe.md").readText()
        val script = Regex("```sql\n(${Regex.escape(firstLine)}\n.*?)```", RegexOption.DOT_MATCHES_ALL).find(guide)
        val emptyMapping = "removed_councils CONSTANT JSONB := '{}';"
        return checkNotNull(script) { "The recovery guide has no SQL block starting \"$firstLine\"" }
            .groupValues[1]
            .also { assertTrue(it.contains(emptyMapping)) }
            .replace(emptyMapping, "removed_councils CONSTANT JSONB := '$removedCouncils';")
    }

    private fun createMigratedDatabase(name: String): String {
        DriverManager.getConnection(postgres.jdbcUrl, postgres.username, postgres.password).use { connection ->
            connection.createStatement().use { it.execute("CREATE DATABASE $name") }
        }
        name.migrateWithCallbacks()
        return name
    }

    private fun String.insertAddress(): String =
        query(
            """
            INSERT INTO address (uprn, single_line_address, postcode, local_council_id)
            SELECT 1, '1 Example Street, EG1 1AA', 'EG1 1AA', id FROM local_council WHERE custodian_code = '114'
            RETURNING id
            """,
        )

    private fun String.clean() = flyway(CALLBACKS).clean()

    private fun String.migrateWithCallbacks() = flyway(MIGRATIONS, CALLBACKS).migrate()

    private fun String.flyway(vararg locations: String) =
        Flyway
            .configure()
            .dataSource(jdbcUrl(), postgres.username, postgres.password)
            .locations(*locations)
            .cleanDisabled(false)
            .load()

    private fun String.jdbcUrl() = "jdbc:postgresql://${postgres.host}:${postgres.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT)}/$this"

    private fun String.execute(sql: String) {
        DriverManager.getConnection(jdbcUrl(), postgres.username, postgres.password).use { connection ->
            connection.createStatement().use { it.execute(sql) }
        }
    }

    private fun String.query(sql: String): String =
        DriverManager.getConnection(jdbcUrl(), postgres.username, postgres.password).use { connection ->
            connection.createStatement().use { statement ->
                statement.executeQuery(sql).use { result ->
                    result.next()
                    result.getString(1)
                }
            }
        }

    private fun String.schemaExists(schema: String) = query("SELECT EXISTS (SELECT 1 FROM pg_namespace WHERE nspname = '$schema')") == "t"

    private fun String.tableExists(
        schema: String,
        table: String,
    ) = query("SELECT to_regclass('$schema.$table') IS NOT NULL") == "t"

    private fun dumpSchema(database: String): String {
        val result =
            postgres.execInContainer(
                "pg_dump",
                "--username=${postgres.username}",
                "--dbname=$database",
                "--schema-only",
                "--no-owner",
                "--no-privileges",
                "--exclude-table=flyway_schema_history",
            )
        assertEquals(0, result.exitCode, result.stderr)
        return result.stdout
            .lines()
            .filterNot { it.startsWith("\\restrict ") || it.startsWith("\\unrestrict ") }
            .filterNot { it.startsWith("COMMENT ON TABLE public.address ") }
            .joinToString("\n")
    }

    companion object {
        private const val MIGRATIONS = "classpath:db/migrations"
        private const val CALLBACKS = "classpath:db/callbacks"
        private const val LOADER_PROGRESS_COMMENT = "dataPackageVersionId=test-package"

        private val postgres = PostgreSQLContainer(DockerImageName.parse("postgres:16"))

        @JvmStatic
        @BeforeAll
        fun startDatabase() = postgres.start()

        @JvmStatic
        @AfterAll
        fun stopDatabase() = postgres.stop()
    }
}
