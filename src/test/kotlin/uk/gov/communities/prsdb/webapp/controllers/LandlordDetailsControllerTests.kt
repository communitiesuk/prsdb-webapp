package uk.gov.communities.prsdb.webapp.controllers

import org.hamcrest.Matchers
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.mockito.kotlin.any
import org.mockito.kotlin.anyOrNull
import org.mockito.kotlin.eq
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.get
import org.springframework.web.context.WebApplicationContext
import uk.gov.communities.prsdb.webapp.config.MessageSourceConfig
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.ACTIVE_INACTIVE
import uk.gov.communities.prsdb.webapp.constants.ACTIVE_PROPERTIES_FRAGMENT
import uk.gov.communities.prsdb.webapp.constants.DEACTIVATED_PROPERTIES_FRAGMENT
import uk.gov.communities.prsdb.webapp.constants.MULTI_USER_ORGANISATIONS
import uk.gov.communities.prsdb.webapp.constants.REGISTERED_PROPERTIES_FRAGMENT
import uk.gov.communities.prsdb.webapp.constants.ROLE_INDIVIDUAL_LANDLORD
import uk.gov.communities.prsdb.webapp.constants.SYSTEM_OPERATOR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.enums.OrganisationalLandlordUserRole
import uk.gov.communities.prsdb.webapp.constants.enums.PageViewRecordType
import uk.gov.communities.prsdb.webapp.controllers.ActingAsLandlordController.Companion.getActAsLandlordPath
import uk.gov.communities.prsdb.webapp.controllers.SystemOperatorDashboardController.Companion.SYSTEM_OPERATOR_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.database.entity.IndividualLandlord
import uk.gov.communities.prsdb.webapp.models.dataModels.EntityLastModifiedBy
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.DeactivatedPropertyLandlordViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.InactiveLandlordNotificationBannerViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.LandlordViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.OrgLandlordViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.OrganisationalLandlordContactsViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryCardViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryListRowActionsViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryListRowViewModel
import uk.gov.communities.prsdb.webapp.services.ActingAsLandlordService
import uk.gov.communities.prsdb.webapp.services.LandlordService
import uk.gov.communities.prsdb.webapp.services.OrganisationPermissionsProvider
import uk.gov.communities.prsdb.webapp.services.PageViewAuditService
import uk.gov.communities.prsdb.webapp.services.PropertyOwnershipService
import uk.gov.communities.prsdb.webapp.services.UserToLandlordService
import uk.gov.communities.prsdb.webapp.services.UsersIncompletePropertyService
import uk.gov.communities.prsdb.webapp.testHelpers.ActingAsLandlordTestHelper.Companion.createActingSession
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@WebMvcTest(LandlordDetailsController::class)
@Import(MessageSourceConfig::class)
class LandlordDetailsControllerTests(
    @Autowired val webContext: WebApplicationContext,
) : ControllerTest(webContext) {
    @MockitoBean
    private lateinit var landlordService: LandlordService

    @MockitoBean
    private lateinit var propertyOwnershipService: PropertyOwnershipService

    @MockitoBean
    private lateinit var userToLandlordService: UserToLandlordService

    @MockitoBean
    private lateinit var organisationPermissionsProvider: OrganisationPermissionsProvider

    @MockitoBean
    private lateinit var usersIncompletePropertyService: UsersIncompletePropertyService

    // TODO PDJB-2149: Remove this mock when the ACTIVE_INACTIVE feature flag is removed
    @MockitoBean
    private lateinit var featureFlagManager: FeatureFlagManager

    @MockitoBean
    private lateinit var actingAsLandlordService: ActingAsLandlordService

    @MockitoBean
    private lateinit var pageViewAuditService: PageViewAuditService

    @BeforeEach
    fun stubLastModifiedBy() {
        whenever(landlordService.getLastModifiedBy(any())).thenAnswer {
            EntityLastModifiedBy.Landlord(it.getArgument<IndividualLandlord>(0).name)
        }
    }

    @Nested
    inner class GetUserLandlordDetailsTests {
        @Test
        fun `getUserLandlordDetails returns a redirect for an unauthenticated user`() {
            mvc.get(LandlordDetailsController.LANDLORD_DETAILS_FOR_LANDLORD_ROUTE).andExpect {
                status { is3xxRedirection() }
            }
        }

        @Test
        @WithMockUser
        fun `getUserLandlordDetails returns 403 for an unauthorized user`() {
            mvc.get(LandlordDetailsController.LANDLORD_DETAILS_FOR_LANDLORD_ROUTE).andExpect {
                status { isForbidden() }
            }
        }

        // TODO PDJB-2149: Update to stub ACTIVE_PROPERTIES_FRAGMENT when the ACTIVE_INACTIVE feature flag is removed
        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getUserLandlordDetails returns 200 with the current view for a valid request from a landlord`() {
            val landlord = MockLandlordData.createIndividualLandlord()
            whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(landlord)
            whenever(
                propertyOwnershipService.getActivePropertiesForLandlordUser(
                    landlord,
                    currentUrlFragment = REGISTERED_PROPERTIES_FRAGMENT,
                ),
            ).thenReturn(emptyList())

            mvc.get(LandlordDetailsController.LANDLORD_DETAILS_FOR_LANDLORD_ROUTE).andExpect {
                status { isOk() }
                view { name("individualLandlordDetailsView") }
                model { attributeExists("landlord") }
            }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getUserLandlordDetails records a landlord view of the current landlord`() {
            val landlord = MockLandlordData.createIndividualLandlord()
            whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(landlord)
            whenever(
                propertyOwnershipService.getActivePropertiesForLandlordUser(
                    landlord,
                    currentUrlFragment = REGISTERED_PROPERTIES_FRAGMENT,
                ),
            ).thenReturn(emptyList())

            mvc.get(LandlordDetailsController.LANDLORD_DETAILS_FOR_LANDLORD_ROUTE).andExpect {
                status { isOk() }
            }

            verify(pageViewAuditService).recordLandlordView(PageViewRecordType.LANDLORD, landlord.id)
        }

        @Test
        fun `getUserLandlordDetails returns the landlord view to a system operator acting as the landlord`() {
            val landlord = MockLandlordData.createIndividualLandlord()
            whenever(userRolesService.getLandlordRolesForSubjectId(LANDLORD_USER_ID)).thenReturn(listOf(ROLE_INDIVIDUAL_LANDLORD))
            whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(landlord)
            whenever(
                propertyOwnershipService.getActivePropertiesForLandlordUser(
                    landlord,
                    currentUrlFragment = REGISTERED_PROPERTIES_FRAGMENT,
                ),
            ).thenReturn(emptyList())

            mvc
                .get("/$SYSTEM_OPERATOR_PATH_SEGMENT${LandlordDetailsController.LANDLORD_DETAILS_FOR_LANDLORD_ROUTE}") {
                    session = createActingSession(SYSTEM_OPERATOR_USER_ID, LANDLORD_USER_ID)
                }.andExpect {
                    status { isOk() }
                    view { name("individualLandlordDetailsView") }
                }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getUserLandlordDetails adds active and deactivated properties attributes`() {
            // TODO PDJB-2149: Remove this stub when the ACTIVE_INACTIVE feature flag is removed
            whenever(featureFlagManager.checkFeature(ACTIVE_INACTIVE)).thenReturn(true)
            val landlord = MockLandlordData.createIndividualLandlord()
            val deactivatedProperties =
                listOf(DeactivatedPropertyLandlordViewModel("6 Mythical Place", "P-XXXX-XXXX", "/landlord/property/6"))
            whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(landlord)
            whenever(
                propertyOwnershipService.getActivePropertiesForLandlordUser(
                    landlord,
                    currentUrlFragment = ACTIVE_PROPERTIES_FRAGMENT,
                ),
            ).thenReturn(emptyList())
            whenever(
                propertyOwnershipService.getDeactivatedPropertiesForLandlordUser(
                    landlord,
                    currentUrlFragment = DEACTIVATED_PROPERTIES_FRAGMENT,
                ),
            ).thenReturn(deactivatedProperties)

            mvc.get(LandlordDetailsController.LANDLORD_DETAILS_FOR_LANDLORD_ROUTE).andExpect {
                status { isOk() }
                model {
                    attribute("isActiveInactiveEnabled", true)
                    attribute("activePropertiesTabId", ACTIVE_PROPERTIES_FRAGMENT)
                    attribute("deactivatedPropertiesTabId", DEACTIVATED_PROPERTIES_FRAGMENT)
                    attribute("deactivatedPropertiesList", deactivatedProperties)
                    attribute("activePropertiesList", emptyList<Any>())
                }
            }
            verify(backLinkStorageService).storeCurrentUrlReturningKey(ACTIVE_PROPERTIES_FRAGMENT)
        }

        // TODO PDJB-2149: Delete this test when the ACTIVE_INACTIVE feature flag is removed
        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getUserLandlordDetails keeps the registered properties attributes when ACTIVE_INACTIVE is disabled`() {
            whenever(featureFlagManager.checkFeature(ACTIVE_INACTIVE)).thenReturn(false)
            val landlord = MockLandlordData.createIndividualLandlord()
            whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(landlord)
            whenever(
                propertyOwnershipService.getActivePropertiesForLandlordUser(
                    landlord,
                    currentUrlFragment = REGISTERED_PROPERTIES_FRAGMENT,
                ),
            ).thenReturn(emptyList())

            mvc.get(LandlordDetailsController.LANDLORD_DETAILS_FOR_LANDLORD_ROUTE).andExpect {
                status { isOk() }
                model {
                    attribute("isActiveInactiveEnabled", false)
                    attribute("registeredPropertiesTabId", REGISTERED_PROPERTIES_FRAGMENT)
                    attributeDoesNotExist("deactivatedPropertiesList", "activePropertiesTabId", "deactivatedPropertiesTabId")
                }
            }
            verify(propertyOwnershipService, never()).getDeactivatedPropertiesForLandlordUser(any(), anyOrNull())
            verify(backLinkStorageService).storeCurrentUrlReturningKey(REGISTERED_PROPERTIES_FRAGMENT)
        }

        // TODO PDJB-2149: Update to stub ACTIVE_PROPERTIES_FRAGMENT and assert activePropertiesTabId when the
        //  ACTIVE_INACTIVE feature flag is removed
        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getUserLandlordDetails returns the org details view with shell attributes for an organisation landlord`() {
            val orgLandlord = MockLandlordData.createOrgLandlord()
            whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(orgLandlord)
            whenever(
                propertyOwnershipService.getActivePropertiesForLandlordUser(
                    orgLandlord,
                    currentUrlFragment = REGISTERED_PROPERTIES_FRAGMENT,
                ),
            ).thenReturn(emptyList())

            mvc.get(LandlordDetailsController.LANDLORD_DETAILS_FOR_LANDLORD_ROUTE).andExpect {
                status { isOk() }
                view { name("orgLandlordDetailsView") }
                model {
                    attributeDoesNotExist("deleteLandlordRecordUrl")
                    attribute("registeredPropertiesTabId", REGISTERED_PROPERTIES_FRAGMENT)
                    attribute("isLandlordView", true)
                    attributeExists(
                        "orgLandlord",
                        "orgLandlordContacts",
                        "activePropertiesList",
                        "registerPropertyUrl",
                        "backUrl",
                    )
                }
            }
        }

        // TODO PDJB-2149: Update to stub ACTIVE_PROPERTIES_FRAGMENT when the ACTIVE_INACTIVE feature flag is removed
        @Test
        @WithMockUser(roles = ["ORG_ADMIN"])
        fun `getUserLandlordDetails shows change links and the delete link for an org admin`() {
            val orgLandlord = MockLandlordData.createOrgLandlord(registrantRole = OrganisationalLandlordUserRole.ADMIN)
            whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(orgLandlord)
            whenever(
                propertyOwnershipService.getActivePropertiesForLandlordUser(
                    orgLandlord,
                    currentUrlFragment = REGISTERED_PROPERTIES_FRAGMENT,
                ),
            ).thenReturn(emptyList())
            whenever(organisationPermissionsProvider.canCurrentUserPerformOrgAdminActions()).thenReturn(true)

            mvc.get(LandlordDetailsController.LANDLORD_DETAILS_FOR_LANDLORD_ROUTE).andExpect {
                status { isOk() }
                view { name("orgLandlordDetailsView") }
                model {
                    attributeExists("deleteLandlordRecordUrl")
                    attribute(
                        "orgLandlord",
                        Matchers.hasProperty<OrgLandlordViewModel>(
                            "organisationDetails",
                            Matchers.hasItem(
                                Matchers.hasProperty<SummaryListRowViewModel>("hasActions", Matchers.`is`(true)),
                            ),
                        ),
                    )
                    attribute(
                        "orgLandlordContacts",
                        Matchers.hasProperty<OrganisationalLandlordContactsViewModel>(
                            "mainContactCard",
                            Matchers.hasProperty<SummaryCardViewModel>("actions", Matchers.not(Matchers.empty<Any>())),
                        ),
                    )
                }
            }
        }

        // TODO PDJB-2149: Update to stub ACTIVE_PROPERTIES_FRAGMENT when the ACTIVE_INACTIVE feature flag is removed
        @Test
        @WithMockUser(roles = ["ORG_EDITOR"])
        fun `getUserLandlordDetails hides change links and the delete link for an org editor`() {
            val orgLandlord = MockLandlordData.createOrgLandlord(registrantRole = OrganisationalLandlordUserRole.EDITOR)
            whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(orgLandlord)
            whenever(
                propertyOwnershipService.getActivePropertiesForLandlordUser(
                    orgLandlord,
                    currentUrlFragment = REGISTERED_PROPERTIES_FRAGMENT,
                ),
            ).thenReturn(emptyList())
            whenever(organisationPermissionsProvider.canCurrentUserPerformOrgAdminActions()).thenReturn(false)

            mvc.get(LandlordDetailsController.LANDLORD_DETAILS_FOR_LANDLORD_ROUTE).andExpect {
                status { isOk() }
                view { name("orgLandlordDetailsView") }
                model {
                    attributeDoesNotExist("deleteLandlordRecordUrl")
                    attribute(
                        "orgLandlord",
                        Matchers.hasProperty<OrgLandlordViewModel>(
                            "organisationDetails",
                            Matchers.everyItem(
                                Matchers.hasProperty<SummaryListRowViewModel>("hasActions", Matchers.`is`(false)),
                            ),
                        ),
                    )
                    attribute(
                        "orgLandlordContacts",
                        Matchers.hasProperty<OrganisationalLandlordContactsViewModel>(
                            "mainContactCard",
                            Matchers.hasProperty<SummaryCardViewModel>("actions", Matchers.empty<Any>()),
                        ),
                    )
                    attribute(
                        "orgLandlordContacts",
                        Matchers.hasProperty<OrganisationalLandlordContactsViewModel>(
                            "showGoverningBodyMembersLink",
                            Matchers.`is`(false),
                        ),
                    )
                }
            }
        }

        // TODO PDJB-2149: Delete this test when the ACTIVE_INACTIVE feature flag is removed
        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getUserLandlordDetails does not add a delete record url for an individual landlord when ACTIVE_INACTIVE is enabled`() {
            // Arrange
            whenever(featureFlagManager.checkFeature(ACTIVE_INACTIVE)).thenReturn(true)
            val landlord = MockLandlordData.createIndividualLandlord()
            whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(landlord)
            whenever(
                propertyOwnershipService.getActivePropertiesForLandlordUser(
                    landlord,
                    currentUrlFragment = ACTIVE_PROPERTIES_FRAGMENT,
                ),
            ).thenReturn(emptyList())
            whenever(
                propertyOwnershipService.getDeactivatedPropertiesForLandlordUser(
                    landlord,
                    currentUrlFragment = DEACTIVATED_PROPERTIES_FRAGMENT,
                ),
            ).thenReturn(emptyList())

            // Act, Assert
            mvc.get(LandlordDetailsController.LANDLORD_DETAILS_FOR_LANDLORD_ROUTE).andExpect {
                status { isOk() }
                model {
                    attributeDoesNotExist("deleteLandlordRecordUrl")
                }
            }
        }

        // TODO PDJB-2149: Delete this test when the ACTIVE_INACTIVE feature flag is removed
        @Test
        @WithMockUser(roles = ["ORG_ADMIN"])
        fun `getUserLandlordDetails hides the delete link for an org admin when ACTIVE_INACTIVE is enabled`() {
            // Arrange
            whenever(featureFlagManager.checkFeature(ACTIVE_INACTIVE)).thenReturn(true)
            val orgLandlord = MockLandlordData.createOrgLandlord(registrantRole = OrganisationalLandlordUserRole.ADMIN)
            whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(orgLandlord)
            whenever(
                propertyOwnershipService.getActivePropertiesForLandlordUser(
                    orgLandlord,
                    currentUrlFragment = ACTIVE_PROPERTIES_FRAGMENT,
                ),
            ).thenReturn(emptyList())
            whenever(
                propertyOwnershipService.getDeactivatedPropertiesForLandlordUser(
                    orgLandlord,
                    currentUrlFragment = DEACTIVATED_PROPERTIES_FRAGMENT,
                ),
            ).thenReturn(emptyList())
            whenever(organisationPermissionsProvider.canCurrentUserPerformOrgAdminActions()).thenReturn(true)

            // Act, Assert
            mvc.get(LandlordDetailsController.LANDLORD_DETAILS_FOR_LANDLORD_ROUTE).andExpect {
                status { isOk() }
                view { name("orgLandlordDetailsView") }
                model {
                    attributeDoesNotExist("deleteLandlordRecordUrl")
                }
            }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getUserLandlordDetails hides change links and shows the inactive banner for an inactive individual landlord`() {
            // TODO PDJB-2149: Remove this stub when the ACTIVE_INACTIVE feature flag is removed
            whenever(featureFlagManager.checkFeature(ACTIVE_INACTIVE)).thenReturn(true)
            val landlord = MockLandlordData.createIndividualLandlord().apply { deactivate(LocalDate.of(2026, 1, 1)) }
            whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(landlord)
            whenever(landlordActiveStatusService.isLandlordInactive(landlord)).thenReturn(true)
            whenever(
                propertyOwnershipService.getActivePropertiesForLandlordUser(
                    landlord,
                    currentUrlFragment = ACTIVE_PROPERTIES_FRAGMENT,
                ),
            ).thenReturn(emptyList())

            mvc.get(LandlordDetailsController.LANDLORD_DETAILS_FOR_LANDLORD_ROUTE).andExpect {
                status { isOk() }
                model {
                    attributeExists("inactiveLandlordNotificationBannerViewModel")
                    attribute(
                        "landlord",
                        Matchers.hasProperty<LandlordViewModel>(
                            "personalDetails",
                            Matchers.everyItem(
                                Matchers.hasProperty<SummaryListRowViewModel>("hasActions", Matchers.`is`(false)),
                            ),
                        ),
                    )
                }
            }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getUserLandlordDetails shows change links and no inactive banner for an active landlord`() {
            // TODO PDJB-2149: Remove this stub when the ACTIVE_INACTIVE feature flag is removed
            whenever(featureFlagManager.checkFeature(ACTIVE_INACTIVE)).thenReturn(true)
            val landlord = MockLandlordData.createIndividualLandlord()
            whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(landlord)
            whenever(
                propertyOwnershipService.getActivePropertiesForLandlordUser(
                    landlord,
                    currentUrlFragment = ACTIVE_PROPERTIES_FRAGMENT,
                ),
            ).thenReturn(emptyList())

            mvc.get(LandlordDetailsController.LANDLORD_DETAILS_FOR_LANDLORD_ROUTE).andExpect {
                status { isOk() }
                model {
                    attributeDoesNotExist(
                        "inactiveLandlordNotificationBannerViewModel",
                        "deactivatedPropertiesUrl",
                        "viewIncompletePropertiesUrl",
                    )
                    attribute(
                        "landlord",
                        Matchers.hasProperty<LandlordViewModel>(
                            "personalDetails",
                            Matchers.hasItem(
                                Matchers.hasProperty<SummaryListRowViewModel>("hasActions", Matchers.`is`(true)),
                            ),
                        ),
                    )
                }
            }
        }

        @Test
        @WithMockUser(roles = ["ORG_ADMIN"])
        fun `getUserLandlordDetails hides change links for an inactive org landlord admin`() {
            // TODO PDJB-2149: Remove this stub when the ACTIVE_INACTIVE feature flag is removed
            whenever(featureFlagManager.checkFeature(ACTIVE_INACTIVE)).thenReturn(true)
            val orgLandlord =
                MockLandlordData
                    .createOrgLandlord(registrantRole = OrganisationalLandlordUserRole.ADMIN)
                    .apply { deactivate(LocalDate.of(2026, 1, 1)) }
            whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(orgLandlord)
            whenever(landlordActiveStatusService.isLandlordInactive(orgLandlord)).thenReturn(true)
            whenever(
                propertyOwnershipService.getActivePropertiesForLandlordUser(
                    orgLandlord,
                    currentUrlFragment = ACTIVE_PROPERTIES_FRAGMENT,
                ),
            ).thenReturn(emptyList())
            whenever(organisationPermissionsProvider.canCurrentUserPerformOrgAdminActions()).thenReturn(true)

            mvc.get(LandlordDetailsController.LANDLORD_DETAILS_FOR_LANDLORD_ROUTE).andExpect {
                status { isOk() }
                view { name("orgLandlordDetailsView") }
                model {
                    attributeExists("inactiveLandlordNotificationBannerViewModel")
                    attribute(
                        "orgLandlord",
                        Matchers.hasProperty<OrgLandlordViewModel>(
                            "organisationDetails",
                            Matchers.everyItem(
                                Matchers.hasProperty<SummaryListRowViewModel>("hasActions", Matchers.`is`(false)),
                            ),
                        ),
                    )
                    attribute(
                        "orgLandlordContacts",
                        Matchers.hasProperty<OrganisationalLandlordContactsViewModel>(
                            "mainContactCard",
                            Matchers.hasProperty<SummaryCardViewModel>("actions", Matchers.empty<Any>()),
                        ),
                    )
                    attribute(
                        "orgLandlordContacts",
                        Matchers.hasProperty<OrganisationalLandlordContactsViewModel>(
                            "showGoverningBodyMembersLink",
                            Matchers.`is`(false),
                        ),
                    )
                }
            }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getUserLandlordDetails adds the inactive landlord banner attributes for an inactive landlord`() {
            // TODO PDJB-2149: Remove this stub when the ACTIVE_INACTIVE feature flag is removed
            whenever(featureFlagManager.checkFeature(ACTIVE_INACTIVE)).thenReturn(true)
            val landlord = MockLandlordData.createIndividualLandlord().apply { deactivate(LocalDate.of(2026, 1, 1)) }
            whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(landlord)
            whenever(landlordActiveStatusService.isLandlordInactive(landlord)).thenReturn(true)
            whenever(
                propertyOwnershipService.getActivePropertiesForLandlordUser(
                    landlord,
                    currentUrlFragment = ACTIVE_PROPERTIES_FRAGMENT,
                ),
            ).thenReturn(emptyList())
            whenever(propertyOwnershipService.doesLandlordHaveDeactivatedProperties(landlord)).thenReturn(true)
            whenever(usersIncompletePropertyService.getCurrentUsersIncompletePropertiesCount()).thenReturn(2)

            val result =
                mvc
                    .get(LandlordDetailsController.LANDLORD_DETAILS_FOR_LANDLORD_ROUTE)
                    .andExpect {
                        status { isOk() }
                        model {
                            attribute(
                                "deactivatedPropertiesUrl",
                                "${LandlordDetailsController.LANDLORD_DETAILS_FOR_LANDLORD_ROUTE}#$DEACTIVATED_PROPERTIES_FRAGMENT",
                            )
                            attribute("viewIncompletePropertiesUrl", LandlordController.INCOMPLETE_PROPERTIES_URL)
                            attributeExists("registerPropertyUrl")
                        }
                    }.andReturn()

            val bannerViewModel =
                result.modelAndView?.model?.get("inactiveLandlordNotificationBannerViewModel")
                    as InactiveLandlordNotificationBannerViewModel
            assertFalse(bannerViewModel.isOrganisation)
            assertTrue(bannerViewModel.hasDeactivatedProperties)
            assertTrue(bannerViewModel.hasIncompleteProperties)
        }

        @Test
        @WithMockUser(roles = ["ORG_ADMIN"])
        fun `getUserLandlordDetails uses the organisation banner for an inactive org landlord with no other properties`() {
            // TODO PDJB-2149: Remove this stub when the ACTIVE_INACTIVE feature flag is removed
            whenever(featureFlagManager.checkFeature(ACTIVE_INACTIVE)).thenReturn(true)
            val orgLandlord = MockLandlordData.createOrgLandlord().apply { deactivate(LocalDate.of(2026, 1, 1)) }
            whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(orgLandlord)
            whenever(landlordActiveStatusService.isLandlordInactive(orgLandlord)).thenReturn(true)
            whenever(
                propertyOwnershipService.getActivePropertiesForLandlordUser(
                    orgLandlord,
                    currentUrlFragment = ACTIVE_PROPERTIES_FRAGMENT,
                ),
            ).thenReturn(emptyList())
            whenever(propertyOwnershipService.doesLandlordHaveDeactivatedProperties(orgLandlord)).thenReturn(false)
            whenever(usersIncompletePropertyService.getCurrentUsersIncompletePropertiesCount()).thenReturn(0)

            val result =
                mvc
                    .get(LandlordDetailsController.LANDLORD_DETAILS_FOR_LANDLORD_ROUTE)
                    .andExpect { status { isOk() } }
                    .andReturn()

            val bannerViewModel =
                result.modelAndView?.model?.get("inactiveLandlordNotificationBannerViewModel")
                    as InactiveLandlordNotificationBannerViewModel
            assertTrue(bannerViewModel.isOrganisation)
            assertFalse(bannerViewModel.hasDeactivatedProperties)
            assertFalse(bannerViewModel.hasIncompleteProperties)
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getUserLandlordDetails is not blocked by the inactive landlord interceptor for an inactive landlord`() {
            // TODO PDJB-2149: Remove this stub when the ACTIVE_INACTIVE feature flag is removed
            whenever(featureFlagManager.checkFeature(ACTIVE_INACTIVE)).thenReturn(true)
            val landlord = MockLandlordData.createIndividualLandlord().apply { deactivate(LocalDate.of(2026, 1, 1)) }
            whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(landlord)
            whenever(landlordActiveStatusService.isLandlordInactive(landlord)).thenReturn(true)
            whenever(landlordActiveStatusService.isCurrentLandlordInactive()).thenReturn(true)
            whenever(
                propertyOwnershipService.getActivePropertiesForLandlordUser(
                    landlord,
                    currentUrlFragment = ACTIVE_PROPERTIES_FRAGMENT,
                ),
            ).thenReturn(emptyList())

            mvc.get(LandlordDetailsController.LANDLORD_DETAILS_FOR_LANDLORD_ROUTE).andExpect {
                status { isOk() }
            }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getUserLandlordDetails does not show the system operator notes row to an individual landlord`() {
            val landlord = MockLandlordData.createIndividualLandlord()
            landlord.updateSystemOperatorNotes("Some notes")
            whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(landlord)

            val result = mvc.get(LandlordDetailsController.LANDLORD_DETAILS_FOR_LANDLORD_ROUTE).andReturn()

            val rows = (result.modelAndView?.model?.get("landlord") as LandlordViewModel).personalDetails
            assertTrue(rows.none { it.fieldHeading == "systemOperator.notes.key" })
        }

        @Test
        @WithMockUser(roles = ["ORG_ADMIN"])
        fun `getUserLandlordDetails does not show the system operator notes row to an organisation landlord`() {
            val orgLandlord = MockLandlordData.createOrgLandlord(registrantRole = OrganisationalLandlordUserRole.ADMIN)
            orgLandlord.updateSystemOperatorNotes("Some notes")
            whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(orgLandlord)

            val result = mvc.get(LandlordDetailsController.LANDLORD_DETAILS_FOR_LANDLORD_ROUTE).andReturn()

            val rows = (result.modelAndView?.model?.get("orgLandlord") as OrgLandlordViewModel).organisationDetails
            assertTrue(rows.none { it.fieldHeading == "systemOperator.notes.key" })
        }
    }

    @Nested
    inner class GetLandlordDetailsAsLcUserTests {
        private val landlord = MockLandlordData.createIndividualLandlord()

        @BeforeEach
        fun setUp() {
            whenever(landlordService.retrieveLandlordById(landlord.id)).thenReturn(landlord)
            whenever(
                propertyOwnershipService.getRegisteredPropertiesForLandlord(
                    landlord.id,
                    currentUrlFragment = REGISTERED_PROPERTIES_FRAGMENT,
                ),
            ).thenReturn(emptyList())
        }

        @Test
        fun `getLandlordDetails returns a redirect for an unauthenticated user`() {
            mvc.get(LandlordDetailsController.getLandlordDetailsForLocalCouncilUserPath(landlord.id)).andExpect {
                status { is3xxRedirection() }
            }
        }

        @Test
        @WithMockUser
        fun `getLandlordDetails returns 403 for an unauthorized user`() {
            mvc.get(LandlordDetailsController.getLandlordDetailsForLocalCouncilUserPath(landlord.id)).andExpect {
                status { isForbidden() }
            }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getLandlordDetails returns 200 for a valid request from an LC user`() {
            mvc.get(LandlordDetailsController.getLandlordDetailsForLocalCouncilUserPath(landlord.id)).andExpect {
                status { isOk() }
                view { name("localCouncilLandlordDetailsView") }
                model { attributeExists("landlord") }
            }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getLandlordDetails shows a back link to the root page for an LC user`() {
            mvc.get(LandlordDetailsController.getLandlordDetailsForLocalCouncilUserPath(landlord.id)).andExpect {
                model { attribute("backUrl", "/") }
            }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getLandlordDetails returns 404 when the landlord does not exist`() {
            val unknownLandlordId = landlord.id + 1
            whenever(landlordService.retrieveLandlordById(unknownLandlordId)).thenReturn(null)

            mvc.get(LandlordDetailsController.getLandlordDetailsForLocalCouncilUserPath(unknownLandlordId)).andExpect {
                status { isNotFound() }
            }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_ADMIN"])
        fun `getLandlordDetails returns 200 for a valid request from an LC admin`() {
            mvc.get(LandlordDetailsController.getLandlordDetailsForLocalCouncilUserPath(landlord.id)).andExpect {
                status { isOk() }
                model { attributeExists("landlord") }
            }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getLandlordDetails does not add the act as landlord URL for an LC user`() {
            whenever(actingAsLandlordService.canActAsLandlord(landlord)).thenReturn(true)

            mvc.get(LandlordDetailsController.getLandlordDetailsForLocalCouncilUserPath(landlord.id)).andExpect {
                model { attributeDoesNotExist("actAsLandlordUrl") }
            }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getLandlordDetails shows the system operator wording when a system operator made the latest change`() {
            whenever(landlordService.getLastModifiedBy(landlord)).thenReturn(EntityLastModifiedBy.SystemOperator)

            mvc.get(LandlordDetailsController.getLandlordDetailsForLocalCouncilUserPath(landlord.id)).andExpect {
                model {
                    attribute("lastModifiedBySystemOperator", true)
                    attributeDoesNotExist("lastModifiedByLandlordName")
                }
            }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getLandlordDetails shows the name of the landlord who made the latest change`() {
            whenever(landlordService.getLastModifiedBy(landlord)).thenReturn(EntityLastModifiedBy.Landlord("Joint Landlord"))

            mvc.get(LandlordDetailsController.getLandlordDetailsForLocalCouncilUserPath(landlord.id)).andExpect {
                model {
                    attribute("lastModifiedByLandlordName", "Joint Landlord")
                    attributeDoesNotExist("lastModifiedBySystemOperator")
                }
            }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getLandlordDetails does not show the system operator notes row to local council users`() {
            landlord.updateSystemOperatorNotes("Some notes")

            val result = mvc.get(LandlordDetailsController.getLandlordDetailsForLocalCouncilUserPath(landlord.id)).andReturn()

            val rows = (result.modelAndView?.model?.get("landlord") as LandlordViewModel).personalDetails
            assertTrue(rows.none { it.fieldHeading == "systemOperator.notes.key" })
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getLandlordDetails records a local council user view of the landlord`() {
            mvc.get(LandlordDetailsController.getLandlordDetailsForLocalCouncilUserPath(landlord.id)).andExpect {
                status { isOk() }
            }

            verify(pageViewAuditService).recordLocalCouncilUserView(PageViewRecordType.LANDLORD, landlord.id)
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getLandlordDetails does not record a view when the landlord does not exist`() {
            val unknownLandlordId = landlord.id + 1
            whenever(landlordService.retrieveLandlordById(unknownLandlordId)).thenReturn(null)

            mvc.get(LandlordDetailsController.getLandlordDetailsForLocalCouncilUserPath(unknownLandlordId)).andExpect {
                status { isNotFound() }
            }

            verify(pageViewAuditService, never()).recordLocalCouncilUserView(any(), any())
        }
    }

    @Nested
    inner class GetOrgLandlordDetailsAsLcUserTests {
        private val orgLandlord = MockLandlordData.createOrgLandlord()

        @BeforeEach
        fun setUp() {
            whenever(landlordService.retrieveLandlordById(orgLandlord.id)).thenReturn(orgLandlord)
            whenever(
                propertyOwnershipService.getRegisteredPropertiesForLandlord(
                    orgLandlord.id,
                    currentUrlFragment = REGISTERED_PROPERTIES_FRAGMENT,
                ),
            ).thenReturn(emptyList())
            // TODO PDJB-1828: Remove this stub when the MULTI_USER_ORGANISATIONS feature flag is removed
            whenever(featureFlagManager.checkFeature(MULTI_USER_ORGANISATIONS)).thenReturn(true)
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getLandlordDetails returns the LC org details view for an organisation landlord`() {
            mvc.get(LandlordDetailsController.getLandlordDetailsForLocalCouncilUserPath(orgLandlord.id)).andExpect {
                status { isOk() }
                view { name("orgLandlordDetailsView") }
                model {
                    attribute("registeredPropertiesTabId", REGISTERED_PROPERTIES_FRAGMENT)
                    attribute("isLandlordView", false)
                    attributeExists("orgLandlord", "orgLandlordContacts", "registeredPropertiesList", "backUrl")
                    attributeDoesNotExist("deleteLandlordRecordUrl", "lastModifiedDate")
                }
            }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_ADMIN"])
        fun `getLandlordDetails returns the LC org details view for an LC admin`() {
            mvc.get(LandlordDetailsController.getLandlordDetailsForLocalCouncilUserPath(orgLandlord.id)).andExpect {
                status { isOk() }
                view { name("orgLandlordDetailsView") }
            }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getLandlordDetails does not add the team members URL for local council users`() {
            mvc.get(LandlordDetailsController.getLandlordDetailsForLocalCouncilUserPath(orgLandlord.id)).andExpect {
                model { attributeDoesNotExist("teamMembersUrl") }
            }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
        fun `getLandlordDetails does not show the system operator notes row to local council users for an organisation landlord`() {
            orgLandlord.updateSystemOperatorNotes("Some notes")

            val result = mvc.get(LandlordDetailsController.getLandlordDetailsForLocalCouncilUserPath(orgLandlord.id)).andReturn()

            val rows = (result.modelAndView?.model?.get("orgLandlord") as OrgLandlordViewModel).organisationDetails
            assertTrue(rows.none { it.fieldHeading == "systemOperator.notes.key" })
        }
    }

    @Nested
    inner class GetLandlordDetailsAsSystemOperatorTests {
        private val individualLandlordId = 1L
        private val orgLandlordId = 2L
        private val unknownLandlordId = 3L
        private val individualLandlord = MockLandlordData.createIndividualLandlord()

        @BeforeEach
        fun setUp() {
            whenever(landlordService.retrieveLandlordById(individualLandlordId)).thenReturn(individualLandlord)
            whenever(landlordService.retrieveLandlordById(orgLandlordId)).thenReturn(MockLandlordData.createOrgLandlord())
            whenever(landlordService.retrieveLandlordById(unknownLandlordId)).thenReturn(null)
            whenever(propertyOwnershipService.getRegisteredPropertiesForLandlord(any(), anyOrNull(), any())).thenReturn(emptyList())
            // TODO PDJB-1828: Remove this stub when the MULTI_USER_ORGANISATIONS feature flag is removed
            whenever(featureFlagManager.checkFeature(MULTI_USER_ORGANISATIONS)).thenReturn(true)
        }

        @Test
        fun `getLandlordDetailsAsSystemOperator returns a redirect for an unauthenticated user`() {
            mvc.get(LandlordDetailsController.getLandlordDetailsForSystemOperatorPath(individualLandlordId)).andExpect {
                status { is3xxRedirection() }
            }
        }

        @Test
        @WithMockUser
        fun `getLandlordDetailsAsSystemOperator returns 403 for an unauthorized user`() {
            mvc.get(LandlordDetailsController.getLandlordDetailsForSystemOperatorPath(individualLandlordId)).andExpect {
                status { isForbidden() }
            }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `getLandlordDetailsAsSystemOperator returns 403 for a landlord`() {
            mvc.get(LandlordDetailsController.getLandlordDetailsForSystemOperatorPath(individualLandlordId)).andExpect {
                status { isForbidden() }
            }
        }

        @Test
        @WithMockUser(roles = ["LOCAL_COUNCIL_USER", "LOCAL_COUNCIL_ADMIN"])
        fun `getLandlordDetailsAsSystemOperator returns 403 for a local council user`() {
            mvc.get(LandlordDetailsController.getLandlordDetailsForSystemOperatorPath(individualLandlordId)).andExpect {
                status { isForbidden() }
            }
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getLandlordDetailsAsSystemOperator returns the LC view with a back link to the SO dashboard for an individual landlord`() {
            mvc.get(LandlordDetailsController.getLandlordDetailsForSystemOperatorPath(individualLandlordId)).andExpect {
                status { isOk() }
                view { name("localCouncilLandlordDetailsView") }
                model {
                    attributeExists("landlord", "lastModifiedDate", "registeredPropertiesList")
                    attribute("backUrl", SYSTEM_OPERATOR_DASHBOARD_URL)
                }
            }
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getLandlordDetailsAsSystemOperator returns the LC org view with a back link to the SO dashboard for an org landlord`() {
            mvc.get(LandlordDetailsController.getLandlordDetailsForSystemOperatorPath(orgLandlordId)).andExpect {
                status { isOk() }
                view { name("orgLandlordDetailsView") }
                model {
                    attribute("isLandlordView", false)
                    attributeDoesNotExist("deleteLandlordRecordUrl")
                    attribute("backUrl", SYSTEM_OPERATOR_DASHBOARD_URL)
                }
            }
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getLandlordDetailsAsSystemOperator does not add the act as landlord URL for an org landlord`() {
            mvc.get(LandlordDetailsController.getLandlordDetailsForSystemOperatorPath(orgLandlordId)).andExpect {
                model { attributeDoesNotExist("actAsLandlordUrl") }
            }
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getLandlordDetailsAsSystemOperator adds the act as landlord URL when the landlord can be acted as`() {
            whenever(actingAsLandlordService.canActAsLandlord(individualLandlord)).thenReturn(true)

            mvc.get(LandlordDetailsController.getLandlordDetailsForSystemOperatorPath(individualLandlordId)).andExpect {
                model { attribute("actAsLandlordUrl", getActAsLandlordPath(individualLandlord.id)) }
            }
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getLandlordDetailsAsSystemOperator does not add the act as landlord URL when the landlord cannot be acted as`() {
            whenever(actingAsLandlordService.canActAsLandlord(individualLandlord)).thenReturn(false)

            mvc.get(LandlordDetailsController.getLandlordDetailsForSystemOperatorPath(individualLandlordId)).andExpect {
                model { attributeDoesNotExist("actAsLandlordUrl") }
            }
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getLandlordDetailsAsSystemOperator adds the team members URL for an org landlord`() {
            val orgLandlord = MockLandlordData.createOrgLandlord()
            whenever(landlordService.retrieveLandlordById(orgLandlordId)).thenReturn(orgLandlord)

            mvc.get(LandlordDetailsController.getLandlordDetailsForSystemOperatorPath(orgLandlordId)).andExpect {
                model {
                    attribute("teamMembersUrl", SystemOperatorTeamMembersController.getSystemOperatorTeamMembersPath(orgLandlord.id))
                }
            }
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getLandlordDetailsAsSystemOperator shows the system operator wording when a system operator made the latest change`() {
            whenever(landlordService.getLastModifiedBy(individualLandlord)).thenReturn(EntityLastModifiedBy.SystemOperator)

            mvc.get(LandlordDetailsController.getLandlordDetailsForSystemOperatorPath(individualLandlordId)).andExpect {
                model { attribute("lastModifiedBySystemOperator", true) }
            }
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getLandlordDetailsAsSystemOperator shows the name of the landlord who made the latest change`() {
            whenever(landlordService.getLastModifiedBy(individualLandlord)).thenReturn(EntityLastModifiedBy.Landlord("Joint Landlord"))

            mvc.get(LandlordDetailsController.getLandlordDetailsForSystemOperatorPath(individualLandlordId)).andExpect {
                model {
                    attribute("lastModifiedByLandlordName", "Joint Landlord")
                    attributeDoesNotExist("lastModifiedBySystemOperator")
                }
            }
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getLandlordDetailsAsSystemOperator requests property record links to the system operator view`() {
            mvc.get(LandlordDetailsController.getLandlordDetailsForSystemOperatorPath(individualLandlordId)).andExpect {
                status { isOk() }
            }

            verify(propertyOwnershipService).getRegisteredPropertiesForLandlord(
                any(),
                eq(REGISTERED_PROPERTIES_FRAGMENT),
                eq(true),
            )
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getLandlordDetailsAsSystemOperator returns 404 when the landlord does not exist`() {
            mvc.get(LandlordDetailsController.getLandlordDetailsForSystemOperatorPath(unknownLandlordId)).andExpect {
                status { isNotFound() }
            }
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getLandlordDetailsAsSystemOperator records a system operator view of the landlord`() {
            mvc.get(LandlordDetailsController.getLandlordDetailsForSystemOperatorPath(individualLandlordId)).andExpect {
                status { isOk() }
            }

            verify(pageViewAuditService).recordSystemOperatorView(PageViewRecordType.LANDLORD, individualLandlord.id)
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getLandlordDetailsAsSystemOperator does not record a view when the landlord does not exist`() {
            mvc.get(LandlordDetailsController.getLandlordDetailsForSystemOperatorPath(unknownLandlordId)).andExpect {
                status { isNotFound() }
            }

            verify(pageViewAuditService, never()).recordSystemOperatorView(any(), any())
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getLandlordDetailsAsSystemOperator shows not added in the notes row when an individual landlord has no notes`() {
            val landlord = MockLandlordData.createIndividualLandlord()
            whenever(landlordService.retrieveLandlordById(individualLandlordId)).thenReturn(landlord)

            val notesRow = getIndividualLandlordNotesRow()

            assertIsNotesRowWithChangeLink(notesRow, "systemOperator.notes.notAdded", landlord.id)
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getLandlordDetailsAsSystemOperator shows the notes split into lines when an individual landlord has notes`() {
            val landlord = MockLandlordData.createIndividualLandlord()
            landlord.updateSystemOperatorNotes("Line one\nLine two")
            whenever(landlordService.retrieveLandlordById(individualLandlordId)).thenReturn(landlord)

            val notesRow = getIndividualLandlordNotesRow()

            assertIsNotesRowWithChangeLink(notesRow, listOf("Line one", "Line two"), landlord.id)
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getLandlordDetailsAsSystemOperator shows not added in the notes row when an organisational landlord has no notes`() {
            val orgLandlord = MockLandlordData.createOrgLandlord()
            whenever(landlordService.retrieveLandlordById(orgLandlordId)).thenReturn(orgLandlord)

            val notesRow = getOrgLandlordNotesRow()

            assertIsNotesRowWithChangeLink(notesRow, "systemOperator.notes.notAdded", orgLandlord.id)
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getLandlordDetailsAsSystemOperator shows the notes split into lines when an organisational landlord has notes`() {
            val orgLandlord = MockLandlordData.createOrgLandlord()
            orgLandlord.updateSystemOperatorNotes("Line one\nLine two")
            whenever(landlordService.retrieveLandlordById(orgLandlordId)).thenReturn(orgLandlord)

            val notesRow = getOrgLandlordNotesRow()

            assertIsNotesRowWithChangeLink(notesRow, listOf("Line one", "Line two"), orgLandlord.id)
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getLandlordDetailsAsSystemOperator shows the notes row with a change link when an individual landlord is inactive`() {
            // TODO PDJB-2149: Remove this stub when the ACTIVE_INACTIVE feature flag is removed
            whenever(featureFlagManager.checkFeature(ACTIVE_INACTIVE)).thenReturn(true)
            val landlord = MockLandlordData.createIndividualLandlord().apply { deactivate(LocalDate.of(2026, 1, 1)) }
            landlord.updateSystemOperatorNotes("Some notes")
            whenever(landlordService.retrieveLandlordById(individualLandlordId)).thenReturn(landlord)
            whenever(landlordActiveStatusService.isLandlordInactive(landlord)).thenReturn(true)

            val notesRow = getIndividualLandlordNotesRow()

            assertIsNotesRowWithChangeLink(notesRow, listOf("Some notes"), landlord.id)
        }

        @Test
        @WithMockUser(roles = ["SYSTEM_OPERATOR"])
        fun `getLandlordDetailsAsSystemOperator shows the notes row with a change link when an organisational landlord is inactive`() {
            // TODO PDJB-2149: Remove this stub when the ACTIVE_INACTIVE feature flag is removed
            whenever(featureFlagManager.checkFeature(ACTIVE_INACTIVE)).thenReturn(true)
            val orgLandlord = MockLandlordData.createOrgLandlord().apply { deactivate(LocalDate.of(2026, 1, 1)) }
            orgLandlord.updateSystemOperatorNotes("Some notes")
            whenever(landlordService.retrieveLandlordById(orgLandlordId)).thenReturn(orgLandlord)
            whenever(landlordActiveStatusService.isLandlordInactive(orgLandlord)).thenReturn(true)

            val notesRow = getOrgLandlordNotesRow()

            assertIsNotesRowWithChangeLink(notesRow, listOf("Some notes"), orgLandlord.id)
        }

        // TODO PDJB-1828: Remove this nested class when the MULTI_USER_ORGANISATIONS feature flag is removed
        @Nested
        inner class BeforePdjb1210MultiUserOrganisations {
            @BeforeEach
            fun disableMultiUserOrganisations() {
                whenever(featureFlagManager.checkFeature(MULTI_USER_ORGANISATIONS)).thenReturn(false)
            }

            @Test
            @WithMockUser(roles = ["SYSTEM_OPERATOR"])
            fun `getLandlordDetailsAsSystemOperator does not add the team members URL`() {
                mvc.get(LandlordDetailsController.getLandlordDetailsForSystemOperatorPath(orgLandlordId)).andExpect {
                    model { attributeDoesNotExist("teamMembersUrl") }
                }
            }
        }

        private fun getIndividualLandlordNotesRow(): SummaryListRowViewModel {
            val result = mvc.get(LandlordDetailsController.getLandlordDetailsForSystemOperatorPath(individualLandlordId)).andReturn()
            return (result.modelAndView?.model?.get("landlord") as LandlordViewModel).personalDetails.last()
        }

        private fun getOrgLandlordNotesRow(): SummaryListRowViewModel {
            val result = mvc.get(LandlordDetailsController.getLandlordDetailsForSystemOperatorPath(orgLandlordId)).andReturn()
            return (result.modelAndView?.model?.get("orgLandlord") as OrgLandlordViewModel).organisationDetails.last()
        }

        private fun assertIsNotesRowWithChangeLink(
            notesRow: SummaryListRowViewModel,
            expectedValue: Any,
            landlordId: Long,
        ) {
            assertEquals("systemOperator.notes.key", notesRow.fieldHeading)
            assertEquals(expectedValue, notesRow.fieldValue)
            assertEquals(
                listOf(
                    SummaryListRowActionsViewModel(
                        "forms.links.change",
                        UpdateSystemOperatorLandlordNotesController.getUpdateNotesStepPath(landlordId),
                    ),
                ),
                notesRow.actions,
            )
        }
    }

    companion object {
        private const val SYSTEM_OPERATOR_USER_ID = "system-operator-user-id"
        private const val LANDLORD_USER_ID = "landlord-user-id"
    }
}
