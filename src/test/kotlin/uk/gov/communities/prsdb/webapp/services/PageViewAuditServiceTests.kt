package uk.gov.communities.prsdb.webapp.services

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.security.authentication.TestingAuthenticationToken
import org.springframework.security.core.context.SecurityContextHolder
import uk.gov.communities.prsdb.webapp.constants.enums.PageViewRecordType
import uk.gov.communities.prsdb.webapp.constants.enums.PageViewerRole
import uk.gov.communities.prsdb.webapp.database.entity.PageViewAudit
import uk.gov.communities.prsdb.webapp.database.repository.PageViewAuditRepository

@ExtendWith(MockitoExtension::class)
class PageViewAuditServiceTests {
    @Mock
    private lateinit var mockPageViewAuditRepository: PageViewAuditRepository

    @Mock
    private lateinit var mockActingAsLandlordSessionService: ActingAsLandlordSessionService

    @InjectMocks
    private lateinit var pageViewAuditService: PageViewAuditService

    @BeforeEach
    fun setUp() {
        SecurityContextHolder.getContext().authentication = TestingAuthenticationToken(CURRENT_USER_ID, null)
    }

    @AfterEach
    fun tearDown() {
        SecurityContextHolder.clearContext()
    }

    @Test
    fun `recordLandlordView saves a landlord view by the current user`() {
        // Arrange
        whenever(mockActingAsLandlordSessionService.getActingSystemOperatorId()).thenReturn(null)

        // Act
        pageViewAuditService.recordLandlordView(PageViewRecordType.PROPERTY, RECORD_ID)

        // Assert
        val savedView = captureSavedView()
        assertEquals(PageViewRecordType.PROPERTY, savedView.recordType)
        assertEquals(RECORD_ID, savedView.recordId)
        assertEquals(PageViewerRole.LANDLORD, savedView.viewerRole)
        assertEquals(CURRENT_USER_ID, savedView.viewerSubjectIdentifier)
        assertNull(savedView.lettingAgentAccessId)
    }

    @Test
    fun `recordLandlordView saves a view by the system operator when they are acting as the landlord`() {
        // Arrange
        whenever(mockActingAsLandlordSessionService.getActingSystemOperatorId()).thenReturn(SYSTEM_OPERATOR_ID)

        // Act
        pageViewAuditService.recordLandlordView(PageViewRecordType.LANDLORD, RECORD_ID)

        // Assert
        val savedView = captureSavedView()
        assertEquals(PageViewRecordType.LANDLORD, savedView.recordType)
        assertEquals(PageViewerRole.SYSTEM_OPERATOR_ACTING_AS_LANDLORD, savedView.viewerRole)
        assertEquals(SYSTEM_OPERATOR_ID, savedView.viewerSubjectIdentifier)
    }

    @Test
    fun `recordLocalCouncilUserView saves a local council user view by the current user`() {
        // Act
        pageViewAuditService.recordLocalCouncilUserView(PageViewRecordType.LANDLORD, RECORD_ID)

        // Assert
        val savedView = captureSavedView()
        assertEquals(PageViewRecordType.LANDLORD, savedView.recordType)
        assertEquals(RECORD_ID, savedView.recordId)
        assertEquals(PageViewerRole.LOCAL_COUNCIL_USER, savedView.viewerRole)
        assertEquals(CURRENT_USER_ID, savedView.viewerSubjectIdentifier)
    }

    @Test
    fun `recordSystemOperatorView saves a system operator view by the current user`() {
        // Act
        pageViewAuditService.recordSystemOperatorView(PageViewRecordType.PROPERTY, RECORD_ID)

        // Assert
        val savedView = captureSavedView()
        assertEquals(PageViewRecordType.PROPERTY, savedView.recordType)
        assertEquals(RECORD_ID, savedView.recordId)
        assertEquals(PageViewerRole.SYSTEM_OPERATOR, savedView.viewerRole)
        assertEquals(CURRENT_USER_ID, savedView.viewerSubjectIdentifier)
    }

    @Test
    fun `recordLettingAgentView saves a property view by the letting agent access with no subject identifier`() {
        // Arrange
        SecurityContextHolder.clearContext()

        // Act
        pageViewAuditService.recordLettingAgentView(RECORD_ID, LETTING_AGENT_ACCESS_ID)

        // Assert
        val savedView = captureSavedView()
        assertEquals(PageViewRecordType.PROPERTY, savedView.recordType)
        assertEquals(RECORD_ID, savedView.recordId)
        assertEquals(PageViewerRole.LETTING_AGENT, savedView.viewerRole)
        assertNull(savedView.viewerSubjectIdentifier)
        assertEquals(LETTING_AGENT_ACCESS_ID, savedView.lettingAgentAccessId)
    }

    private fun captureSavedView(): PageViewAudit {
        val captor = argumentCaptor<PageViewAudit>()
        verify(mockPageViewAuditRepository).save(captor.capture())
        return captor.firstValue
    }

    companion object {
        private const val CURRENT_USER_ID = "current-user-id"
        private const val SYSTEM_OPERATOR_ID = "system-operator-id"
        private const val RECORD_ID = 123L
        private const val LETTING_AGENT_ACCESS_ID = 456L
    }
}
