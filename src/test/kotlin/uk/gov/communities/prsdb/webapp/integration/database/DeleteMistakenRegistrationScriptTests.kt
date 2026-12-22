package uk.gov.communities.prsdb.webapp.integration.database

import org.flywaydb.core.Flyway
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.function.Executable
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import org.springframework.core.io.ClassPathResource
import org.testcontainers.containers.Container.ExecResult
import org.testcontainers.postgresql.PostgreSQLContainer
import org.testcontainers.utility.DockerImageName
import org.testcontainers.utility.MountableFile
import java.sql.DriverManager
import java.util.UUID

class DeleteMistakenRegistrationScriptTests {
    private lateinit var database: String

    @BeforeEach
    fun createDatabaseFromSeededTemplate() {
        database = "test_${UUID.randomUUID().toString().replace("-", "")}"
        execute(postgres.jdbcUrl, "CREATE DATABASE $database TEMPLATE $SEEDED_TEMPLATE")
    }

    @Test
    fun `deleting a property removes it, its children and its audit history but keeps its payments and landlord`() {
        val result = runScript("P-CCCC-CCCD", confirm = true)

        assertEquals(0, result.exitCode, result.stderr)
        assertCounts(
            0 to "property_ownership WHERE id = 1",
            0 to "ownership_link WHERE landlordship_id = 1",
            0 to "property_compliance WHERE id = 1",
            0 to "gas_safety_uploads WHERE property_compliance_id = 1",
            0 to "file_upload WHERE id = 1",
            0 to "virus_scan_callback WHERE file_upload_id = 1",
            0 to "license WHERE id = 2",
            0 to "property_manager WHERE id = 1",
            0 to "freeholder WHERE property_ownership_id = 1",
            0 to "letting_agent_access WHERE property_ownership_id = 1",
            0 to "joint_landlord_invitation WHERE registered_propertyid = 1",
            0 to "address WHERE id = 1",
            0 to "property_ownership_aud WHERE id = 1",
            0 to "ownership_link_aud WHERE landlordship_id = 1",
            0 to "property_compliance_aud WHERE id = 1",
            0 to "gas_safety_uploads_aud WHERE property_compliance_id = 1",
            0 to "file_upload_aud WHERE id = 1",
            0 to "license_aud WHERE id IN (1, 2)",
            0 to "property_manager_aud WHERE id = 1",
            0 to "freeholder_aud WHERE property_ownership_id = 1",
            0 to "joint_landlord_invitation_aud WHERE registered_propertyid = 1",
            0 to "letting_agent_access_aud WHERE property_ownership_id = 1",
            0 to "page_view_audit WHERE record_type = 1 AND record_id = 1",
            1 to "payment WHERE payment_id = 'property-payment' AND associated_property_id IS NULL",
            1 to "landlord WHERE id = 1",
            1 to "landlord_aud WHERE id = 1 AND rev = 1",
            1 to "page_view_audit WHERE record_type = 0 AND record_id = 1",
            1 to "address WHERE id = 2",
            1 to "registration_number WHERE id = 1",
        )
    }

    @Test
    fun `deleting an individual landlord removes their user account and saved journeys but keeps their payments`() {
        val result = runScript("L-CCCC-CCCJ", confirm = true)

        assertEquals(0, result.exitCode, result.stderr)
        assertCounts(
            0 to "landlord WHERE id = 3",
            0 to "landlord_aud WHERE id = 3",
            0 to "address WHERE id = 4",
            0 to "page_view_audit WHERE record_type = 0 AND record_id = 3",
            0 to "prsdb_user WHERE id = 'individual'",
            0 to "saved_journey_state WHERE subject_identifier = 'individual'",
            0 to "landlord_incomplete_properties WHERE user_id = 'individual'",
            1 to
                "payment WHERE payment_id = 'in-progress-payment' AND paying_user_id IS NULL " +
                "AND associated_incomplete_property_user_id IS NULL",
            1 to "registration_number WHERE id = 5",
        )
    }

    @Test
    fun `deleting an individual landlord keeps the user account of a local council user`() {
        val result = runScript("L-CCCC-CCCK", confirm = true)

        assertEquals(0, result.exitCode, result.stderr)
        assertCounts(
            0 to "landlord WHERE id = 4",
            1 to "prsdb_user WHERE id = 'council-user'",
        )
    }

    @Test
    fun `deleting an organisational landlord removes its user, governing body, invitations and audit history`() {
        val result = runScript("L-CCCC-CCCM", confirm = true)

        assertEquals(0, result.exitCode, result.stderr)
        assertCounts(
            0 to "landlord WHERE id = 5",
            0 to "organisational_landlord_user WHERE organisation_landlord_id = 5",
            0 to "organisation_governing_body_member WHERE organisation_landlord_id = 5",
            0 to "organisational_landlord_invitation WHERE organisation_landlord_id = 5",
            0 to "prsdb_user WHERE id = 'org-user'",
            0 to "address WHERE id IN (5, 6)",
            0 to "landlord_aud WHERE id = 5",
            0 to "organisation_governing_body_member_aud WHERE organisation_landlord_id = 5",
            0 to "organisational_landlord_user_aud WHERE organisation_landlord_id = 5",
            0 to "organisational_landlord_invitation_aud WHERE organisation_landlord_id = 5",
            1 to "address WHERE id = 2",
        )
    }

    @Test
    fun `a dry run deletes nothing`() {
        val result = runScript("P-CCCC-CCCD", confirm = false)

        assertEquals(0, result.exitCode, result.stderr)
        assertTrue(result.stdout.contains("DRY RUN"), result.stdout)
        assertCounts(
            1 to "property_ownership WHERE id = 1",
            2 to "property_ownership_aud WHERE id = 1",
        )
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("refusedRegistrationNumbers")
    fun `the script refuses registration numbers it cannot safely delete`(
        registrationNumber: String?,
        expectedError: String,
    ) {
        val result = runScript(registrationNumber, confirm = true)

        assertEquals(3, result.exitCode, result.stdout)
        assertTrue(result.stderr.contains(expectedError), result.stderr)
    }

    private fun runScript(
        registrationNumber: String?,
        confirm: Boolean,
    ): ExecResult {
        val command =
            buildList {
                addAll(listOf("psql", "--username=${postgres.username}", "--dbname=$database", "--file=$SCRIPT_IN_CONTAINER"))
                registrationNumber?.let { addAll(listOf("--set", "reg_num=$it")) }
                if (confirm) addAll(listOf("--set", "confirm=yes"))
            }
        return postgres.execInContainer(*command.toTypedArray())
    }

    private fun assertCounts(vararg expectedCounts: Pair<Int, String>) =
        assertAll(expectedCounts.map { (expected, fromWhere) -> Executable { assertEquals(expected, count(fromWhere), fromWhere) } })

    private fun count(fromWhere: String): Int =
        DriverManager.getConnection(jdbcUrlFor(database), postgres.username, postgres.password).use { connection ->
            connection.createStatement().use { statement ->
                statement.executeQuery("SELECT count(*) FROM $fromWhere").use { result ->
                    result.next()
                    result.getInt(1)
                }
            }
        }

    companion object {
        private const val SCRIPT_PATH = "scripts/database/delete-mistaken-registration.sql"
        private const val SCRIPT_IN_CONTAINER = "/tmp/delete-mistaken-registration.sql"
        private const val SEED_DATA = "data-delete-mistaken-registration.sql"
        private const val SEEDED_TEMPLATE = "seeded"

        private val postgres = PostgreSQLContainer(DockerImageName.parse("postgres:16"))

        @JvmStatic
        @BeforeAll
        fun createSeededTemplate() {
            postgres.start()
            postgres.copyFileToContainer(MountableFile.forHostPath(SCRIPT_PATH), SCRIPT_IN_CONTAINER)
            execute(postgres.jdbcUrl, "CREATE DATABASE $SEEDED_TEMPLATE")
            Flyway
                .configure()
                .dataSource(jdbcUrlFor(SEEDED_TEMPLATE), postgres.username, postgres.password)
                .locations("classpath:db/migrations")
                .load()
                .migrate()
            execute(jdbcUrlFor(SEEDED_TEMPLATE), ClassPathResource(SEED_DATA).getContentAsString(Charsets.UTF_8))
        }

        @JvmStatic
        @AfterAll
        fun stopDatabase() = postgres.stop()

        @JvmStatic
        fun refusedRegistrationNumbers() =
            listOf(
                Arguments.of(null, "Pass a P- or L- registration number"),
                Arguments.of("A-CCCC-CCCC", "Pass a P- or L- registration number"),
                Arguments.of("P-CCCC-CCC9", "No record found for P-CCCC-CCC9"),
                Arguments.of("P-CCCC-CCCF", "Property P-CCCC-CCCF has more than one landlord"),
                Arguments.of("L-CCCC-CCCG", "Landlord L-CCCC-CCCG still has properties"),
                Arguments.of("L-CCCC-CCCN", "Organisation L-CCCC-CCCN has more than one user"),
            )

        private fun jdbcUrlFor(database: String) =
            "jdbc:postgresql://${postgres.host}:${postgres.getMappedPort(PostgreSQLContainer.POSTGRESQL_PORT)}/$database"

        private fun execute(
            jdbcUrl: String,
            sql: String,
        ) = DriverManager.getConnection(jdbcUrl, postgres.username, postgres.password).use { connection ->
            connection.createStatement().use { it.execute(sql) }
        }
    }
}
