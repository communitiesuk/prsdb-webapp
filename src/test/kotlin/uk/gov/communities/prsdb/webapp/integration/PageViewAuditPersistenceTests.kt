package uk.gov.communities.prsdb.webapp.integration

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.authentication.TestingAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import uk.gov.communities.prsdb.webapp.config.security.ActingAsLandlordAuthenticationToken
import uk.gov.communities.prsdb.webapp.constants.ROLE_INDIVIDUAL_LANDLORD
import uk.gov.communities.prsdb.webapp.constants.enums.PageViewRecordType
import uk.gov.communities.prsdb.webapp.constants.enums.PageViewerRole
import uk.gov.communities.prsdb.webapp.services.PageViewAuditService

class PageViewAuditPersistenceTests : IntegrationTestWithMutableData("data-local.sql") {
    @Autowired
    private lateinit var jdbcTemplate: JdbcTemplate

    @Autowired
    private lateinit var pageViewAuditService: PageViewAuditService

    @AfterEach
    fun clearContext() {
        SecurityContextHolder.clearContext()
    }

    @Test
    fun `a landlord viewing their landlord record records the landlord`() {
        SecurityContextHolder.getContext().authentication = TestingAuthenticationToken("urn:fdc:gov.uk:2022:UVWXY", null)

        pageViewAuditService.recordLandlordView(PageViewRecordType.LANDLORD, 1L)

        val row = jdbcTemplate.queryForMap("SELECT * FROM page_view_audit")
        assertEquals(PageViewRecordType.LANDLORD.ordinal, (row["record_type"] as Number).toInt())
        assertEquals(1L, (row["record_id"] as Number).toLong())
        assertEquals(PageViewerRole.LANDLORD.ordinal, (row["viewer_role"] as Number).toInt())
        assertEquals("urn:fdc:gov.uk:2022:UVWXY", row["viewer_subject_identifier"])
        assertNull(row["letting_agent_access_id"])
        assertNotNull(row["created_date"])
    }

    @Test
    fun `a system operator acting as a landlord viewing a property records the system operator`() {
        SecurityContextHolder.getContext().authentication =
            ActingAsLandlordAuthenticationToken(
                actingAsUserId = "urn:fdc:gov.uk:2022:UVWXY",
                landlordRoles = listOf(ROLE_INDIVIDUAL_LANDLORD),
                systemOperatorId = "urn:fdc:gov.uk:2022:SYSTEM_OPERATOR",
            )

        pageViewAuditService.recordLandlordView(PageViewRecordType.PROPERTY, 1L)

        val row = jdbcTemplate.queryForMap("SELECT * FROM page_view_audit")
        assertEquals(PageViewRecordType.PROPERTY.ordinal, (row["record_type"] as Number).toInt())
        assertEquals(1L, (row["record_id"] as Number).toLong())
        assertEquals(PageViewerRole.SYSTEM_OPERATOR_ACTING_AS_LANDLORD.ordinal, (row["viewer_role"] as Number).toInt())
        assertEquals("urn:fdc:gov.uk:2022:SYSTEM_OPERATOR", row["viewer_subject_identifier"])
        assertNull(row["letting_agent_access_id"])
        assertNotNull(row["created_date"])
    }

    @Test
    fun `a letting agent viewing a property records the letting agent access`() {
        pageViewAuditService.recordLettingAgentView(1L, 2L)

        val row = jdbcTemplate.queryForMap("SELECT * FROM page_view_audit")
        assertEquals(PageViewRecordType.PROPERTY.ordinal, (row["record_type"] as Number).toInt())
        assertEquals(PageViewerRole.LETTING_AGENT.ordinal, (row["viewer_role"] as Number).toInt())
        assertNull(row["viewer_subject_identifier"])
        assertEquals(2L, (row["letting_agent_access_id"] as Number).toLong())
    }
}
