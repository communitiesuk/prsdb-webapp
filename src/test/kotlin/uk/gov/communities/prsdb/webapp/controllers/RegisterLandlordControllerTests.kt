package uk.gov.communities.prsdb.webapp.controllers

import org.junit.jupiter.api.Test
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.kotlin.any
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.HttpStatus
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.web.context.WebApplicationContext
import org.springframework.web.server.ResponseStatusException
import uk.gov.communities.prsdb.webapp.config.interceptors.RobotsTagInterceptor.Companion.X_ROBOTS_TAG_HEADER
import uk.gov.communities.prsdb.webapp.config.interceptors.RobotsTagInterceptor.Companion.X_ROBOTS_TAG_VALUE
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.ACTIVE_INACTIVE
import uk.gov.communities.prsdb.webapp.constants.INDIVIDUAL_LANDLORD_REGISTRATION_SURVEY_URL
import uk.gov.communities.prsdb.webapp.constants.MULTI_USER_ORGANISATIONS
import uk.gov.communities.prsdb.webapp.constants.ORG_LANDLORD_REGISTRATION_SURVEY_URL
import uk.gov.communities.prsdb.webapp.controllers.LandlordController.Companion.LANDLORD_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.controllers.RegisterLandlordController.Companion.LANDLORD_REGISTRATION_CONFIRMATION_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.RegisterLandlordController.Companion.LANDLORD_REGISTRATION_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.RegisterLandlordController.Companion.LANDLORD_REGISTRATION_START_PAGE_ROUTE
import uk.gov.communities.prsdb.webapp.journeys.NoSuchJourneyException
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.LandlordRegistrationJourneyFactory
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.LandlordTypeStep
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.PrivacyNoticeStep
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.AbstractCheckYourAnswersStep
import uk.gov.communities.prsdb.webapp.services.UserToLandlordService
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData
import java.time.Instant
import java.time.LocalDate

@WebMvcTest(RegisterLandlordController::class)
class RegisterLandlordControllerTests(
    @Autowired val webContext: WebApplicationContext,
) : ControllerTest(webContext) {
    @MockitoBean
    private lateinit var landlordRegistrationJourneyFactory: LandlordRegistrationJourneyFactory

    @MockitoBean
    private lateinit var userToLandlordService: UserToLandlordService

    @MockitoBean
    private lateinit var featureFlagManager: FeatureFlagManager

    @Test
    fun `index redirects to start page for unauthenticated user`() {
        mvc.get(LANDLORD_REGISTRATION_ROUTE).andExpect {
            status { is3xxRedirection() }
            redirectedUrl(LANDLORD_REGISTRATION_START_PAGE_ROUTE)
        }
    }

    @Test
    fun `index returns 308 for unauthenticated user with trailing slash`() {
        mvc.get("$LANDLORD_REGISTRATION_ROUTE/").andExpect {
            status { isPermanentRedirect() }
        }
    }

    @Test
    fun `getStart returns 200 for unauthenticated user`() {
        mvc.get(LANDLORD_REGISTRATION_START_PAGE_ROUTE).andExpect {
            status { isOk() }
        }
    }

    // This checks the X-Robots-Tag header on a general public page, not anything specific to landlord registration.
    // If this test is ever deleted, add an equivalent controller test for another public page.
    @Test
    fun `getStart response tells search engines not to index the page`() {
        mvc.get(LANDLORD_REGISTRATION_START_PAGE_ROUTE).andExpect {
            status { isOk() }
            header { string(X_ROBOTS_TAG_HEADER, X_ROBOTS_TAG_VALUE) }
        }
    }

    @Test
    fun `getStart returns 308 for unauthenticated user with trailing slash`() {
        mvc.get("$LANDLORD_REGISTRATION_START_PAGE_ROUTE/").andExpect {
            status { isPermanentRedirect() }
        }
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `getJourneyStep redirects to dashboard for landlord on privacy notice step`() {
        whenever(userRolesService.getUserHasLandlordRole(any())).thenReturn(true)

        mvc
            .get("$LANDLORD_REGISTRATION_ROUTE/${PrivacyNoticeStep.ROUTE_SEGMENT}")
            .andExpect {
                status { is3xxRedirection() }
                redirectedUrl(LANDLORD_DASHBOARD_URL)
            }
    }

    @Test
    @WithMockUser
    fun `getJourneyStep returns privacy notice step for authenticated user on it`() {
        whenever(userRolesService.getUserHasLandlordRole(any())).thenReturn(false)

        val journeyId = "test-journey-id"
        whenever(landlordRegistrationJourneyFactory.createJourneySteps()).thenThrow(NoSuchJourneyException())
        whenever(landlordRegistrationJourneyFactory.initializeJourneyState(any())).thenReturn(journeyId)

        mvc
            .get("$LANDLORD_REGISTRATION_ROUTE/${PrivacyNoticeStep.ROUTE_SEGMENT}")
            .andExpect {
                status { is3xxRedirection() }
                redirectedUrl("$LANDLORD_REGISTRATION_ROUTE/${PrivacyNoticeStep.ROUTE_SEGMENT}?journeyId=$journeyId")
            }
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `getJourneyStep redirects to dashboard for landlord on a later step`() {
        whenever(userRolesService.getUserHasLandlordRole(any())).thenReturn(true)

        mvc
            .get("$LANDLORD_REGISTRATION_ROUTE/${LandlordTypeStep.ROUTE_SEGMENT}")
            .andExpect {
                status { is3xxRedirection() }
                redirectedUrl(LANDLORD_DASHBOARD_URL)
            }

        verifyNoInteractions(landlordRegistrationJourneyFactory)
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `postJourneyData redirects to dashboard for landlord on privacy notice step`() {
        whenever(userRolesService.getUserHasLandlordRole(any())).thenReturn(true)

        mvc
            .post("$LANDLORD_REGISTRATION_ROUTE/${PrivacyNoticeStep.ROUTE_SEGMENT}") {
                param("formData", "")
                with(csrf())
            }.andExpect {
                status { is3xxRedirection() }
                redirectedUrl(LANDLORD_DASHBOARD_URL)
            }

        verifyNoInteractions(landlordRegistrationJourneyFactory)
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `postJourneyData redirects to dashboard for landlord on check your answers step`() {
        whenever(userRolesService.getUserHasLandlordRole(any())).thenReturn(true)

        mvc
            .post("$LANDLORD_REGISTRATION_ROUTE/${AbstractCheckYourAnswersStep.ROUTE_SEGMENT}") {
                param("formData", "")
                with(csrf())
            }.andExpect {
                status { is3xxRedirection() }
                redirectedUrl(LANDLORD_DASHBOARD_URL)
            }

        verifyNoInteractions(landlordRegistrationJourneyFactory)
    }

    @Test
    @WithMockUser
    fun `postJourneyData dispatches to the journey for a user who is not a landlord`() {
        whenever(userRolesService.getUserHasLandlordRole(any())).thenReturn(false)

        val journeyId = "test-journey-id"
        whenever(landlordRegistrationJourneyFactory.createJourneySteps()).thenThrow(NoSuchJourneyException())
        whenever(landlordRegistrationJourneyFactory.initializeJourneyState(any())).thenReturn(journeyId)

        mvc
            .post("$LANDLORD_REGISTRATION_ROUTE/${PrivacyNoticeStep.ROUTE_SEGMENT}") {
                param("formData", "")
                with(csrf())
            }.andExpect {
                status { is3xxRedirection() }
                redirectedUrl("$LANDLORD_REGISTRATION_ROUTE/${PrivacyNoticeStep.ROUTE_SEGMENT}?journeyId=$journeyId")
            }
    }

    @Test
    @WithMockUser
    fun `getConfirmation returns 200 for user registered as landlord`() {
        // Check the confirmation page doesn't redirect them to the dashboard
        whenever(userRolesService.getUserHasLandlordRole(any())).thenReturn(true)
        val landlord = MockLandlordData.createIndividualLandlord()
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(landlord)

        mvc
            .get(LANDLORD_REGISTRATION_CONFIRMATION_ROUTE)
            .andExpect {
                status { isOk() }
            }
    }

    @Test
    @WithMockUser
    fun `getConfirmation returns 400 for user not registered as landlord`() {
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenThrow(
            ResponseStatusException(HttpStatus.BAD_REQUEST, "Landlord not found"),
        )

        mvc
            .get(LANDLORD_REGISTRATION_CONFIRMATION_ROUTE)
            .andExpect {
                status { isBadRequest() }
            }
    }

    @Test
    @WithMockUser
    fun `getConfirmation includes individual survey URL in model for individual landlord`() {
        val landlord = MockLandlordData.createIndividualLandlord()
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(landlord)

        mvc
            .get(LANDLORD_REGISTRATION_CONFIRMATION_ROUTE)
            .andExpect {
                status { isOk() }
                model {
                    attribute(
                        "landlordRegistrationSurveyUrl",
                        INDIVIDUAL_LANDLORD_REGISTRATION_SURVEY_URL,
                    )
                }
            }
    }

    @Test
    @WithMockUser
    fun `getConfirmation includes org survey URL in model for org landlord`() {
        val landlord = MockLandlordData.createOrgLandlord()
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(landlord)

        mvc
            .get(LANDLORD_REGISTRATION_CONFIRMATION_ROUTE)
            .andExpect {
                status { isOk() }
                model {
                    attribute(
                        "landlordRegistrationSurveyUrl",
                        ORG_LANDLORD_REGISTRATION_SURVEY_URL,
                    )
                }
            }
    }

    // TODO: PDJB-1828: Remove the FF checks from these tests and remove mention in test names
    @Test
    @WithMockUser
    fun `getConfirmation sets showOrgAdminContent true for org landlord when multi-user orgs enabled`() {
        val landlord = MockLandlordData.createOrgLandlord()
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(landlord)
        whenever(featureFlagManager.checkFeature(MULTI_USER_ORGANISATIONS)).thenReturn(true)

        mvc
            .get(LANDLORD_REGISTRATION_CONFIRMATION_ROUTE)
            .andExpect {
                status { isOk() }
                model {
                    attribute("showOrgAdminContent", true)
                }
            }
    }

    @Test
    @WithMockUser
    fun `getConfirmation sets showOrgAdminContent false for org landlord when multi-user orgs disabled`() {
        val landlord = MockLandlordData.createOrgLandlord()
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(landlord)
        whenever(featureFlagManager.checkFeature(MULTI_USER_ORGANISATIONS)).thenReturn(false)

        mvc
            .get(LANDLORD_REGISTRATION_CONFIRMATION_ROUTE)
            .andExpect {
                status { isOk() }
                model {
                    attribute("showOrgAdminContent", false)
                }
            }
    }

    @Test
    @WithMockUser
    fun `getConfirmation sets showOrgAdminContent false for individual landlord`() {
        val landlord = MockLandlordData.createIndividualLandlord()
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(landlord)

        mvc
            .get(LANDLORD_REGISTRATION_CONFIRMATION_ROUTE)
            .andExpect {
                status { isOk() }
                model {
                    attribute("showOrgAdminContent", false)
                }
            }
    }

    @Test
    @WithMockUser
    fun `getConfirmation sets isOrganisation true for org landlord`() {
        val landlord = MockLandlordData.createOrgLandlord()
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(landlord)

        mvc
            .get(LANDLORD_REGISTRATION_CONFIRMATION_ROUTE)
            .andExpect {
                status { isOk() }
                model {
                    attribute("isOrganisation", true)
                }
            }
    }

    @Test
    @WithMockUser
    fun `getConfirmation sets isOrganisation false for individual landlord`() {
        val landlord = MockLandlordData.createIndividualLandlord()
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(landlord)

        mvc
            .get(LANDLORD_REGISTRATION_CONFIRMATION_ROUTE)
            .andExpect {
                status { isOk() }
                model {
                    attribute("isOrganisation", false)
                }
            }
    }

    // TODO PDJB-2149: Remove the feature flag checks from these tests and remove mention of the flag in the test names
    @Test
    @WithMockUser
    fun `getConfirmation includes scheduled deactivation date 3 months after landlord creation`() {
        val landlord = MockLandlordData.createIndividualLandlord(createdDate = Instant.parse("2026-08-31T12:00:00Z"))
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(landlord)
        whenever(featureFlagManager.checkFeature(ACTIVE_INACTIVE)).thenReturn(true)

        mvc
            .get(LANDLORD_REGISTRATION_CONFIRMATION_ROUTE)
            .andExpect {
                status { isOk() }
                model {
                    attribute("scheduledDeactivationDate", LocalDate.of(2026, 11, 30))
                }
            }
    }

    @Test
    @WithMockUser
    fun `getConfirmation does not include scheduled deactivation date when active inactive disabled`() {
        val landlord = MockLandlordData.createIndividualLandlord()
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(landlord)
        whenever(featureFlagManager.checkFeature(ACTIVE_INACTIVE)).thenReturn(false)

        mvc
            .get(LANDLORD_REGISTRATION_CONFIRMATION_ROUTE)
            .andExpect {
                status { isOk() }
                model {
                    attributeDoesNotExist("scheduledDeactivationDate")
                }
            }
    }
}
