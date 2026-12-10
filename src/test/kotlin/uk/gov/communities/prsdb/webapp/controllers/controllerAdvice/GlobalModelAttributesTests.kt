package uk.gov.communities.prsdb.webapp.controllers.controllerAdvice

import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.eq
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.context.MessageSource
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken
import org.springframework.security.oauth2.core.oidc.OidcIdToken
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser
import org.springframework.test.util.ReflectionTestUtils
import org.springframework.ui.ExtendedModelMap
import uk.gov.communities.prsdb.webapp.config.security.CrossSiteEntrySecurityConfig.Companion.CROSS_SITE_ENTRY_ROUTES_PREFIX
import uk.gov.communities.prsdb.webapp.config.security.LettingAgentSecurityConfig.Companion.LETTING_AGENT_ROUTES_PREFIX
import uk.gov.communities.prsdb.webapp.constants.LOCAL_COUNCIL_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.SYSTEM_OPERATOR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.controllers.ActingAsLandlordController.Companion.STOP_ACTING_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.FeatureFlagOverrideController.Companion.FEATURE_FLAG_OVERRIDES_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.HealthCheckController
import uk.gov.communities.prsdb.webapp.controllers.SignOutController.Companion.CONFIRM_SIGN_OUT_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.SignOutController.Companion.LOCAL_COUNCIL_CONFIRM_SIGN_OUT_ROUTE
import uk.gov.communities.prsdb.webapp.models.viewModels.ActingAsLandlordBannerViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.NavigationLinkViewModel
import uk.gov.communities.prsdb.webapp.services.ActingAsLandlordBannerService
import uk.gov.communities.prsdb.webapp.services.BackUrlStorageService
import uk.gov.communities.prsdb.webapp.services.DashboardUrlProvider
import uk.gov.communities.prsdb.webapp.services.FeatureFlagOverrideService
import uk.gov.communities.prsdb.webapp.services.ManageTeamMembersUrlProvider
import java.time.Instant
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@ExtendWith(MockitoExtension::class)
class GlobalModelAttributesTests {
    @Mock
    private lateinit var backUrlStorageService: BackUrlStorageService

    @Mock
    private lateinit var messageSource: MessageSource

    @Mock
    private lateinit var dashboardUrlProvider: DashboardUrlProvider

    @Mock
    private lateinit var manageTeamMembersUrlProvider: ManageTeamMembersUrlProvider

    @Mock
    private lateinit var featureFlagOverrideService: FeatureFlagOverrideService

    @Mock
    private lateinit var actingAsLandlordBannerService: ActingAsLandlordBannerService

    private val defaultServiceName = "Register your rental property"
    private val customServiceName = "Check a rental property or landlord"

    private fun createGlobalModelAttributes(): GlobalModelAttributes {
        val globalModelAttributes =
            GlobalModelAttributes(
                backUrlStorageService,
                messageSource,
                dashboardUrlProvider,
                manageTeamMembersUrlProvider,
                featureFlagOverrideService,
                actingAsLandlordBannerService,
            )
        ReflectionTestUtils.setField(globalModelAttributes, "plausibleSiteId", "test-site-id")
        return globalModelAttributes
    }

    @Test
    fun `addGlobalModelAttributes sets serviceName to custom name for local council routes`() {
        whenever(messageSource.getMessage(eq("localCouncilServiceName"), anyOrNull(), any<String>(), any()))
            .thenReturn(customServiceName)
        val globalModelAttributes = createGlobalModelAttributes()
        val model = ExtendedModelMap()
        val request = MockHttpServletRequest()
        request.requestURI = "/$LOCAL_COUNCIL_PATH_SEGMENT/start"

        globalModelAttributes.addGlobalModelAttributes(model, request)

        assertEquals(customServiceName, model["serviceName"])
        assertTrue(model["showServiceNavigation"] as Boolean)
    }

    @Test
    fun `addGlobalModelAttributes sets serviceName to custom name for system operator routes`() {
        whenever(messageSource.getMessage(eq("localCouncilServiceName"), anyOrNull(), any<String>(), any()))
            .thenReturn(customServiceName)
        val globalModelAttributes = createGlobalModelAttributes()
        val model = ExtendedModelMap()
        val request = MockHttpServletRequest()
        request.requestURI = "/$SYSTEM_OPERATOR_PATH_SEGMENT/dashboard"

        globalModelAttributes.addGlobalModelAttributes(model, request)

        assertEquals(customServiceName, model["serviceName"])
        assertTrue(model["showServiceNavigation"] as Boolean)
    }

    @Test
    fun `addGlobalModelAttributes sets serviceName to default name for other routes`() {
        whenever(messageSource.getMessage(eq("serviceName"), anyOrNull(), any<String>(), any()))
            .thenReturn(defaultServiceName)
        val globalModelAttributes = createGlobalModelAttributes()
        val model = ExtendedModelMap()
        val request = MockHttpServletRequest()
        request.requestURI = "/landlord/dashboard"

        globalModelAttributes.addGlobalModelAttributes(model, request)

        assertEquals(defaultServiceName, model["serviceName"])
        assertNull(model["showServiceNavigation"])
    }

    @Test
    fun `addGlobalModelAttributes shows the service navigation with the default service name on letting agent routes`() {
        whenever(messageSource.getMessage(eq("serviceName"), anyOrNull(), any<String>(), any()))
            .thenReturn(defaultServiceName)
        val globalModelAttributes = createGlobalModelAttributes()
        val model = ExtendedModelMap()
        val request = MockHttpServletRequest()
        request.requestURI = "${LETTING_AGENT_ROUTES_PREFIX}property-details/3334abcd-5678-abcd-1234-567abcd2222a"

        globalModelAttributes.addGlobalModelAttributes(model, request)

        assertTrue(model["showServiceNavigation"] as Boolean)
        assertEquals(defaultServiceName, model["serviceName"])
    }

    @Test
    fun `addGlobalModelAttributes sets accessibilityStatementUrl with a backUrl query param so its page renders a back link`() {
        whenever(messageSource.getMessage(eq("serviceName"), anyOrNull(), any<String>(), any()))
            .thenReturn(defaultServiceName)
        whenever(backUrlStorageService.storeCurrentUrlReturningKey()).thenReturn(42)
        val globalModelAttributes = createGlobalModelAttributes()
        val model = ExtendedModelMap()
        val request = MockHttpServletRequest()
        request.requestURI = "/landlord/dashboard"

        globalModelAttributes.addGlobalModelAttributes(model, request)

        assertEquals("/accessibility-statement?withBackUrl=42", model["accessibilityStatementUrl"])
    }

    @Test
    fun `addGlobalModelAttributes sets showOneLoginNav to true for one-login users`() {
        whenever(messageSource.getMessage(eq("serviceName"), anyOrNull(), any<String>(), any()))
            .thenReturn(defaultServiceName)
        val globalModelAttributes = createGlobalModelAttributes()
        val model = ExtendedModelMap()
        val request = MockHttpServletRequest()
        request.requestURI = "/landlord/dashboard"
        request.userPrincipal = createOAuth2AuthenticationToken("one-login")

        globalModelAttributes.addGlobalModelAttributes(model, request)

        assertEquals(true, model["showOneLoginNav"])
    }

    @Test
    fun `addGlobalModelAttributes sets showOneLoginNav to false for internal-access users`() {
        whenever(messageSource.getMessage(eq("serviceName"), anyOrNull(), any<String>(), any()))
            .thenReturn(defaultServiceName)
        val globalModelAttributes = createGlobalModelAttributes()
        val model = ExtendedModelMap()
        val request = MockHttpServletRequest()
        request.requestURI = "/cookies"
        request.userPrincipal = createOAuth2AuthenticationToken("internal-access")

        globalModelAttributes.addGlobalModelAttributes(model, request)

        assertEquals(false, model["showOneLoginNav"])
    }

    @Test
    fun `addGlobalModelAttributes sets confirmSignOutUrl to the One Login sign out page for one-login users`() {
        whenever(messageSource.getMessage(eq("serviceName"), anyOrNull(), any<String>(), any()))
            .thenReturn(defaultServiceName)
        val globalModelAttributes = createGlobalModelAttributes()
        val model = ExtendedModelMap()
        val request = MockHttpServletRequest()
        request.requestURI = "/landlord/dashboard"
        request.userPrincipal = createOAuth2AuthenticationToken("one-login")

        globalModelAttributes.addGlobalModelAttributes(model, request)

        assertEquals(CONFIRM_SIGN_OUT_ROUTE, model["confirmSignOutUrl"])
    }

    @Test
    fun `addGlobalModelAttributes sets confirmSignOutUrl to the local council sign out page for internal-access users`() {
        whenever(messageSource.getMessage(eq("localCouncilServiceName"), anyOrNull(), any<String>(), any()))
            .thenReturn(customServiceName)
        val globalModelAttributes = createGlobalModelAttributes()
        val model = ExtendedModelMap()
        val request = MockHttpServletRequest()
        request.requestURI = "/$LOCAL_COUNCIL_PATH_SEGMENT/dashboard"
        request.userPrincipal = createOAuth2AuthenticationToken("internal-access")

        globalModelAttributes.addGlobalModelAttributes(model, request)

        assertEquals(LOCAL_COUNCIL_CONFIRM_SIGN_OUT_ROUTE, model["confirmSignOutUrl"])
    }

    @Test
    fun `addGlobalModelAttributes sets showOneLoginNav to false for unauthenticated users`() {
        whenever(messageSource.getMessage(eq("serviceName"), anyOrNull(), any<String>(), any()))
            .thenReturn(defaultServiceName)
        val globalModelAttributes = createGlobalModelAttributes()
        val model = ExtendedModelMap()
        val request = MockHttpServletRequest()
        request.requestURI = "/landlord/register-as-a-landlord"

        globalModelAttributes.addGlobalModelAttributes(model, request)

        assertEquals(false, model["showOneLoginNav"])
    }

    @Test
    fun `addGlobalModelAttributes adds the dashboard nav links for the current page`() {
        // Arrange
        whenever(messageSource.getMessage(eq("serviceName"), anyOrNull(), any<String>(), any()))
            .thenReturn(defaultServiceName)
        val dashboardLink = NavigationLinkViewModel("/landlord/dashboard", "navLink.dashboard.title", true)
        whenever(dashboardUrlProvider.getDashboardNavLinksForCurrentUser("/landlord/dashboard")).thenReturn(listOf(dashboardLink))
        val globalModelAttributes = createGlobalModelAttributes()
        val model = ExtendedModelMap()
        val request = MockHttpServletRequest()
        request.requestURI = "/landlord/dashboard"

        // Act
        globalModelAttributes.addGlobalModelAttributes(model, request)

        // Assert
        @Suppress("UNCHECKED_CAST")
        val navLinks = model["navLinks"] as List<NavigationLinkViewModel>
        assertEquals(1, navLinks.size)
        assertEquals("/landlord/dashboard", navLinks[0].href)
        assertEquals("navLink.dashboard.title", navLinks[0].messageProperty)
        assertTrue(navLinks[0].isActive)
    }

    @Test
    fun `addGlobalModelAttributes adds every dashboard nav link before the manage team members link`() {
        // Arrange
        whenever(messageSource.getMessage(eq("localCouncilServiceName"), anyOrNull(), any<String>(), any()))
            .thenReturn(customServiceName)
        val actingLinks =
            listOf(
                NavigationLinkViewModel("/system-operator/landlord/dashboard", "navLink.landlordDashboard.title", false),
                NavigationLinkViewModel("/system-operator/dashboard", "navLink.systemOperatorDashboard.title", true),
            )
        whenever(dashboardUrlProvider.getDashboardNavLinksForCurrentUser("/system-operator/dashboard")).thenReturn(actingLinks)
        whenever(manageTeamMembersUrlProvider.getManageTeamMembersUrlForCurrentUser()).thenReturn("/landlord/team-members")
        val globalModelAttributes = createGlobalModelAttributes()
        val model = ExtendedModelMap()
        val request = MockHttpServletRequest()
        request.requestURI = "/system-operator/dashboard"

        // Act
        globalModelAttributes.addGlobalModelAttributes(model, request)

        // Assert
        @Suppress("UNCHECKED_CAST")
        val navLinks = model["navLinks"] as List<NavigationLinkViewModel>
        assertEquals(3, navLinks.size)
        assertEquals("/system-operator/landlord/dashboard", navLinks[0].href)
        assertEquals("navLink.landlordDashboard.title", navLinks[0].messageProperty)
        assertFalse(navLinks[0].isActive)
        assertEquals("/system-operator/dashboard", navLinks[1].href)
        assertEquals("navLink.systemOperatorDashboard.title", navLinks[1].messageProperty)
        assertTrue(navLinks[1].isActive)
        assertEquals("/landlord/team-members", navLinks[2].href)
        assertEquals("navLink.manageTeamMembers.title", navLinks[2].messageProperty)
        assertFalse(navLinks[2].isActive)
    }

    @Test
    fun `addGlobalModelAttributes adds no nav link when the user has no dashboard`() {
        whenever(messageSource.getMessage(eq("serviceName"), anyOrNull(), any<String>(), any()))
            .thenReturn(defaultServiceName)
        whenever(dashboardUrlProvider.getDashboardNavLinksForCurrentUser(any())).thenReturn(emptyList())
        val globalModelAttributes = createGlobalModelAttributes()
        val model = ExtendedModelMap()
        val request = MockHttpServletRequest()
        request.requestURI = "/landlord/register-as-a-landlord"

        globalModelAttributes.addGlobalModelAttributes(model, request)

        assertNull(model["navLinks"])
    }

    @Test
    fun `addGlobalModelAttributes adds a manage team members nav link after the dashboard when a url is provided`() {
        // Arrange
        whenever(messageSource.getMessage(eq("serviceName"), anyOrNull(), any<String>(), any()))
            .thenReturn(defaultServiceName)
        whenever(dashboardUrlProvider.getDashboardNavLinksForCurrentUser("/landlord/team-members"))
            .thenReturn(listOf(NavigationLinkViewModel("/landlord/dashboard", "navLink.dashboard.title", false)))
        whenever(manageTeamMembersUrlProvider.getManageTeamMembersUrlForCurrentUser()).thenReturn("/landlord/team-members")
        val globalModelAttributes = createGlobalModelAttributes()
        val model = ExtendedModelMap()
        val request = MockHttpServletRequest()
        request.requestURI = "/landlord/team-members"

        // Act
        globalModelAttributes.addGlobalModelAttributes(model, request)

        // Assert
        @Suppress("UNCHECKED_CAST")
        val navLinks = model["navLinks"] as List<NavigationLinkViewModel>
        assertEquals(2, navLinks.size)
        assertFalse(navLinks[0].isActive)
        assertEquals("/landlord/team-members", navLinks[1].href)
        assertEquals("navLink.manageTeamMembers.title", navLinks[1].messageProperty)
        assertTrue(navLinks[1].isActive)
    }

    @Test
    fun `addGlobalModelAttributes does no page setup work for the healthcheck route`() {
        val globalModelAttributes = createGlobalModelAttributes()
        val model = ExtendedModelMap()
        val request = MockHttpServletRequest()
        request.requestURI = HealthCheckController.HEALTHCHECK_ROUTE

        globalModelAttributes.addGlobalModelAttributes(model, request)

        verify(backUrlStorageService, never()).storeCurrentUrlReturningKey()
        verify(dashboardUrlProvider, never()).getDashboardNavLinksForCurrentUser(any())
        verify(manageTeamMembersUrlProvider, never()).getManageTeamMembersUrlForCurrentUser()
        verifyNoInteractions(messageSource)
        verifyNoInteractions(actingAsLandlordBannerService)
        assertTrue(model.asMap().isEmpty())
    }

    @Test
    fun `addGlobalModelAttributes does no page setup work for cross-site entry routes`() {
        val globalModelAttributes = createGlobalModelAttributes()
        val model = ExtendedModelMap()
        val request = MockHttpServletRequest()
        request.requestURI = "${CROSS_SITE_ENTRY_ROUTES_PREFIX}landlord/register-property/payment-return"

        globalModelAttributes.addGlobalModelAttributes(model, request)

        verify(backUrlStorageService, never()).storeCurrentUrlReturningKey()
        verify(dashboardUrlProvider, never()).getDashboardNavLinksForCurrentUser(any())
        verify(manageTeamMembersUrlProvider, never()).getManageTeamMembersUrlForCurrentUser()
        verifyNoInteractions(messageSource)
        verifyNoInteractions(featureFlagOverrideService)
        verifyNoInteractions(actingAsLandlordBannerService)
        assertTrue(model.asMap().isEmpty())
    }

    @Test
    fun `addGlobalModelAttributes advertises the overrides page when overrides are active`() {
        whenever(featureFlagOverrideService.hasActiveOverrides()).thenReturn(true)
        val globalModelAttributes = createGlobalModelAttributes()
        val model = ExtendedModelMap()
        val request = MockHttpServletRequest()
        request.requestURI = "/"

        globalModelAttributes.addGlobalModelAttributes(model, request)

        assertTrue(model["featureFlagOverridesActive"] as Boolean)
        assertEquals(FEATURE_FLAG_OVERRIDES_ROUTE, model["featureFlagOverridesUrl"])
    }

    @Test
    fun `addGlobalModelAttributes does not advertise the overrides page when no overrides are active`() {
        whenever(featureFlagOverrideService.hasActiveOverrides()).thenReturn(false)
        val globalModelAttributes = createGlobalModelAttributes()
        val model = ExtendedModelMap()
        val request = MockHttpServletRequest()
        request.requestURI = "/"

        globalModelAttributes.addGlobalModelAttributes(model, request)

        assertNull(model["featureFlagOverridesActive"])
        assertNull(model["featureFlagOverridesUrl"])
    }

    @Test
    fun `addGlobalModelAttributes adds the acting as landlord banner when acting as a landlord`() {
        // Arrange
        val bannerViewModel = ActingAsLandlordBannerViewModel("Jane Smith", null, "L-CCCC-CCCC", STOP_ACTING_ROUTE)
        whenever(actingAsLandlordBannerService.getActingAsLandlordBannerViewModel()).thenReturn(bannerViewModel)
        val globalModelAttributes = createGlobalModelAttributes()
        val model = ExtendedModelMap()
        val request = MockHttpServletRequest()
        request.requestURI = "/"

        // Act
        globalModelAttributes.addGlobalModelAttributes(model, request)

        // Assert
        assertEquals(bannerViewModel, model["actingAsLandlordBanner"])
    }

    @Test
    fun `addGlobalModelAttributes does not add the acting as landlord banner when not acting as a landlord`() {
        // Arrange
        whenever(actingAsLandlordBannerService.getActingAsLandlordBannerViewModel()).thenReturn(null)
        val globalModelAttributes = createGlobalModelAttributes()
        val model = ExtendedModelMap()
        val request = MockHttpServletRequest()
        request.requestURI = "/"

        // Act
        globalModelAttributes.addGlobalModelAttributes(model, request)

        // Assert
        assertNull(model["actingAsLandlordBanner"])
    }

    private fun createOAuth2AuthenticationToken(registrationId: String): OAuth2AuthenticationToken {
        val idToken =
            OidcIdToken.withTokenValue("mock-token")
                .subject("mock-user")
                .issuer("http://localhost")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build()
        val oidcUser = DefaultOidcUser(emptyList(), idToken)
        return OAuth2AuthenticationToken(oidcUser, emptyList(), registrationId)
    }
}
