package uk.gov.communities.prsdb.webapp.controllers

import org.junit.jupiter.api.BeforeEach
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.annotation.Import
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.setup.DefaultMockMvcBuilder
import org.springframework.test.web.servlet.setup.MockMvcBuilders
import org.springframework.web.context.WebApplicationContext
import org.springframework.web.filter.UrlHandlerFilter
import uk.gov.communities.prsdb.webapp.PrsdbWebMvcRegistration
import uk.gov.communities.prsdb.webapp.config.BackLinkInterceptorConfig
import uk.gov.communities.prsdb.webapp.config.CustomErrorConfig
import uk.gov.communities.prsdb.webapp.config.ExternalHttpClientConfig
import uk.gov.communities.prsdb.webapp.config.RobotsTagInterceptorConfig
import uk.gov.communities.prsdb.webapp.config.filters.TrailingSlashFilterConfiguration
import uk.gov.communities.prsdb.webapp.config.security.ActingAsLandlordSecurityConfig
import uk.gov.communities.prsdb.webapp.config.security.ContentSecurityPolicyConfig
import uk.gov.communities.prsdb.webapp.config.security.CrossSiteEntrySecurityConfig
import uk.gov.communities.prsdb.webapp.config.security.DefaultSecurityConfig
import uk.gov.communities.prsdb.webapp.config.security.LandlordSecurityConfig
import uk.gov.communities.prsdb.webapp.config.security.LettingAgentSecurityConfig
import uk.gov.communities.prsdb.webapp.config.security.LocalCouncilSecurityConfig
import uk.gov.communities.prsdb.webapp.services.ActingAsLandlordBannerService
import uk.gov.communities.prsdb.webapp.services.ActingAsLandlordSessionService
import uk.gov.communities.prsdb.webapp.services.BackUrlStorageService
import uk.gov.communities.prsdb.webapp.services.DashboardUrlProvider
import uk.gov.communities.prsdb.webapp.services.FeatureFlagOverrideService
import uk.gov.communities.prsdb.webapp.services.LandlordActiveStatusService
import uk.gov.communities.prsdb.webapp.services.LettingAgentAccessService
import uk.gov.communities.prsdb.webapp.services.LettingAgentSessionService
import uk.gov.communities.prsdb.webapp.services.ManageTeamMembersUrlProvider
import uk.gov.communities.prsdb.webapp.services.UserRolesService

@Import(
    DefaultSecurityConfig::class,
    LandlordSecurityConfig::class,
    LettingAgentSecurityConfig::class,
    LocalCouncilSecurityConfig::class,
    ActingAsLandlordSecurityConfig::class,
    CrossSiteEntrySecurityConfig::class,
    ContentSecurityPolicyConfig::class,
    ActingAsLandlordSessionService::class,
    CustomErrorConfig::class,
    TrailingSlashFilterConfiguration::class,
    BackLinkInterceptorConfig::class,
    RobotsTagInterceptorConfig::class,
    ExternalHttpClientConfig::class,
)
abstract class ControllerTest(
    private val context: WebApplicationContext,
) {
    protected lateinit var mvc: MockMvc

    @Autowired
    private lateinit var trailingSlashFilter: UrlHandlerFilter

    @BeforeEach
    fun setup() {
        mvc =
            MockMvcBuilders
                .webAppContextSetup(context)
                .addFilters<DefaultMockMvcBuilder>(trailingSlashFilter)
                .apply<DefaultMockMvcBuilder>(springSecurity())
                .build()
    }

    @MockitoBean
    lateinit var backLinkStorageService: BackUrlStorageService

    @MockitoBean
    lateinit var lettingAgentAccessService: LettingAgentAccessService

    @MockitoBean
    lateinit var lettingAgentSessionService: LettingAgentSessionService

    @MockitoBean
    lateinit var mockClientRegistrationRepository: ClientRegistrationRepository

    @MockitoBean
    lateinit var userRolesService: UserRolesService

    @MockitoBean
    lateinit var dashboardUrlProvider: DashboardUrlProvider

    @MockitoBean
    lateinit var manageTeamMembersUrlProvider: ManageTeamMembersUrlProvider

    @MockitoBean
    lateinit var featureFlagOverrideService: FeatureFlagOverrideService

    @MockitoBean
    lateinit var mockPrsdbWebMvcRegistration: PrsdbWebMvcRegistration

    @MockitoBean
    lateinit var landlordActiveStatusService: LandlordActiveStatusService

    @MockitoBean
    lateinit var actingAsLandlordBannerService: ActingAsLandlordBannerService
}
