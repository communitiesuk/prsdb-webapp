package uk.gov.communities.prsdb.webapp.services

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.whenever
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.core.context.SecurityContextHolder
import uk.gov.communities.prsdb.webapp.constants.ROLE_ACTING_AS_LANDLORD
import uk.gov.communities.prsdb.webapp.constants.ROLE_INDIVIDUAL_LANDLORD
import uk.gov.communities.prsdb.webapp.constants.ROLE_LOCAL_COUNCIL_ADMIN
import uk.gov.communities.prsdb.webapp.constants.ROLE_LOCAL_COUNCIL_USER
import uk.gov.communities.prsdb.webapp.constants.ROLE_ORG_ADMIN
import uk.gov.communities.prsdb.webapp.constants.ROLE_ORG_EDITOR
import uk.gov.communities.prsdb.webapp.constants.ROLE_SYSTEM_OPERATOR
import uk.gov.communities.prsdb.webapp.controllers.LandlordController.Companion.ACTING_AS_LANDLORD_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.controllers.LandlordController.Companion.LANDLORD_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.controllers.LocalCouncilDashboardController.Companion.LOCAL_COUNCIL_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.controllers.SystemOperatorDashboardController.Companion.SYSTEM_OPERATOR_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.models.viewModels.NavigationLinkViewModel

@ExtendWith(MockitoExtension::class)
class DashboardUrlProviderTests {
    @Mock
    private lateinit var actingAsLandlordSessionService: ActingAsLandlordSessionService

    @InjectMocks
    private lateinit var dashboardUrlProvider: DashboardUrlProvider

    @AfterEach
    fun clearSecurityContext() {
        SecurityContextHolder.clearContext()
    }

    private fun setAuthenticatedRoles(vararg roles: String) {
        SecurityContextHolder.getContext().authentication =
            UsernamePasswordAuthenticationToken("user", "password", roles.map { SimpleGrantedAuthority(it) })
    }

    private fun singleDashboardLink(
        href: String,
        isActive: Boolean = false,
    ) = listOf(NavigationLinkViewModel(href, "navLink.dashboard.title", isActive))

    private fun actingLinks(currentUri: String = OTHER_URI) =
        listOf(
            NavigationLinkViewModel(
                ACTING_AS_LANDLORD_DASHBOARD_URL,
                "navLink.landlordDashboard.title",
                currentUri == ACTING_AS_LANDLORD_DASHBOARD_URL,
            ),
            NavigationLinkViewModel(
                SYSTEM_OPERATOR_DASHBOARD_URL,
                "navLink.systemOperatorDashboard.title",
                currentUri == SYSTEM_OPERATOR_DASHBOARD_URL,
            ),
        )

    @Test
    fun `getDashboardNavLinksForCurrentUser returns the landlord dashboard link for an individual landlord`() {
        // Arrange
        setAuthenticatedRoles(ROLE_INDIVIDUAL_LANDLORD)

        // Act, Assert
        assertEquals(singleDashboardLink(LANDLORD_DASHBOARD_URL), dashboardUrlProvider.getDashboardNavLinksForCurrentUser(OTHER_URI))
    }

    @Test
    fun `getDashboardNavLinksForCurrentUser returns the landlord dashboard link for an org admin`() {
        // Arrange
        setAuthenticatedRoles(ROLE_ORG_ADMIN)

        // Act, Assert
        assertEquals(singleDashboardLink(LANDLORD_DASHBOARD_URL), dashboardUrlProvider.getDashboardNavLinksForCurrentUser(OTHER_URI))
    }

    @Test
    fun `getDashboardNavLinksForCurrentUser returns the landlord dashboard link for an org editor`() {
        // Arrange
        setAuthenticatedRoles(ROLE_ORG_EDITOR)

        // Act, Assert
        assertEquals(singleDashboardLink(LANDLORD_DASHBOARD_URL), dashboardUrlProvider.getDashboardNavLinksForCurrentUser(OTHER_URI))
    }

    @Test
    fun `getDashboardNavLinksForCurrentUser returns the local council dashboard link for a standard local council user`() {
        // Arrange
        setAuthenticatedRoles(ROLE_LOCAL_COUNCIL_USER)

        // Act, Assert
        assertEquals(singleDashboardLink(LOCAL_COUNCIL_DASHBOARD_URL), dashboardUrlProvider.getDashboardNavLinksForCurrentUser(OTHER_URI))
    }

    @Test
    fun `getDashboardNavLinksForCurrentUser returns the local council dashboard link for a local council admin`() {
        // Arrange
        setAuthenticatedRoles(ROLE_LOCAL_COUNCIL_ADMIN, ROLE_LOCAL_COUNCIL_USER)

        // Act, Assert
        assertEquals(singleDashboardLink(LOCAL_COUNCIL_DASHBOARD_URL), dashboardUrlProvider.getDashboardNavLinksForCurrentUser(OTHER_URI))
    }

    @Test
    fun `getDashboardNavLinksForCurrentUser returns the system operator dashboard link for a system operator not acting as a landlord`() {
        // Arrange
        setAuthenticatedRoles(ROLE_SYSTEM_OPERATOR)
        whenever(actingAsLandlordSessionService.isActingAsLandlord()).thenReturn(false)

        // Act, Assert
        assertEquals(
            singleDashboardLink(SYSTEM_OPERATOR_DASHBOARD_URL),
            dashboardUrlProvider.getDashboardNavLinksForCurrentUser(OTHER_URI),
        )
    }

    @Test
    fun `getDashboardNavLinksForCurrentUser marks the dashboard link active when the current page is the dashboard`() {
        // Arrange
        setAuthenticatedRoles(ROLE_INDIVIDUAL_LANDLORD)

        // Act, Assert
        assertEquals(
            singleDashboardLink(LANDLORD_DASHBOARD_URL, isActive = true),
            dashboardUrlProvider.getDashboardNavLinksForCurrentUser(LANDLORD_DASHBOARD_URL),
        )
    }

    @Test
    fun `getDashboardNavLinksForCurrentUser returns the acting links on acting routes without the system operator role`() {
        // Arrange
        setAuthenticatedRoles(ROLE_INDIVIDUAL_LANDLORD, ROLE_ACTING_AS_LANDLORD)
        whenever(actingAsLandlordSessionService.isActingAsLandlord()).thenReturn(true)

        // Act, Assert
        assertEquals(actingLinks(), dashboardUrlProvider.getDashboardNavLinksForCurrentUser(OTHER_URI))
    }

    @Test
    fun `getDashboardNavLinksForCurrentUser returns the acting links for a system operator whose session is acting as a landlord`() {
        // Arrange
        setAuthenticatedRoles(ROLE_SYSTEM_OPERATOR)
        whenever(actingAsLandlordSessionService.isActingAsLandlord()).thenReturn(true)

        // Act, Assert
        assertEquals(actingLinks(), dashboardUrlProvider.getDashboardNavLinksForCurrentUser(OTHER_URI))
    }

    @Test
    fun `getDashboardNavLinksForCurrentUser returns the acting links for a system operator who is also a landlord while acting`() {
        // Arrange
        setAuthenticatedRoles(ROLE_SYSTEM_OPERATOR, ROLE_INDIVIDUAL_LANDLORD)
        whenever(actingAsLandlordSessionService.isActingAsLandlord()).thenReturn(true)

        // Act, Assert
        assertEquals(actingLinks(), dashboardUrlProvider.getDashboardNavLinksForCurrentUser(OTHER_URI))
    }

    @Test
    fun `getDashboardNavLinksForCurrentUser marks the landlord dashboard link active on the acting landlord dashboard`() {
        // Arrange
        setAuthenticatedRoles(ROLE_INDIVIDUAL_LANDLORD, ROLE_ACTING_AS_LANDLORD)
        whenever(actingAsLandlordSessionService.isActingAsLandlord()).thenReturn(true)

        // Act, Assert
        assertEquals(
            actingLinks(ACTING_AS_LANDLORD_DASHBOARD_URL),
            dashboardUrlProvider.getDashboardNavLinksForCurrentUser(ACTING_AS_LANDLORD_DASHBOARD_URL),
        )
    }

    @Test
    fun `getDashboardNavLinksForCurrentUser marks the system operator dashboard link active on the SO dashboard while acting`() {
        // Arrange
        setAuthenticatedRoles(ROLE_SYSTEM_OPERATOR)
        whenever(actingAsLandlordSessionService.isActingAsLandlord()).thenReturn(true)

        // Act, Assert
        assertEquals(
            actingLinks(SYSTEM_OPERATOR_DASHBOARD_URL),
            dashboardUrlProvider.getDashboardNavLinksForCurrentUser(SYSTEM_OPERATOR_DASHBOARD_URL),
        )
    }

    @Test
    fun `getDashboardNavLinksForCurrentUser returns no links when there is no authenticated user`() {
        // Act, Assert
        assertEquals(emptyList<NavigationLinkViewModel>(), dashboardUrlProvider.getDashboardNavLinksForCurrentUser(OTHER_URI))
    }

    @Test
    fun `getDashboardNavLinksForCurrentUser returns no links when the user has no recognised role`() {
        // Arrange
        setAuthenticatedRoles("ROLE_SOMETHING_ELSE")

        // Act, Assert
        assertEquals(emptyList<NavigationLinkViewModel>(), dashboardUrlProvider.getDashboardNavLinksForCurrentUser(OTHER_URI))
    }

    @Test
    fun `getDashboardUrlForCurrentUser returns the landlord dashboard URL for an individual landlord`() {
        // Arrange
        setAuthenticatedRoles(ROLE_INDIVIDUAL_LANDLORD)

        // Act, Assert
        assertEquals(LANDLORD_DASHBOARD_URL, dashboardUrlProvider.getDashboardUrlForCurrentUser())
    }

    @Test
    fun `getDashboardUrlForCurrentUser returns the landlord dashboard URL for an org admin`() {
        // Arrange
        setAuthenticatedRoles(ROLE_ORG_ADMIN)

        // Act, Assert
        assertEquals(LANDLORD_DASHBOARD_URL, dashboardUrlProvider.getDashboardUrlForCurrentUser())
    }

    @Test
    fun `getDashboardUrlForCurrentUser returns the landlord dashboard URL for an org editor`() {
        // Arrange
        setAuthenticatedRoles(ROLE_ORG_EDITOR)

        // Act, Assert
        assertEquals(LANDLORD_DASHBOARD_URL, dashboardUrlProvider.getDashboardUrlForCurrentUser())
    }

    @Test
    fun `getDashboardUrlForCurrentUser returns the local council dashboard URL for a local council user`() {
        // Arrange
        setAuthenticatedRoles(ROLE_LOCAL_COUNCIL_USER)

        // Act, Assert
        assertEquals(LOCAL_COUNCIL_DASHBOARD_URL, dashboardUrlProvider.getDashboardUrlForCurrentUser())
    }

    @Test
    fun `getDashboardUrlForCurrentUser returns the system operator dashboard URL for a system operator`() {
        // Arrange
        setAuthenticatedRoles(ROLE_SYSTEM_OPERATOR)

        // Act, Assert
        assertEquals(SYSTEM_OPERATOR_DASHBOARD_URL, dashboardUrlProvider.getDashboardUrlForCurrentUser())
    }

    @Test
    fun `getDashboardUrlForCurrentUser returns no dashboard URL when the user has no recognised role`() {
        // Arrange
        setAuthenticatedRoles("ROLE_SOMETHING_ELSE")

        // Act, Assert
        assertNull(dashboardUrlProvider.getDashboardUrlForCurrentUser())
    }

    @Test
    fun `getDashboardUrlForCurrentUser returns no dashboard URL when there is no authenticated user`() {
        // Act, Assert
        assertNull(dashboardUrlProvider.getDashboardUrlForCurrentUser())
    }

    companion object {
        private const val OTHER_URI = "/some/other/page"
    }
}
