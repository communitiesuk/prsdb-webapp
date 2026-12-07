package uk.gov.communities.prsdb.webapp.controllers

import jakarta.servlet.ServletException
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.not
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.eq
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.HttpStatus
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.get
import org.springframework.web.context.WebApplicationContext
import org.springframework.web.server.ResponseStatusException
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.ACTIVE_INACTIVE
import uk.gov.communities.prsdb.webapp.constants.ASSOCIATED_PARTIES
import uk.gov.communities.prsdb.webapp.constants.PEOPLE_RESPONSIBLE_FRAGMENT
import uk.gov.communities.prsdb.webapp.constants.ROLE_INDIVIDUAL_LANDLORD
import uk.gov.communities.prsdb.webapp.constants.SYSTEM_OPERATOR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.enums.OwnershipType
import uk.gov.communities.prsdb.webapp.constants.enums.PageViewRecordType
import uk.gov.communities.prsdb.webapp.controllers.LocalCouncilDashboardController.Companion.LOCAL_COUNCIL_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.controllers.SystemOperatorDashboardController.Companion.SYSTEM_OPERATOR_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.database.entity.LettingAgentAccess
import uk.gov.communities.prsdb.webapp.journeys.shared.helpers.FreeholderSummaryCardHelper
import uk.gov.communities.prsdb.webapp.journeys.shared.helpers.PropertyManagerSummaryCardHelper
import uk.gov.communities.prsdb.webapp.journeys.shared.helpers.SuperiorLandlordSummaryCardHelper
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.PropertyDetailsNotificationBannerViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.PropertyDetailsViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.PropertyDetailsViewType
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryCardViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryListRowActionsViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryListRowViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.propertyComplianceViewModels.NotificationBannerViewModelService
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.propertyComplianceViewModels.PropertyComplianceViewModelFactory
import uk.gov.communities.prsdb.webapp.services.JointLandlordInvitationService
import uk.gov.communities.prsdb.webapp.services.PageViewAuditService
import uk.gov.communities.prsdb.webapp.services.PropertyComplianceService
import uk.gov.communities.prsdb.webapp.services.PropertyOwnershipService
import uk.gov.communities.prsdb.webapp.services.UserToLandlordService
import uk.gov.communities.prsdb.webapp.testHelpers.ActingAsLandlordTestHelper.Companion.createActingSession
import uk.gov.communities.prsdb.webapp.testHelpers.builders.PropertyComplianceBuilder
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData.Companion.createAddress
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData.Companion.createFreeholder
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData.Companion.createIndividualLandlord
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData.Companion.createOrgLandlord
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData.Companion.createPropertyManager
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData.Companion.createPropertyOwnership
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData.Companion.createSuperiorLandlord
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockPropertyComplianceData.Companion.statusDerivingService
import java.time.LocalDate
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@WebMvcTest(PropertyDetailsController::class)
class PropertyDetailsControllerTests(
    @Autowired val webContext: WebApplicationContext,
) : ControllerTest(webContext) {
    @MockitoBean
    private lateinit var propertyOwnershipService: PropertyOwnershipService

    @MockitoBean
    private lateinit var freeholderSummaryCardHelper: FreeholderSummaryCardHelper

    @MockitoBean
    private lateinit var superiorLandlordSummaryCardHelper: SuperiorLandlordSummaryCardHelper

    @MockitoBean
    private lateinit var propertyManagerSummaryCardHelper: PropertyManagerSummaryCardHelper

    @MockitoBean
    private lateinit var propertyComplianceService: PropertyComplianceService

    @MockitoBean
    private lateinit var viewModelFactory: PropertyComplianceViewModelFactory

    @MockitoBean
    private lateinit var notificationBannerViewModelService: NotificationBannerViewModelService

    @MockitoBean
    private lateinit var jointLandlordInvitationService: JointLandlordInvitationService

    @MockitoBean
    private lateinit var userToLandlordService: UserToLandlordService

    @MockitoBean
    private lateinit var pageViewAuditService: PageViewAuditService

    // TODO PDJB-2016 and PDJB-2149: remove this mock when the ASSOCIATED_PARTIES and ACTIVE_INACTIVE flags are removed
    @MockitoBean
    private lateinit var featureFlagManager: FeatureFlagManager

    @BeforeEach
    fun setUp() {
        // TODO PDJB-2016: remove this stubbing when the ASSOCIATED_PARTIES feature flag is removed
        whenever(featureFlagManager.checkFeature(ASSOCIATED_PARTIES)).thenReturn(true)
        val propertyCompliance = PropertyComplianceBuilder.createWithInDateCerts()
        val complianceStatus = statusDerivingService.getComplianceStatus(propertyCompliance)
        whenever(propertyComplianceService.getComplianceForPropertyOrNull(any()))
            .thenReturn(propertyCompliance)
        whenever(propertyComplianceService.getComplianceStatus(any()))
            .thenReturn(complianceStatus)
        whenever(
            notificationBannerViewModelService.getPropertyDetailsNotificationBanner(
                anyOrNull(),
                any(),
                any(),
                any(),
                any(),
            ),
        ).thenReturn(
            PropertyDetailsNotificationBannerViewModel.fromState(
                isLandlordView = true,
                isOccupied = false,
                isLicensingProvideLater = false,
                isTenancyProvideLater = false,
                complianceMessages = emptyList(),
            ),
        )
    }

    @Nested
    inner class GetPropertyDetailsLandlordViewTests {
        @BeforeEach
        fun setUpLandlord() {
            whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(createIndividualLandlord())
        }

        @Test
        fun `getPropertyDetails returns a redirect for an unauthenticated user`() {
            mvc.get(PropertyDetailsController.getPropertyDetailsPath(1L)).andExpect {
                status { is3xxRedirection() }
            }
        }

        @Test
        @WithMockUser
        fun `getPropertyDetails returns 403 for an unauthorized user`() {
            mvc.get(PropertyDetailsController.getPropertyDetailsPath(1L)).andExpect {
                status { status { isForbidden() } }
            }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_ADMIN"])
        fun `getPropertyDetails returns 403 for an unauthorized user with local council admin role`() {
            mvc.get(PropertyDetailsController.getPropertyDetailsPath(1L)).andExpect {
                status { status { isForbidden() } }
            }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getPropertyDetails returns 403 for an unauthorized user with local council user role`() {
            mvc.get(PropertyDetailsController.getPropertyDetailsPath(1L)).andExpect {
                status { status { isForbidden() } }
            }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails returns 200 for a valid request from a landlord`() {
            val propertyOwnership = createPropertyOwnership()

            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(
                    propertyOwnership,
                )
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc
                .get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id))
                .andExpect {
                    status { status { isOk() } }
                }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails fetches invitations`() {
            val propertyOwnership = createPropertyOwnership()

            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc
                .get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attributeExists("pendingInvitations") }
                    model { attributeExists("expiredInvitations") }
                }

            verify(jointLandlordInvitationService).getPendingAndExpiredInvitations(propertyOwnership)
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails records a landlord view of the property`() {
            val propertyOwnership = createPropertyOwnership()
            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc.get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id)).andExpect {
                status { isOk() }
            }

            verify(pageViewAuditService).recordLandlordView(PageViewRecordType.PROPERTY, propertyOwnership.id)
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails does not record a view when the current landlord is not authorised for the property`() {
            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(1)))
                .thenThrow(ResponseStatusException(HttpStatus.NOT_FOUND))

            mvc.get(PropertyDetailsController.getPropertyDetailsPath(1L)).andExpect {
                status { isNotFound() }
            }

            verify(pageViewAuditService, never()).recordLandlordView(any(), any())
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails does not record a view when the property has no compliance record`() {
            val propertyOwnership = createPropertyOwnership()
            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(propertyComplianceService.getComplianceForPropertyOrNull(any())).thenReturn(null)

            assertThrows<ServletException> {
                mvc.get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id))
            }

            verify(pageViewAuditService, never()).recordLandlordView(any(), any())
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails does not show the system operator notes row to landlords`() {
            val propertyOwnership = createPropertyOwnership()
            propertyOwnership.updateSystemOperatorNotes("Some notes")
            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            val result = mvc.get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id)).andReturn()

            val rows = (result.modelAndView?.model?.get("propertyDetails") as PropertyDetailsViewModel).registrationDetails
            assertTrue(rows.none { it.fieldHeading == "systemOperator.notes.key" })
        }

        @Test
        fun `getPropertyDetails returns the landlord view to a system operator acting as the landlord`() {
            val propertyOwnership = createPropertyOwnership()
            whenever(userRolesService.getLandlordRolesForSubjectId(LANDLORD_USER_ID)).thenReturn(listOf(ROLE_INDIVIDUAL_LANDLORD))
            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc
                .get("/$SYSTEM_OPERATOR_PATH_SEGMENT${PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id)}") {
                    session = createActingSession(SYSTEM_OPERATOR_USER_ID, LANDLORD_USER_ID)
                }.andExpect {
                    status { isOk() }
                    view { name(PropertyDetailsController.PROPERTY_DETAILS_VIEW) }
                }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails selects the property details view`() {
            val propertyOwnership = createPropertyOwnership()

            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc
                .get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    view { name(PropertyDetailsController.PROPERTY_DETAILS_VIEW) }
                }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails adds cards built from the property's persisted freeholders`() {
            val propertyOwnership = createPropertyOwnership(ownershipType = OwnershipType.LEASEHOLD_ONLY)
            propertyOwnership.freeholders.add(
                createFreeholder(propertyOwnership, name = "Freeholder One", email = "freeholder@example.com"),
            )
            val expectedCards = listOf(SummaryCardViewModel(title = "Freeholder One", summaryList = emptyList()))
            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))
            whenever(
                freeholderSummaryCardHelper.getSummaryCards(
                    propertyOwnership.freeholders,
                    FreeholderSummaryCardHelper.LANDLORD_UNKNOWN_FREEHOLDER_BODY_KEY,
                ),
            )
                .thenReturn(expectedCards)

            mvc
                .get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attribute("freeholderSummaryCards", expectedCards) }
                }

            verify(freeholderSummaryCardHelper)
                .getSummaryCards(propertyOwnership.freeholders, FreeholderSummaryCardHelper.LANDLORD_UNKNOWN_FREEHOLDER_BODY_KEY)
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails adds cards built from the property's persisted superior landlords`() {
            val propertyOwnership = createPropertyOwnership(ownershipType = OwnershipType.SHARE_OF_SOLE_FREEHOLD)
            propertyOwnership.superiorLandlords.add(
                createSuperiorLandlord(propertyOwnership, name = "Superior One", email = "superior@example.com"),
            )
            val expectedCards = listOf(SummaryCardViewModel(title = "Superior One", summaryList = emptyList()))
            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))
            whenever(
                superiorLandlordSummaryCardHelper.getSummaryCards(
                    propertyOwnership.superiorLandlords,
                    SuperiorLandlordSummaryCardHelper.LANDLORD_UNKNOWN_SUPERIOR_LANDLORD_BODY_KEY,
                ),
            )
                .thenReturn(expectedCards)

            mvc
                .get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attribute("superiorLandlordSummaryCards", expectedCards) }
                }

            verify(superiorLandlordSummaryCardHelper)
                .getSummaryCards(
                    propertyOwnership.superiorLandlords,
                    SuperiorLandlordSummaryCardHelper.LANDLORD_UNKNOWN_SUPERIOR_LANDLORD_BODY_KEY,
                )
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails shows correspondence section`() {
            val propertyOwnership =
                createPropertyOwnership(
                    correspondenceEmail = "correspondence@example.com",
                    correspondenceAddress = createAddress("25 Contact Road, Bristol, BS1 2AB"),
                )

            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc
                .get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    content { string(containsString("correspondence@example.com")) }
                    content { string(containsString("25 Contact Road")) }
                    content { string(containsString("Bristol")) }
                    content { string(containsString("BS1 2AB")) }
                }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails shows invite joint landlord button`() {
            val propertyOwnership = createPropertyOwnership()

            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc
                .get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attributeExists("inviteJointLandlordUrl") }
                }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails passes markedJointLandlord false when property is individual`() {
            val propertyOwnership = createPropertyOwnership(markedJointLandlord = false)

            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc
                .get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attribute("markedJointLandlord", false) }
                }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails passes markedJointLandlord true when property is joint`() {
            val propertyOwnership = createPropertyOwnership(markedJointLandlord = true)

            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc
                .get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attribute("markedJointLandlord", true) }
                }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails shows the deactivate link and not the deregister link`() {
            val propertyOwnership = createPropertyOwnership()

            whenever(featureFlagManager.checkFeature(ACTIVE_INACTIVE)).thenReturn(true)
            whenever(propertyOwnershipService.retrievePropertyOwnershipById(propertyOwnership.id)).thenReturn(propertyOwnership)
            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            val deactivatePropertyLink = DeactivatePropertyController.getPropertyDeactivationPath(propertyOwnership.id)
            val deregisterPropertyLink = DeregisterPropertyController.getPropertyDeregistrationPath(propertyOwnership.id)

            mvc
                .get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attribute("isActiveInactiveEnabled", true) }
                    model { attribute("deactivatePropertyLink", deactivatePropertyLink) }
                    content { string(containsString("href=\"$deactivatePropertyLink\"")) }
                    content { string(not(containsString("href=\"$deregisterPropertyLink\""))) }
                }
        }

        // TODO PDJB-2149: Remove this test when the ACTIVE_INACTIVE flag is removed
        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails shows the deregister link and not the deactivate link when ACTIVE_INACTIVE is disabled`() {
            val propertyOwnership = createPropertyOwnership()

            whenever(featureFlagManager.checkFeature(ACTIVE_INACTIVE)).thenReturn(false)
            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            val deactivatePropertyLink = DeactivatePropertyController.getPropertyDeactivationPath(propertyOwnership.id)
            val deregisterPropertyLink = DeregisterPropertyController.getPropertyDeregistrationPath(propertyOwnership.id)

            mvc
                .get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attribute("isActiveInactiveEnabled", false) }
                    content { string(containsString("href=\"$deregisterPropertyLink\"")) }
                    content { string(not(containsString("href=\"$deactivatePropertyLink\""))) }
                }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails shows the deactivation success banner when the flash attribute is present`() {
            val propertyOwnership = createPropertyOwnership()

            whenever(featureFlagManager.checkFeature(ACTIVE_INACTIVE)).thenReturn(true)
            whenever(propertyOwnershipService.retrievePropertyOwnershipById(propertyOwnership.id)).thenReturn(propertyOwnership)
            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc
                .get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id)) {
                    flashAttr("deactivationSuccessBanner", "propertyDetails.deactivationSuccessBanner.propertyDeactivated")
                }.andExpect {
                    status { isOk() }
                    content { string(containsString("id=\"deactivation-success-banner\"")) }
                }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails shows switch to individual inset if the property is marked as JL and there is only one landlord`() {
            val propertyOwnership = createPropertyOwnership(markedJointLandlord = true)

            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc
                .get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model {
                        attribute(
                            "switchToIndividualLink",
                            SwitchToIndividualController.getSwitchToIndividualFirstStepPath(propertyOwnership.id),
                        )
                    }
                }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails does not show switch to individual inset when property is not marked as joint landlord`() {
            val propertyOwnership = createPropertyOwnership(markedJointLandlord = false)

            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc
                .get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attributeDoesNotExist("switchToIndividualLink") }
                }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails does not show switch to individual inset when property has multiple landlords`() {
            val propertyOwnership =
                createPropertyOwnership(
                    markedJointLandlord = true,
                    landlords =
                        mutableSetOf(
                            createIndividualLandlord(name = "Landlord 1"),
                            createIndividualLandlord(name = "Landlord 2"),
                        ),
                )

            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc
                .get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attributeDoesNotExist("switchToIndividualLink") }
                }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails adds landlordSummaryCards to model`() {
            val propertyOwnership = createPropertyOwnership()

            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc
                .get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attributeExists("landlordSummaryCards") }
                    model { attributeExists("landlordCount") }
                }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails adds the property manager card when the property has a property manager`() {
            val propertyManager = createPropertyManager()
            val propertyOwnership = createPropertyOwnership().apply { this.propertyManager = propertyManager }
            val expectedCard = SummaryCardViewModel(title = propertyManager.name, summaryList = emptyList())
            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))
            whenever(propertyManagerSummaryCardHelper.getSummaryCard(propertyManager)).thenReturn(expectedCard)

            mvc
                .get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attribute("propertyManagerSummaryCard", expectedCard) }
                }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails does not add a property manager card when the property has no property manager`() {
            val propertyOwnership = createPropertyOwnership()
            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc
                .get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attributeDoesNotExist("propertyManagerSummaryCard") }
                }
        }

        // TODO PDJB-2016: delete this class when the ASSOCIATED_PARTIES feature flag is removed
        @Nested
        inner class BeforeAssociatedParties {
            @BeforeEach
            fun disableAssociatedParties() {
                whenever(featureFlagManager.checkFeature(ASSOCIATED_PARTIES)).thenReturn(false)
            }

            @Test
            @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
            fun `getPropertyDetails does not add a property manager card`() {
                val propertyOwnership = createPropertyOwnership().apply { propertyManager = createPropertyManager() }
                whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                    .thenReturn(propertyOwnership)
                whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                    .thenReturn(Pair(emptyList(), emptyList()))

                mvc
                    .get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id))
                    .andExpect {
                        status { isOk() }
                        model { attributeDoesNotExist("propertyManagerSummaryCard") }
                    }
            }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails includes correct landlord count`() {
            val landlord1 = createIndividualLandlord(baseUser = MockLandlordData.createPrsdbUser("user-1"))
            val landlord2 = createIndividualLandlord(baseUser = MockLandlordData.createPrsdbUser("user-2"))
            val propertyOwnership = createPropertyOwnership(landlords = mutableSetOf(landlord1, landlord2))

            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc
                .get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attribute("landlordCount", 2) }
                }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails returns 200 for an org landlord`() {
            val orgLandlord = createOrgLandlord()
            val propertyOwnership = createPropertyOwnership(landlords = mutableSetOf(orgLandlord))

            whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(orgLandlord)
            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc
                .get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attributeExists("landlordSummaryCards") }
                }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails returns 200 for a property with mixed individual and org landlords`() {
            val individualLandlord = createIndividualLandlord()
            val orgLandlord = createOrgLandlord()
            val propertyOwnership = createPropertyOwnership(landlords = mutableSetOf(individualLandlord, orgLandlord))

            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc
                .get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attribute("landlordCount", 2) }
                    model { attributeExists("landlordSummaryCards") }
                }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails includes letting agent panel when an agent exists`() {
            val propertyOwnership = createPropertyOwnership(isOccupied = true, tenancyProvideLater = true, hasOccupancyBeenUpdated = true)
            val lettingAgentAccess = LettingAgentAccess(UUID.randomUUID(), "agent@example.com", propertyOwnership)

            whenever(propertyOwnershipService.getLettingAgentAccess(propertyOwnership.id))
                .thenReturn(lettingAgentAccess)
            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc
                .get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attribute("delegatesToLettingAgent", true) }
                    model { attribute("lettingAgentEmail", "agent@example.com") }
                    model { attributeExists("lettingAgentPanelLink") }
                }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails shows delegate panel when no agent assigned`() {
            val propertyOwnership = createPropertyOwnership(isOccupied = true, tenancyProvideLater = true, hasOccupancyBeenUpdated = true)

            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc
                .get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attribute("delegatesToLettingAgent", false) }
                    model { attributeDoesNotExist("lettingAgentEmail") }
                    model { attributeExists("lettingAgentPanelLink") }
                }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails shows the delegate to letting agent link for an occupied property`() {
            val propertyOwnership = createPropertyOwnership(isOccupied = true, tenancyProvideLater = true, hasOccupancyBeenUpdated = true)

            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc.get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id)).andExpect {
                status { isOk() }
                model { attributeExists("lettingAgentPanelLink") }
            }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails does not include letting agent panel link when property is unoccupied`() {
            val propertyOwnership = createPropertyOwnership(isOccupied = false)

            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc
                .get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attribute("propertyIsOccupied", false) }
                    model { attributeDoesNotExist("lettingAgentPanelLink") }
                }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails includes letting agent panel link when property is occupied and not delegated`() {
            val propertyOwnership = createPropertyOwnership(isOccupied = true, tenancyProvideLater = true, hasOccupancyBeenUpdated = true)

            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc
                .get(PropertyDetailsController.getPropertyDetailsPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attribute("propertyIsOccupied", true) }
                    model { attributeExists("lettingAgentPanelLink") }
                }
        }
    }

    @Nested
    inner class GetDeactivatedPropertyDetailsLandlordViewTests {
        private val landlord = createIndividualLandlord()
        private val inactivePropertyOwnership =
            createPropertyOwnership(id = 2, isActive = false, landlords = mutableSetOf(landlord))
        private val path =
            PropertyDetailsController.getPropertyDetailsPath(inactivePropertyOwnership.id)

        @BeforeEach
        fun setUpDeactivated() {
            whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(landlord)
            whenever(featureFlagManager.checkFeature(ACTIVE_INACTIVE)).thenReturn(true)
            whenever(propertyOwnershipService.retrievePropertyOwnershipById(inactivePropertyOwnership.id)).thenReturn(null)
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails returns the deactivated view for an inactive property of the current landlord`() {
            whenever(propertyOwnershipService.getInactivePropertyOwnershipForCurrentLandlord(inactivePropertyOwnership.id))
                .thenReturn(inactivePropertyOwnership)

            mvc.get(path).andExpect {
                status { isOk() }
                view { name(PropertyDetailsController.PROPERTY_DETAILS_VIEW) }
                model { attribute("isDeactivated", true) }
                model { attribute("isLandlordView", true) }
                model {
                    attribute(
                        "reactivatePropertyUrl",
                        ReactivatePropertyController.getPropertyReactivationPath(inactivePropertyOwnership.id),
                    )
                }
                model { attribute("backUrl", LandlordController.LANDLORD_DASHBOARD_URL) }
                model { attributeExists("propertyDetails", "landlordSummaryCards", "landlordCount") }
                model {
                    attributeDoesNotExist(
                        "notificationBanner",
                        "deregisterPropertyLink",
                        "delegatesToLettingAgent",
                        "lettingAgentPanelLink",
                        "inviteJointLandlordUrl",
                        "switchToIndividualLink",
                        "pendingInvitations",
                        "expiredInvitations",
                    )
                }
            }

            verify(viewModelFactory).create(
                any(),
                any(),
                eq(PropertyDetailsViewType.DEACTIVATED_LANDLORD),
                eq(inactivePropertyOwnership.id),
                anyOrNull(),
            )
            verify(propertyOwnershipService, never()).getLettingAgentAccess(any())
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails returns 404 for an inactive property the current landlord does not own`() {
            whenever(propertyOwnershipService.getInactivePropertyOwnershipForCurrentLandlord(inactivePropertyOwnership.id))
                .thenThrow(ResponseStatusException(HttpStatus.NOT_FOUND))

            mvc.get(path).andExpect { status { isNotFound() } }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails records a landlord view of an inactive property`() {
            whenever(propertyOwnershipService.getInactivePropertyOwnershipForCurrentLandlord(inactivePropertyOwnership.id))
                .thenReturn(inactivePropertyOwnership)

            mvc.get(path).andExpect { status { isOk() } }

            verify(pageViewAuditService).recordLandlordView(PageViewRecordType.PROPERTY, inactivePropertyOwnership.id)
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails does not record a view of an inactive property the current landlord does not own`() {
            whenever(propertyOwnershipService.getInactivePropertyOwnershipForCurrentLandlord(inactivePropertyOwnership.id))
                .thenThrow(ResponseStatusException(HttpStatus.NOT_FOUND))

            mvc.get(path).andExpect { status { isNotFound() } }

            verify(pageViewAuditService, never()).recordLandlordView(any(), any())
        }

        // TODO PDJB-2149: Remove this test when the ACTIVE_INACTIVE flag is removed
        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails does not show the deactivated view when the active inactive flag is off`() {
            whenever(featureFlagManager.checkFeature(ACTIVE_INACTIVE)).thenReturn(false)
            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(inactivePropertyOwnership.id))
                .thenThrow(ResponseStatusException(HttpStatus.NOT_FOUND))

            mvc.get(path).andExpect { status { isNotFound() } }

            verify(propertyOwnershipService, never()).getInactivePropertyOwnershipForCurrentLandlord(any())
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetails shows the normal view for an active property`() {
            val activePropertyOwnership = createPropertyOwnership(id = 3, landlords = mutableSetOf(landlord))
            whenever(propertyOwnershipService.retrievePropertyOwnershipById(activePropertyOwnership.id))
                .thenReturn(activePropertyOwnership)
            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(activePropertyOwnership.id))
                .thenReturn(activePropertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(activePropertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc
                .get(PropertyDetailsController.getPropertyDetailsPath(activePropertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attribute("isDeactivated", false) }
                    model { attributeExists("deregisterPropertyLink") }
                }
        }
    }

    @Nested
    inner class GetPropertyDetailsLocalCouncilViewTests {
        @Test
        fun `getPropertyDetailsLocalCouncilView returns a redirect for an unauthenticated user`() {
            mvc.get(PropertyDetailsController.getPropertyDetailsForLocalCouncilUserPath(1L)).andExpect {
                status { is3xxRedirection() }
            }
        }

        @Test
        @WithMockUser
        fun `getPropertyDetailsLocalCouncilView returns 403 for an unauthorized user`() {
            mvc.get(PropertyDetailsController.getPropertyDetailsForLocalCouncilUserPath(1L)).andExpect {
                status { status { isForbidden() } }
            }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetailsLocalCouncilView returns 403 for an unauthorized user with only the landlord role`() {
            mvc.get(PropertyDetailsController.getPropertyDetailsForLocalCouncilUserPath(1L)).andExpect {
                status { status { isForbidden() } }
            }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getPropertyDetailsLocalCouncilView returns 200 for a valid request from an LocalCouncil user`() {
            val propertyOwnership = createPropertyOwnership()

            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(1)))
                .thenReturn(
                    propertyOwnership,
                )
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc.get(PropertyDetailsController.getPropertyDetailsForLocalCouncilUserPath(1L)).andExpect {
                status { status { isOk() } }
            }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getPropertyDetailsLocalCouncilView records a local council user view of the property`() {
            val propertyOwnership = createPropertyOwnership()
            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(1)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc.get(PropertyDetailsController.getPropertyDetailsForLocalCouncilUserPath(1L)).andExpect {
                status { isOk() }
            }

            verify(pageViewAuditService).recordLocalCouncilUserView(PageViewRecordType.PROPERTY, propertyOwnership.id)
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getPropertyDetailsLocalCouncilView does not record a view when the user is not authorised for the property`() {
            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(1)))
                .thenThrow(ResponseStatusException(HttpStatus.NOT_FOUND))

            mvc.get(PropertyDetailsController.getPropertyDetailsForLocalCouncilUserPath(1L)).andExpect {
                status { isNotFound() }
            }

            verify(pageViewAuditService, never()).recordLocalCouncilUserView(any(), any())
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getPropertyDetailsLocalCouncilView does not record a view when the property has no compliance record`() {
            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(1)))
                .thenReturn(createPropertyOwnership())
            whenever(propertyComplianceService.getComplianceForPropertyOrNull(any())).thenReturn(null)

            assertThrows<ServletException> {
                mvc.get(PropertyDetailsController.getPropertyDetailsForLocalCouncilUserPath(1L))
            }

            verify(pageViewAuditService, never()).recordLocalCouncilUserView(any(), any())
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_ADMIN"])
        fun `getPropertyDetailsLocalCouncilView returns 200 for a valid request from an LocalCouncil admin`() {
            val propertyOwnership = createPropertyOwnership()

            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(1)))
                .thenReturn(
                    propertyOwnership,
                )
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc.get(PropertyDetailsController.getPropertyDetailsForLocalCouncilUserPath(1L)).andExpect {
                status { status { isOk() } }
            }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getPropertyDetailsLocalCouncilView fetches invitations`() {
            val propertyOwnership = createPropertyOwnership()

            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(1)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc.get(PropertyDetailsController.getPropertyDetailsForLocalCouncilUserPath(1L)).andExpect {
                status { isOk() }
                model { attributeExists("pendingInvitations") }
                model { attributeExists("expiredInvitations") }
            }

            verify(jointLandlordInvitationService).getPendingAndExpiredInvitations(propertyOwnership)
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getPropertyDetailsLocalCouncilView never shows the delegate to letting agent link`() {
            val propertyOwnership = createPropertyOwnership()

            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(1)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc.get(PropertyDetailsController.getPropertyDetailsForLocalCouncilUserPath(1L)).andExpect {
                status { isOk() }
                model { attributeDoesNotExist("lettingAgentPanelLink") }
            }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getPropertyDetailsLocalCouncilView shows correspondence section`() {
            val propertyOwnership =
                createPropertyOwnership(
                    correspondenceEmail = "correspondence@example.com",
                    correspondenceAddress = createAddress("25 Contact Road, Bristol, BS1 2AB"),
                )

            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(1)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc.get(PropertyDetailsController.getPropertyDetailsForLocalCouncilUserPath(1L)).andExpect {
                status { isOk() }
                content { string(containsString("correspondence@example.com")) }
                content { string(containsString("25 Contact Road")) }
                content { string(containsString("Bristol")) }
                content { string(containsString("BS1 2AB")) }
            }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getPropertyDetailsLocalCouncilView adds cards built from the property's persisted freeholders`() {
            // Arrange
            val propertyOwnership = createPropertyOwnership(ownershipType = OwnershipType.LEASEHOLD_ONLY)
            propertyOwnership.freeholders.add(
                createFreeholder(propertyOwnership, name = "Freeholder One", email = "freeholder@example.com"),
            )
            val expectedCards = listOf(SummaryCardViewModel(title = "Freeholder One", summaryList = emptyList()))
            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))
            whenever(
                freeholderSummaryCardHelper.getSummaryCards(
                    propertyOwnership.freeholders,
                    FreeholderSummaryCardHelper.COUNCIL_UNKNOWN_FREEHOLDER_BODY_KEY,
                ),
            )
                .thenReturn(expectedCards)

            // Act & Assert
            mvc
                .get(PropertyDetailsController.getPropertyDetailsForLocalCouncilUserPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attribute("freeholderSummaryCards", expectedCards) }
                }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getPropertyDetailsLocalCouncilView adds no freeholder cards when the property has no freeholders`() {
            // Arrange
            val propertyOwnership = createPropertyOwnership(ownershipType = OwnershipType.LEASEHOLD_ONLY)
            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))
            whenever(
                freeholderSummaryCardHelper.getSummaryCards(
                    propertyOwnership.freeholders,
                    FreeholderSummaryCardHelper.COUNCIL_UNKNOWN_FREEHOLDER_BODY_KEY,
                ),
            )
                .thenReturn(emptyList())

            // Act & Assert
            mvc
                .get(PropertyDetailsController.getPropertyDetailsForLocalCouncilUserPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attribute("freeholderSummaryCards", emptyList<SummaryCardViewModel>()) }
                }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getPropertyDetailsLocalCouncilView adds cards built from the property's persisted superior landlords`() {
            // Arrange
            val propertyOwnership = createPropertyOwnership(ownershipType = OwnershipType.SHARE_OF_SOLE_FREEHOLD)
            propertyOwnership.superiorLandlords.add(
                createSuperiorLandlord(propertyOwnership, name = "Superior One", email = "superior@example.com"),
            )
            val expectedCards = listOf(SummaryCardViewModel(title = "Superior One", summaryList = emptyList()))
            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))
            whenever(
                superiorLandlordSummaryCardHelper.getSummaryCards(
                    propertyOwnership.superiorLandlords,
                    SuperiorLandlordSummaryCardHelper.COUNCIL_UNKNOWN_SUPERIOR_LANDLORD_BODY_KEY,
                ),
            )
                .thenReturn(expectedCards)

            // Act & Assert
            mvc
                .get(PropertyDetailsController.getPropertyDetailsForLocalCouncilUserPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attribute("superiorLandlordSummaryCards", expectedCards) }
                }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getPropertyDetailsLocalCouncilView adds no superior landlord cards when the property has no superior landlords`() {
            // Arrange
            val propertyOwnership = createPropertyOwnership(ownershipType = OwnershipType.SHARE_OF_SOLE_FREEHOLD)
            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))
            whenever(
                superiorLandlordSummaryCardHelper.getSummaryCards(
                    propertyOwnership.superiorLandlords,
                    SuperiorLandlordSummaryCardHelper.COUNCIL_UNKNOWN_SUPERIOR_LANDLORD_BODY_KEY,
                ),
            )
                .thenReturn(emptyList())

            // Act & Assert
            mvc
                .get(PropertyDetailsController.getPropertyDetailsForLocalCouncilUserPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attribute("superiorLandlordSummaryCards", emptyList<SummaryCardViewModel>()) }
                }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getPropertyDetailsLocalCouncilView adds the property manager card when the property has a property manager`() {
            // Arrange
            val propertyManager = createPropertyManager()
            val propertyOwnership = createPropertyOwnership().apply { this.propertyManager = propertyManager }
            val expectedCard = SummaryCardViewModel(title = propertyManager.name, summaryList = emptyList())
            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))
            whenever(propertyManagerSummaryCardHelper.getSummaryCard(propertyManager)).thenReturn(expectedCard)

            // Act & Assert
            mvc
                .get(PropertyDetailsController.getPropertyDetailsForLocalCouncilUserPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attribute("propertyManagerSummaryCard", expectedCard) }
                }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getPropertyDetailsLocalCouncilView does not add a property manager card when the property has no property manager`() {
            // Arrange
            val propertyOwnership = createPropertyOwnership()
            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            // Act & Assert
            mvc
                .get(PropertyDetailsController.getPropertyDetailsForLocalCouncilUserPath(propertyOwnership.id))
                .andExpect {
                    status { isOk() }
                    model { attributeDoesNotExist("propertyManagerSummaryCard") }
                }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getPropertyDetailsLocalCouncilView links landlord cards to the local council landlord record`() {
            val propertyOwnership = createPropertyOwnership()
            val landlord = propertyOwnership.landlords.first()

            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(1)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc.get(PropertyDetailsController.getPropertyDetailsForLocalCouncilUserPath(1L)).andExpect {
                status { isOk() }
                content {
                    string(containsString(LandlordDetailsController.getLandlordDetailsForLocalCouncilUserPath(landlord.id)))
                }
            }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getPropertyDetailsLocalCouncilView sets the back link to the local council dashboard`() {
            val propertyOwnership = createPropertyOwnership()

            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(1)))
                .thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc.get(PropertyDetailsController.getPropertyDetailsForLocalCouncilUserPath(1L)).andExpect {
                status { isOk() }
                model { attribute("backUrl", LOCAL_COUNCIL_DASHBOARD_URL) }
            }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getPropertyDetailsLocalCouncilView does not show the system operator notes row to local council users`() {
            val propertyOwnership = createPropertyOwnership()
            propertyOwnership.updateSystemOperatorNotes("Some notes")
            whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(1))).thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            val result = mvc.get(PropertyDetailsController.getPropertyDetailsForLocalCouncilUserPath(1L)).andReturn()

            val rows = (result.modelAndView?.model?.get("propertyDetails") as PropertyDetailsViewModel).registrationDetails
            assertTrue(rows.none { it.fieldHeading == "systemOperator.notes.key" })
        }

        // TODO PDJB-2016: delete this class when the ASSOCIATED_PARTIES feature flag is removed
        @Nested
        inner class BeforeAssociatedParties {
            @BeforeEach
            fun disableAssociatedParties() {
                whenever(featureFlagManager.checkFeature(ASSOCIATED_PARTIES)).thenReturn(false)
            }

            @Test
            @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
            fun `getPropertyDetailsLocalCouncilView does not add associated party cards`() {
                // Arrange
                val propertyOwnership =
                    createPropertyOwnership(ownershipType = OwnershipType.LEASEHOLD_ONLY).apply {
                        propertyManager = createPropertyManager()
                    }
                propertyOwnership.freeholders.add(createFreeholder(propertyOwnership))
                propertyOwnership.superiorLandlords.add(createSuperiorLandlord(propertyOwnership))
                whenever(propertyOwnershipService.getPropertyOwnershipIfCurrentUserAuthorized(eq(propertyOwnership.id)))
                    .thenReturn(propertyOwnership)
                whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                    .thenReturn(Pair(emptyList(), emptyList()))

                // Act & Assert
                mvc
                    .get(PropertyDetailsController.getPropertyDetailsForLocalCouncilUserPath(propertyOwnership.id))
                    .andExpect {
                        status { isOk() }
                        model { attributeDoesNotExist("freeholderSummaryCards") }
                        model { attributeDoesNotExist("superiorLandlordSummaryCards") }
                        model { attributeDoesNotExist("propertyManagerSummaryCard") }
                    }
            }
        }
    }

    @Nested
    inner class GetPropertyDetailsSystemOperatorViewTests {
        private val propertyOwnership = createPropertyOwnership()

        @BeforeEach
        fun setUpPropertyOwnership() {
            whenever(propertyOwnershipService.getPropertyOwnershipRegardlessOfActiveStatus(eq(1))).thenReturn(propertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(propertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))
        }

        @Test
        fun `getPropertyDetailsSystemOperatorView returns a redirect for an unauthenticated user`() {
            mvc.get(PropertyDetailsController.getPropertyDetailsForSystemOperatorPath(1L)).andExpect {
                status { is3xxRedirection() }
            }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER", "LOCAL_COUNCIL_ADMIN"])
        fun `getPropertyDetailsSystemOperatorView returns 403 for a local council user`() {
            mvc.get(PropertyDetailsController.getPropertyDetailsForSystemOperatorPath(1L)).andExpect {
                status { isForbidden() }
            }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getPropertyDetailsSystemOperatorView returns 403 for a landlord`() {
            mvc.get(PropertyDetailsController.getPropertyDetailsForSystemOperatorPath(1L)).andExpect {
                status { isForbidden() }
            }
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getPropertyDetailsSystemOperatorView returns the council view of a property in any council`() {
            mvc.get(PropertyDetailsController.getPropertyDetailsForSystemOperatorPath(1L)).andExpect {
                status { isOk() }
                view { name(PropertyDetailsController.PROPERTY_DETAILS_VIEW) }
                model {
                    attribute("isLandlordView", false)
                    attributeExists("propertyDetails", "landlordSummaryCards")
                }
            }

            verify(propertyOwnershipService).getPropertyOwnershipRegardlessOfActiveStatus(1L)
            verify(propertyOwnershipService, never()).getPropertyOwnershipIfCurrentUserAuthorized(any())
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getPropertyDetailsSystemOperatorView shows the deactivated view of an inactive property`() {
            val inactivePropertyOwnership = createPropertyOwnership(id = 2, isActive = false)
            whenever(propertyOwnershipService.getPropertyOwnershipRegardlessOfActiveStatus(2))
                .thenReturn(inactivePropertyOwnership)
            whenever(jointLandlordInvitationService.getPendingAndExpiredInvitations(inactivePropertyOwnership))
                .thenReturn(Pair(emptyList(), emptyList()))

            mvc.get(PropertyDetailsController.getPropertyDetailsForSystemOperatorPath(2L)).andExpect {
                status { isOk() }
                view { name(PropertyDetailsController.PROPERTY_DETAILS_VIEW) }
                model {
                    attribute("isDeactivated", true)
                    attribute("isLandlordView", false)
                    attributeDoesNotExist("notificationBanner", "reactivatePropertyUrl")
                }
                content { string(not(containsString("reactivate-property-panel"))) }
            }
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getPropertyDetailsSystemOperatorView sets the back link to the system operator dashboard`() {
            mvc.get(PropertyDetailsController.getPropertyDetailsForSystemOperatorPath(1L)).andExpect {
                status { isOk() }
                model { attribute("backUrl", SYSTEM_OPERATOR_DASHBOARD_URL) }
            }
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getPropertyDetailsSystemOperatorView links landlord cards to the system operator landlord record`() {
            val landlord = propertyOwnership.landlords.first()

            mvc.get(PropertyDetailsController.getPropertyDetailsForSystemOperatorPath(1L)).andExpect {
                status { isOk() }
                content {
                    string(containsString(LandlordDetailsController.getLandlordDetailsForSystemOperatorPath(landlord.id)))
                    string(not(containsString(LandlordDetailsController.getLandlordDetailsForLocalCouncilUserPath(landlord.id))))
                }
            }
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getPropertyDetailsSystemOperatorView returns 404 when the property is not found`() {
            whenever(propertyOwnershipService.getPropertyOwnershipRegardlessOfActiveStatus(eq(2)))
                .thenThrow(ResponseStatusException(HttpStatus.NOT_FOUND))

            mvc.get(PropertyDetailsController.getPropertyDetailsForSystemOperatorPath(2L)).andExpect {
                status { isNotFound() }
            }
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getPropertyDetailsSystemOperatorView records a system operator view of the property`() {
            mvc.get(PropertyDetailsController.getPropertyDetailsForSystemOperatorPath(1L)).andExpect {
                status { isOk() }
            }

            verify(pageViewAuditService).recordSystemOperatorView(PageViewRecordType.PROPERTY, propertyOwnership.id)
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getPropertyDetailsSystemOperatorView does not record a view when the property is not found`() {
            whenever(propertyOwnershipService.getPropertyOwnershipRegardlessOfActiveStatus(eq(2)))
                .thenThrow(ResponseStatusException(HttpStatus.NOT_FOUND))

            mvc.get(PropertyDetailsController.getPropertyDetailsForSystemOperatorPath(2L)).andExpect {
                status { isNotFound() }
            }

            verify(pageViewAuditService, never()).recordSystemOperatorView(any(), any())
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getPropertyDetailsSystemOperatorView does not record a view when the property has no compliance record`() {
            whenever(propertyComplianceService.getComplianceForPropertyOrNull(any())).thenReturn(null)

            assertThrows<ServletException> {
                mvc.get(PropertyDetailsController.getPropertyDetailsForSystemOperatorPath(1L))
            }

            verify(pageViewAuditService, never()).recordSystemOperatorView(any(), any())
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getPropertyDetailsSystemOperatorView shows not added in the notes row when the property has no notes`() {
            val notesRow = getSystemOperatorNotesRow()

            assertIsNotesRowWithChangeLink(notesRow, "systemOperator.notes.notAdded")
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getPropertyDetailsSystemOperatorView shows the notes split into lines when the property has notes`() {
            propertyOwnership.updateSystemOperatorNotes("Line one\nLine two")

            val notesRow = getSystemOperatorNotesRow()

            assertIsNotesRowWithChangeLink(notesRow, listOf("Line one", "Line two"))
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getPropertyDetailsSystemOperatorView shows the notes row with a change link when the property is inactive`() {
            propertyOwnership.deactivate(LocalDate.of(2026, 1, 1))
            propertyOwnership.updateSystemOperatorNotes("Some notes")

            val notesRow = getSystemOperatorNotesRow()

            assertIsNotesRowWithChangeLink(notesRow, listOf("Some notes"))
        }

        private fun getSystemOperatorNotesRow(): SummaryListRowViewModel {
            val result = mvc.get(PropertyDetailsController.getPropertyDetailsForSystemOperatorPath(1L)).andReturn()
            return (result.modelAndView?.model?.get("propertyDetails") as PropertyDetailsViewModel).registrationDetails.last()
        }

        private fun assertIsNotesRowWithChangeLink(
            notesRow: SummaryListRowViewModel,
            expectedValue: Any,
        ) {
            assertEquals("systemOperator.notes.key", notesRow.fieldHeading)
            assertEquals(expectedValue, notesRow.fieldValue)
            assertEquals(
                listOf(
                    SummaryListRowActionsViewModel(
                        "forms.links.change",
                        UpdateSystemOperatorPropertyNotesController.getUpdateNotesStepPath(propertyOwnership.id),
                    ),
                ),
                notesRow.actions,
            )
        }
    }

    @Nested
    inner class RemoveExpiredInviteTests {
        @Test
        fun `removeExpiredInvite returns a redirect for an unauthenticated user`() {
            mvc.get(PropertyDetailsController.getRemoveExpiredInvitePath(1L, 1L)).andExpect {
                status { is3xxRedirection() }
            }
        }

        @Test
        @WithMockUser
        fun `removeExpiredInvite returns 403 for an unauthorized user`() {
            mvc.get(PropertyDetailsController.getRemoveExpiredInvitePath(1L, 1L)).andExpect {
                status { status { isForbidden() } }
            }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `removeExpiredInvite redirects to property details with flash attribute on success`() {
            mvc.get(PropertyDetailsController.getRemoveExpiredInvitePath(1L, 1L)).andExpect {
                status { is3xxRedirection() }
                flash { attribute("inviteRemoved", true) }
            }

            verify(jointLandlordInvitationService).hideExpiredInvitation(eq(1L))
        }

        @Test
        fun `removeExpiredInvite redirects a system operator acting as a landlord to the acting property details route`() {
            whenever(userRolesService.getLandlordRolesForSubjectId(LANDLORD_USER_ID)).thenReturn(listOf(ROLE_INDIVIDUAL_LANDLORD))

            mvc
                .get("/$SYSTEM_OPERATOR_PATH_SEGMENT${PropertyDetailsController.getRemoveExpiredInvitePath(1L, 1L)}") {
                    session = createActingSession(SYSTEM_OPERATOR_USER_ID, LANDLORD_USER_ID)
                }.andExpect {
                    redirectedUrl(
                        "/$SYSTEM_OPERATOR_PATH_SEGMENT${PropertyDetailsController.getPropertyDetailsPath(1L)}" +
                            "#$PEOPLE_RESPONSIBLE_FRAGMENT",
                    )
                    flash { attribute("inviteRemoved", true) }
                }
        }
    }

    companion object {
        private const val SYSTEM_OPERATOR_USER_ID = "system-operator-user-id"
        private const val LANDLORD_USER_ID = "landlord-user-id"
    }
}
