package uk.gov.communities.prsdb.webapp.controllers

import jakarta.servlet.ServletException
import kotlinx.datetime.toJavaLocalDate
import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.not
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.security.core.context.SecurityContextImpl
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders
import org.springframework.test.web.servlet.result.MockMvcResultMatchers
import org.springframework.web.context.WebApplicationContext
import org.springframework.web.servlet.ModelAndView
import uk.gov.communities.prsdb.webapp.config.MessageSourceConfig
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.ACTIVE_INACTIVE
import uk.gov.communities.prsdb.webapp.constants.CONFIRMATION_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.INDIVIDUAL_PROPERTY_REGISTRATION_SURVEY_URL
import uk.gov.communities.prsdb.webapp.constants.ORG_PROPERTY_REGISTRATION_SURVEY_URL
import uk.gov.communities.prsdb.webapp.constants.PAYMENTS
import uk.gov.communities.prsdb.webapp.constants.PROPERTY_REGISTRATION_NUMBER
import uk.gov.communities.prsdb.webapp.constants.RESUME_PAGE_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.ROLE_INDIVIDUAL_LANDLORD
import uk.gov.communities.prsdb.webapp.constants.ROLE_SYSTEM_OPERATOR
import uk.gov.communities.prsdb.webapp.constants.TASK_LIST_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.enums.FurnishedStatus
import uk.gov.communities.prsdb.webapp.constants.enums.PaymentStatus
import uk.gov.communities.prsdb.webapp.constants.enums.RegistrationNumberType
import uk.gov.communities.prsdb.webapp.constants.enums.RentFrequency
import uk.gov.communities.prsdb.webapp.database.entity.PropertyCompliance
import uk.gov.communities.prsdb.webapp.database.entity.RegistrationNumber
import uk.gov.communities.prsdb.webapp.helpers.CertificateUploadHelper
import uk.gov.communities.prsdb.webapp.helpers.CompleteByDateHelper
import uk.gov.communities.prsdb.webapp.journeys.FormData
import uk.gov.communities.prsdb.webapp.journeys.StepLifecycleOrchestrator
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.PropertyRegistrationJourneyFactory
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps.UploadGasCertStep
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.ProvideMissingDetailsViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.PaymentSummaryViewModel
import uk.gov.communities.prsdb.webapp.services.PaymentService
import uk.gov.communities.prsdb.webapp.services.PropertyComplianceService
import uk.gov.communities.prsdb.webapp.services.PropertyOwnershipService
import uk.gov.communities.prsdb.webapp.services.PropertyRegistrationConfirmationService
import uk.gov.communities.prsdb.webapp.services.UserToLandlordService
import uk.gov.communities.prsdb.webapp.testHelpers.ActingAsLandlordTestHelper.Companion.createOneLoginToken
import uk.gov.communities.prsdb.webapp.testHelpers.ActingAsLandlordTestHelper.Companion.createSession
import uk.gov.communities.prsdb.webapp.testHelpers.CertificateUploadTestHelper.Companion.FORGED_FILE_UPLOAD_ID_FORM_CONTENT
import uk.gov.communities.prsdb.webapp.testHelpers.CertificateUploadTestHelper.Companion.assertFileUploadIdRemovedAndMetadataKept
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData.Companion.createIndividualLandlord
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData.Companion.createOrgLandlord
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData.Companion.createPropertyOwnership
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockPaymentData.Companion.createPayment
import java.math.BigDecimal
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@WebMvcTest(RegisterPropertyController::class)
@Import(MessageSourceConfig::class)
class RegisterPropertyControllerTests(
    @Autowired val webContext: WebApplicationContext,
) : ControllerTest(webContext) {
    @MockitoBean
    private lateinit var propertyRegistrationJourneyFactory: PropertyRegistrationJourneyFactory

    @MockitoBean
    private lateinit var certificateUploadHelper: CertificateUploadHelper

    @MockitoBean
    private lateinit var propertyOwnershipService: PropertyOwnershipService

    @MockitoBean
    private lateinit var propertyConfirmationService: PropertyRegistrationConfirmationService

    @MockitoBean
    private lateinit var propertyComplianceService: PropertyComplianceService

    @MockitoBean
    private lateinit var userToLandlordService: UserToLandlordService

    @MockitoBean
    private lateinit var featureFlagManager: FeatureFlagManager

    @MockitoBean
    private lateinit var paymentService: PaymentService

    @MockitoBean
    private lateinit var stepLifecycleOrchestrator: StepLifecycleOrchestrator.VisitableStepLifecycleOrchestrator

    @Test
    fun `index returns a redirect for unauthenticated user`() {
        mvc.get(RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE).andExpect {
            status { is3xxRedirection() }
        }
    }

    @Test
    @WithMockUser
    fun `index returns 403 for an unauthorised user`() {
        mvc
            .get(RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE)
            .andExpect {
                status { isForbidden() }
            }
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `index redirects a landlord user to the task list`() {
        mvc
            .get(RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE)
            .andExpect {
                status { is3xxRedirection() }
                redirectedUrl("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/$TASK_LIST_PATH_SEGMENT")
            }
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `index passes the withBackUrl parameter on to the task list`() {
        mvc
            .get("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}?withBackUrl=3")
            .andExpect {
                status { is3xxRedirection() }
                redirectedUrl("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/$TASK_LIST_PATH_SEGMENT?withBackUrl=3")
            }
    }

    @Test
    fun `visiting the acting-as-landlord property registration route as a system operator redirects to the task list`() {
        // Arrange
        val session =
            createSession(
                SecurityContextImpl(createOneLoginToken("system-operator-user-id", ROLE_SYSTEM_OPERATOR)),
                actingAsUserId = "landlord-user-id",
            )
        whenever(userRolesService.getLandlordRolesForSubjectId("landlord-user-id")).thenReturn(listOf(ROLE_INDIVIDUAL_LANDLORD))

        // Act, Assert
        mvc.get(RegisterPropertyController.ACTING_AS_LANDLORD_PROPERTY_REGISTRATION_ROUTE) { this.session = session }.andExpect {
            status { is3xxRedirection() }
            redirectedUrl("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/$TASK_LIST_PATH_SEGMENT")
        }
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `postJourneyData removes any fileUploadId from the submitted form data before dispatching`() {
        whenever(propertyRegistrationJourneyFactory.createJourneySteps())
            .thenReturn(mapOf(UploadGasCertStep.ROUTE_SEGMENT to stepLifecycleOrchestrator))
        whenever(stepLifecycleOrchestrator.postStepModelAndView(any()))
            .thenReturn(ModelAndView("redirect:any-url"))

        mvc
            .post("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/${UploadGasCertStep.ROUTE_SEGMENT}") {
                contentType = MediaType.APPLICATION_FORM_URLENCODED
                content = FORGED_FILE_UPLOAD_ID_FORM_CONTENT
                with(csrf())
            }.andExpect {
                status { is3xxRedirection() }
            }

        val formDataCaptor = argumentCaptor<FormData>()
        verify(stepLifecycleOrchestrator).postStepModelAndView(formDataCaptor.capture())
        assertFileUploadIdRemovedAndMetadataKept(formDataCaptor.firstValue)
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `getConfirmation returns 200 with correct model attributes for an occupied property with incomplete compliance`() {
        val propertyRegistrationNumber = 0L
        val propertyOwnership =
            createPropertyOwnership(
                registrationNumber = RegistrationNumber(RegistrationNumberType.PROPERTY, propertyRegistrationNumber),
                currentNumTenants = 2,
                currentNumHouseholds = 1,
                numberOfBedrooms = 1,
                furnishedStatus = FurnishedStatus.FURNISHED,
                rentFrequency = RentFrequency.MONTHLY,
                rentAmount = BigDecimal("1000"),
            )

        val expectedPrn =
            RegistrationNumberDataModel
                .fromRegistrationNumber(propertyOwnership.registrationNumber)
                .toString()
        val expectedCompleteByDate =
            CompleteByDateHelper
                .getIncompletePropertyCompleteByDateFromCreatedDate(propertyOwnership.createdDate)
                .toJavaLocalDate()
                .format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK))

        whenever(propertyConfirmationService.getLastPrnRegisteredThisSession()).thenReturn(propertyRegistrationNumber)
        whenever(propertyOwnershipService.retrievePropertyOwnership(propertyRegistrationNumber)).thenReturn(propertyOwnership)
        whenever(propertyComplianceService.getComplianceForPropertyOrNull(propertyOwnership.id)).thenReturn(null)
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(createIndividualLandlord())
        whenever(propertyOwnershipService.getPropertyCountForLandlord(any())).thenReturn(1)

        mvc
            .perform(
                MockMvcRequestBuilders
                    .get("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/$CONFIRMATION_PATH_SEGMENT")
                    .sessionAttr(PROPERTY_REGISTRATION_NUMBER, propertyRegistrationNumber),
            ).andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect(MockMvcResultMatchers.view().name("registerPropertyConfirmation"))
            .andExpect(MockMvcResultMatchers.model().attribute("prn", expectedPrn))
            .andExpect(MockMvcResultMatchers.model().attribute("actionRequiredForCompliance", true))
            .andExpect(MockMvcResultMatchers.model().attribute("completeByDate", expectedCompleteByDate))
            .andExpect(MockMvcResultMatchers.model().attributeExists("addressParts"))
            .andExpect(MockMvcResultMatchers.model().attribute("landlordDashboardUrl", LandlordController.LANDLORD_DASHBOARD_URL))
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `getConfirmation shows missing tenancy details when compliance record is absent`() {
        val propertyRegistrationNumber = 0L
        val propertyOwnership =
            createPropertyOwnership(
                registrationNumber = RegistrationNumber(RegistrationNumberType.PROPERTY, propertyRegistrationNumber),
                isOccupied = true,
                tenancyProvideLater = true,
            )

        whenever(propertyConfirmationService.getLastPrnRegisteredThisSession()).thenReturn(propertyRegistrationNumber)
        whenever(propertyOwnershipService.retrievePropertyOwnership(propertyRegistrationNumber)).thenReturn(propertyOwnership)
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(createIndividualLandlord())
        val expectedCompleteByDate =
            CompleteByDateHelper
                .getIncompletePropertyCompleteByDateFromCreatedDate(propertyOwnership.createdDate)
                .toJavaLocalDate()
                .format(DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK))

        whenever(propertyOwnershipService.getPropertyCountForLandlord(any())).thenReturn(1)
        mvc
            .perform(
                MockMvcRequestBuilders
                    .get("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/$CONFIRMATION_PATH_SEGMENT")
                    .sessionAttr(PROPERTY_REGISTRATION_NUMBER, propertyRegistrationNumber),
            ).andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect(MockMvcResultMatchers.view().name("registerPropertyConfirmation"))
            .andExpect(
                MockMvcResultMatchers.model().attribute(
                    "provideMissingDetailsViewModel",
                    ProvideMissingDetailsViewModel(
                        showGasSafetyCertificate = false,
                        showElectricalSafetyCertificate = false,
                        showEpc = false,
                        showLicensingDetails = false,
                        showTenancyDetails = true,
                    ),
                ),
            ).andExpect(MockMvcResultMatchers.model().attribute("completeByDate", expectedCompleteByDate))
            .andExpect(MockMvcResultMatchers.content().string(not(containsString("What you need to do next"))))
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `getConfirmation includes every selected provide later detail`() {
        val propertyRegistrationNumber = 0L
        val propertyOwnership =
            createPropertyOwnership(
                registrationNumber = RegistrationNumber(RegistrationNumberType.PROPERTY, propertyRegistrationNumber),
                isOccupied = true,
                licenseProvideLater = true,
                tenancyProvideLater = true,
            )
        val compliance =
            mock<PropertyCompliance> {
                on { isGasSafetyCertMissing } doReturn null
                on { epcHasFaults } doReturn false
                on { gasSafetyCertProvideLater } doReturn true
                on { electricalSafetyCertProvideLater } doReturn true
                on { epcProvideLater } doReturn true
            }

        whenever(propertyConfirmationService.getLastPrnRegisteredThisSession()).thenReturn(propertyRegistrationNumber)
        whenever(propertyOwnershipService.retrievePropertyOwnership(propertyRegistrationNumber)).thenReturn(propertyOwnership)
        whenever(propertyComplianceService.getComplianceForPropertyOrNull(propertyOwnership.id)).thenReturn(compliance)
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(createIndividualLandlord())
        whenever(propertyOwnershipService.getPropertyCountForLandlord(any())).thenReturn(1)

        mvc
            .perform(
                MockMvcRequestBuilders
                    .get("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/$CONFIRMATION_PATH_SEGMENT")
                    .sessionAttr(PROPERTY_REGISTRATION_NUMBER, propertyRegistrationNumber),
            ).andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect(
                MockMvcResultMatchers.model().attribute(
                    "provideMissingDetailsViewModel",
                    ProvideMissingDetailsViewModel(
                        showGasSafetyCertificate = true,
                        showElectricalSafetyCertificate = true,
                        showEpc = true,
                        showLicensingDetails = true,
                        showTenancyDetails = true,
                    ),
                ),
            )
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `getConfirmation hides provide missing details section when delegated to letting agent`() {
        val propertyRegistrationNumber = 0L
        val propertyOwnership =
            createPropertyOwnership(
                registrationNumber = RegistrationNumber(RegistrationNumberType.PROPERTY, propertyRegistrationNumber),
                isOccupied = true,
                licenseProvideLater = true,
                tenancyProvideLater = true,
            )
        val compliance =
            mock<PropertyCompliance> {
                on { gasSafetyCertProvideLater } doReturn true
                on { electricalSafetyCertProvideLater } doReturn true
                on { epcProvideLater } doReturn true
            }

        whenever(propertyConfirmationService.getLastPrnRegisteredThisSession()).thenReturn(propertyRegistrationNumber)
        whenever(propertyOwnershipService.retrievePropertyOwnership(propertyRegistrationNumber)).thenReturn(propertyOwnership)
        whenever(propertyComplianceService.getComplianceForPropertyOrNull(propertyOwnership.id)).thenReturn(compliance)
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(createIndividualLandlord())
        whenever(propertyOwnershipService.getPropertyCountForLandlord(any())).thenReturn(1)
        whenever(propertyOwnershipService.hasLettingAgent(propertyOwnership.id)).thenReturn(true)

        mvc
            .perform(
                MockMvcRequestBuilders
                    .get("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/$CONFIRMATION_PATH_SEGMENT")
                    .sessionAttr(PROPERTY_REGISTRATION_NUMBER, propertyRegistrationNumber),
            ).andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect(MockMvcResultMatchers.model().attribute("provideMissingDetailsViewModel", null))
            .andExpect(MockMvcResultMatchers.model().attribute("delegatedToLettingAgent", true))
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `getConfirmation only shows provide later items that were selected`() {
        val propertyRegistrationNumber = 0L
        val propertyOwnership =
            createPropertyOwnership(
                registrationNumber = RegistrationNumber(RegistrationNumberType.PROPERTY, propertyRegistrationNumber),
                isOccupied = true,
                tenancyProvideLater = true,
            )
        val compliance =
            mock<PropertyCompliance> {
                on { gasSafetyCertProvideLater } doReturn false
                on { electricalSafetyCertProvideLater } doReturn false
                on { epcProvideLater } doReturn false
            }

        whenever(propertyConfirmationService.getLastPrnRegisteredThisSession()).thenReturn(propertyRegistrationNumber)
        whenever(propertyOwnershipService.retrievePropertyOwnership(propertyRegistrationNumber)).thenReturn(propertyOwnership)
        whenever(propertyComplianceService.getComplianceForPropertyOrNull(propertyOwnership.id)).thenReturn(compliance)
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(createIndividualLandlord())
        whenever(propertyOwnershipService.getPropertyCountForLandlord(any())).thenReturn(1)

        mvc
            .perform(
                MockMvcRequestBuilders
                    .get("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/$CONFIRMATION_PATH_SEGMENT")
                    .sessionAttr(PROPERTY_REGISTRATION_NUMBER, propertyRegistrationNumber),
            ).andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect(
                MockMvcResultMatchers.model().attribute(
                    "provideMissingDetailsViewModel",
                    ProvideMissingDetailsViewModel(
                        showGasSafetyCertificate = false,
                        showElectricalSafetyCertificate = false,
                        showEpc = false,
                        showLicensingDetails = false,
                        showTenancyDetails = true,
                    ),
                ),
            )
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `getConfirmation returns actionRequiredForCompliance false for an unoccupied property`() {
        val propertyRegistrationNumber = 0L
        val propertyOwnership =
            createPropertyOwnership(
                registrationNumber = RegistrationNumber(RegistrationNumberType.PROPERTY, propertyRegistrationNumber),
            )

        whenever(propertyConfirmationService.getLastPrnRegisteredThisSession()).thenReturn(propertyRegistrationNumber)
        whenever(propertyOwnershipService.retrievePropertyOwnership(propertyRegistrationNumber)).thenReturn(propertyOwnership)
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(createIndividualLandlord())
        whenever(propertyOwnershipService.getPropertyCountForLandlord(any())).thenReturn(1)

        mvc
            .perform(
                MockMvcRequestBuilders
                    .get("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/$CONFIRMATION_PATH_SEGMENT")
                    .sessionAttr(PROPERTY_REGISTRATION_NUMBER, propertyRegistrationNumber),
            ).andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect(MockMvcResultMatchers.view().name("registerPropertyConfirmation"))
            .andExpect(MockMvcResultMatchers.model().attribute("actionRequiredForCompliance", false))
            .andExpect(MockMvcResultMatchers.model().attributeDoesNotExist("completeByDate"))

        verify(propertyComplianceService, never()).getComplianceForPropertyOrNull(propertyOwnership.id)
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `getConfirmation returns actionRequiredForCompliance false for occupied property with complete compliance`() {
        val propertyRegistrationNumber = 0L
        val propertyOwnership =
            createPropertyOwnership(
                registrationNumber = RegistrationNumber(RegistrationNumberType.PROPERTY, propertyRegistrationNumber),
                currentNumTenants = 2,
                currentNumHouseholds = 1,
                numberOfBedrooms = 1,
                furnishedStatus = FurnishedStatus.FURNISHED,
                rentFrequency = RentFrequency.MONTHLY,
                rentAmount = BigDecimal("1000"),
            )

        val compliance =
            mock<PropertyCompliance> {
                on { isGasSafetyCertMissing } doReturn false
                on { epcHasFaults } doReturn false
            }

        whenever(propertyConfirmationService.getLastPrnRegisteredThisSession()).thenReturn(propertyRegistrationNumber)
        whenever(propertyOwnershipService.retrievePropertyOwnership(propertyRegistrationNumber)).thenReturn(propertyOwnership)
        whenever(propertyComplianceService.getComplianceForPropertyOrNull(propertyOwnership.id)).thenReturn(compliance)
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(createIndividualLandlord())
        whenever(propertyOwnershipService.getPropertyCountForLandlord(any())).thenReturn(1)

        mvc
            .perform(
                MockMvcRequestBuilders
                    .get("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/$CONFIRMATION_PATH_SEGMENT")
                    .sessionAttr(PROPERTY_REGISTRATION_NUMBER, propertyRegistrationNumber),
            ).andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect(MockMvcResultMatchers.view().name("registerPropertyConfirmation"))
            .andExpect(MockMvcResultMatchers.model().attribute("actionRequiredForCompliance", false))
            .andExpect(MockMvcResultMatchers.model().attributeDoesNotExist("completeByDate"))
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `getConfirmation returns 400 if there's no property ownership ID in session`() {
        whenever(propertyConfirmationService.getLastPrnRegisteredThisSession()).thenReturn(null)

        mvc
            .get("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/$CONFIRMATION_PATH_SEGMENT")
            .andExpect { status { isBadRequest() } }
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `getConfirmation returns 400 if the property ownership ID in session is not valid`() {
        val propertyRegistrationNumber = 0L

        whenever(propertyConfirmationService.getLastPrnRegisteredThisSession()).thenReturn(propertyRegistrationNumber)
        whenever(propertyOwnershipService.retrievePropertyOwnership(propertyRegistrationNumber)).thenReturn(null)

        mvc
            .perform(
                MockMvcRequestBuilders
                    .get("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/$CONFIRMATION_PATH_SEGMENT")
                    .sessionAttr(PROPERTY_REGISTRATION_NUMBER, propertyRegistrationNumber),
            ).andExpect(MockMvcResultMatchers.status().isBadRequest)
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `getConfirmation includes individual survey URL in the model for individual landlord`() {
        val propertyRegistrationNumber = 0L
        val propertyOwnership =
            createPropertyOwnership(
                registrationNumber = RegistrationNumber(RegistrationNumberType.PROPERTY, propertyRegistrationNumber),
            )

        whenever(propertyConfirmationService.getLastPrnRegisteredThisSession()).thenReturn(propertyRegistrationNumber)
        whenever(propertyOwnershipService.retrievePropertyOwnership(propertyRegistrationNumber)).thenReturn(propertyOwnership)
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(createIndividualLandlord())
        whenever(propertyOwnershipService.getPropertyCountForLandlord(any())).thenReturn(1)

        mvc
            .perform(
                MockMvcRequestBuilders
                    .get("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/$CONFIRMATION_PATH_SEGMENT")
                    .sessionAttr(PROPERTY_REGISTRATION_NUMBER, propertyRegistrationNumber),
            ).andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect(
                MockMvcResultMatchers.model().attribute(
                    "propertyRegistrationSurveyUrl",
                    INDIVIDUAL_PROPERTY_REGISTRATION_SURVEY_URL,
                ),
            )
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `getConfirmation includes org survey URL in the model for org landlord`() {
        val propertyRegistrationNumber = 0L
        val propertyOwnership =
            createPropertyOwnership(
                registrationNumber = RegistrationNumber(RegistrationNumberType.PROPERTY, propertyRegistrationNumber),
            )

        whenever(propertyConfirmationService.getLastPrnRegisteredThisSession()).thenReturn(propertyRegistrationNumber)
        whenever(propertyOwnershipService.retrievePropertyOwnership(propertyRegistrationNumber)).thenReturn(propertyOwnership)
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(createOrgLandlord())
        whenever(propertyOwnershipService.getPropertyCountForLandlord(any())).thenReturn(1)

        mvc
            .perform(
                MockMvcRequestBuilders
                    .get("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/$CONFIRMATION_PATH_SEGMENT")
                    .sessionAttr(PROPERTY_REGISTRATION_NUMBER, propertyRegistrationNumber),
            ).andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect(
                MockMvcResultMatchers.model().attribute(
                    "propertyRegistrationSurveyUrl",
                    ORG_PROPERTY_REGISTRATION_SURVEY_URL,
                ),
            )
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `getConfirmation shows the individual landlord account reactivated section when the landlord was reactivated`() {
        val propertyRegistrationNumber = 0L
        val propertyOwnership =
            createPropertyOwnership(
                registrationNumber = RegistrationNumber(RegistrationNumberType.PROPERTY, propertyRegistrationNumber),
            )

        whenever(featureFlagManager.checkFeature(ACTIVE_INACTIVE)).thenReturn(true)
        whenever(propertyConfirmationService.getLastPrnRegisteredThisSession()).thenReturn(propertyRegistrationNumber)
        whenever(propertyConfirmationService.wasLandlordReactivatedByLastRegistration()).thenReturn(true)
        whenever(propertyOwnershipService.retrievePropertyOwnership(propertyRegistrationNumber)).thenReturn(propertyOwnership)
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(createIndividualLandlord())
        whenever(propertyOwnershipService.getPropertyCountForLandlord(any())).thenReturn(1)

        mvc
            .perform(
                MockMvcRequestBuilders
                    .get("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/$CONFIRMATION_PATH_SEGMENT")
                    .sessionAttr(PROPERTY_REGISTRATION_NUMBER, propertyRegistrationNumber),
            ).andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect(MockMvcResultMatchers.model().attribute("landlordReactivated", true))
            .andExpect(MockMvcResultMatchers.model().attribute("isOrganisationLandlord", false))
            .andExpect(MockMvcResultMatchers.content().string(containsString("Your landlord account is now active.")))
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `getConfirmation shows the organisation landlord account reactivated section when an org landlord was reactivated`() {
        val propertyRegistrationNumber = 0L
        val propertyOwnership =
            createPropertyOwnership(
                registrationNumber = RegistrationNumber(RegistrationNumberType.PROPERTY, propertyRegistrationNumber),
            )

        whenever(featureFlagManager.checkFeature(ACTIVE_INACTIVE)).thenReturn(true)
        whenever(propertyConfirmationService.getLastPrnRegisteredThisSession()).thenReturn(propertyRegistrationNumber)
        whenever(propertyConfirmationService.wasLandlordReactivatedByLastRegistration()).thenReturn(true)
        whenever(propertyOwnershipService.retrievePropertyOwnership(propertyRegistrationNumber)).thenReturn(propertyOwnership)
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(createOrgLandlord())
        whenever(propertyOwnershipService.getPropertyCountForLandlord(any())).thenReturn(1)

        mvc
            .perform(
                MockMvcRequestBuilders
                    .get("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/$CONFIRMATION_PATH_SEGMENT")
                    .sessionAttr(PROPERTY_REGISTRATION_NUMBER, propertyRegistrationNumber),
            ).andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect(MockMvcResultMatchers.model().attribute("landlordReactivated", true))
            .andExpect(MockMvcResultMatchers.model().attribute("isOrganisationLandlord", true))
            .andExpect(
                MockMvcResultMatchers.content().string(containsString("Your organisation’s landlord account is now active.")),
            )
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `getConfirmation does not show the landlord account section when the landlord was not reactivated`() {
        val propertyRegistrationNumber = 0L
        val propertyOwnership =
            createPropertyOwnership(
                registrationNumber = RegistrationNumber(RegistrationNumberType.PROPERTY, propertyRegistrationNumber),
            )

        whenever(featureFlagManager.checkFeature(ACTIVE_INACTIVE)).thenReturn(true)
        whenever(propertyConfirmationService.getLastPrnRegisteredThisSession()).thenReturn(propertyRegistrationNumber)
        whenever(propertyConfirmationService.wasLandlordReactivatedByLastRegistration()).thenReturn(false)
        whenever(propertyOwnershipService.retrievePropertyOwnership(propertyRegistrationNumber)).thenReturn(propertyOwnership)
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(createIndividualLandlord())
        whenever(propertyOwnershipService.getPropertyCountForLandlord(any())).thenReturn(1)

        mvc
            .perform(
                MockMvcRequestBuilders
                    .get("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/$CONFIRMATION_PATH_SEGMENT")
                    .sessionAttr(PROPERTY_REGISTRATION_NUMBER, propertyRegistrationNumber),
            ).andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect(MockMvcResultMatchers.model().attribute("landlordReactivated", false))
            .andExpect(MockMvcResultMatchers.content().string(not(containsString("Your landlord account"))))
    }

    // TODO PDJB-2149: Remove this test when the ACTIVE_INACTIVE flag is removed
    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `getConfirmation does not show the landlord account section when the active inactive feature flag is disabled`() {
        val propertyRegistrationNumber = 0L
        val propertyOwnership =
            createPropertyOwnership(
                registrationNumber = RegistrationNumber(RegistrationNumberType.PROPERTY, propertyRegistrationNumber),
            )

        whenever(featureFlagManager.checkFeature(ACTIVE_INACTIVE)).thenReturn(false)
        whenever(propertyConfirmationService.getLastPrnRegisteredThisSession()).thenReturn(propertyRegistrationNumber)
        whenever(propertyConfirmationService.wasLandlordReactivatedByLastRegistration()).thenReturn(true)
        whenever(propertyOwnershipService.retrievePropertyOwnership(propertyRegistrationNumber)).thenReturn(propertyOwnership)
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(createIndividualLandlord())
        whenever(propertyOwnershipService.getPropertyCountForLandlord(any())).thenReturn(1)

        mvc
            .perform(
                MockMvcRequestBuilders
                    .get("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/$CONFIRMATION_PATH_SEGMENT")
                    .sessionAttr(PROPERTY_REGISTRATION_NUMBER, propertyRegistrationNumber),
            ).andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect(MockMvcResultMatchers.model().attribute("landlordReactivated", false))
            .andExpect(MockMvcResultMatchers.content().string(not(containsString("Your landlord account"))))
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `getResume redirects to task-list with the supplied journey id`() {
        val journeyId = "journey-123"

        mvc
            .get("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/$RESUME_PAGE_PATH_SEGMENT?contextId=$journeyId")
            .andExpect {
                status { is3xxRedirection() }
                redirectedUrl("$TASK_LIST_PATH_SEGMENT?journeyId=$journeyId")
            }
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `getConfirmation returns delegatedToLettingAgent true when delegation exists`() {
        val propertyRegistrationNumber = 0L
        val propertyOwnership =
            createPropertyOwnership(
                registrationNumber = RegistrationNumber(RegistrationNumberType.PROPERTY, propertyRegistrationNumber),
                currentNumTenants = 2,
                currentNumHouseholds = 1,
                numberOfBedrooms = 1,
                furnishedStatus = FurnishedStatus.FURNISHED,
                rentFrequency = RentFrequency.MONTHLY,
                rentAmount = BigDecimal("1000"),
            )

        whenever(propertyConfirmationService.getLastPrnRegisteredThisSession()).thenReturn(propertyRegistrationNumber)
        whenever(propertyOwnershipService.retrievePropertyOwnership(propertyRegistrationNumber)).thenReturn(propertyOwnership)
        whenever(propertyComplianceService.getComplianceForPropertyOrNull(propertyOwnership.id)).thenReturn(null)
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(createIndividualLandlord())
        whenever(propertyOwnershipService.getPropertyCountForLandlord(any())).thenReturn(1)
        whenever(propertyOwnershipService.hasLettingAgent(propertyOwnership.id)).thenReturn(true)

        mvc
            .perform(
                MockMvcRequestBuilders
                    .get("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/$CONFIRMATION_PATH_SEGMENT")
                    .sessionAttr(PROPERTY_REGISTRATION_NUMBER, propertyRegistrationNumber),
            ).andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect(MockMvcResultMatchers.model().attribute("delegatedToLettingAgent", true))
            .andExpect(MockMvcResultMatchers.model().attribute("actionRequiredForCompliance", true))
            .andExpect(MockMvcResultMatchers.model().attributeExists("completeByDate"))
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `getConfirmation returns delegatedToLettingAgent false when no delegation exists`() {
        val propertyRegistrationNumber = 0L
        val propertyOwnership =
            createPropertyOwnership(
                registrationNumber = RegistrationNumber(RegistrationNumberType.PROPERTY, propertyRegistrationNumber),
            )

        whenever(propertyConfirmationService.getLastPrnRegisteredThisSession()).thenReturn(propertyRegistrationNumber)
        whenever(propertyOwnershipService.retrievePropertyOwnership(propertyRegistrationNumber)).thenReturn(propertyOwnership)
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(createIndividualLandlord())
        whenever(propertyOwnershipService.getPropertyCountForLandlord(any())).thenReturn(1)
        whenever(propertyOwnershipService.hasLettingAgent(propertyOwnership.id)).thenReturn(false)

        mvc
            .perform(
                MockMvcRequestBuilders
                    .get("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/$CONFIRMATION_PATH_SEGMENT")
                    .sessionAttr(PROPERTY_REGISTRATION_NUMBER, propertyRegistrationNumber),
            ).andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect(MockMvcResultMatchers.model().attribute("delegatedToLettingAgent", false))
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `getConfirmation includes the payment summary`() {
        val propertyRegistrationNumber = 0L
        val propertyOwnership =
            createPropertyOwnership(
                registrationNumber = RegistrationNumber(RegistrationNumberType.PROPERTY, propertyRegistrationNumber),
                renewalDate = LocalDate.of(2027, 12, 16),
            )
        val payment = createPayment(amountInPence = 61, status = PaymentStatus.SUCCEEDED)

        whenever(propertyConfirmationService.getLastPrnRegisteredThisSession()).thenReturn(propertyRegistrationNumber)
        whenever(propertyOwnershipService.retrievePropertyOwnership(propertyRegistrationNumber)).thenReturn(propertyOwnership)
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(createIndividualLandlord())
        whenever(propertyOwnershipService.getPropertyCountForLandlord(any())).thenReturn(1)
        whenever(featureFlagManager.checkFeature(PAYMENTS)).thenReturn(true)
        whenever(paymentService.getLatestSucceededPaymentForProperty(propertyOwnership)).thenReturn(payment)

        mvc
            .perform(
                MockMvcRequestBuilders
                    .get("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/$CONFIRMATION_PATH_SEGMENT")
                    .sessionAttr(PROPERTY_REGISTRATION_NUMBER, propertyRegistrationNumber),
            ).andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect(
                MockMvcResultMatchers.model().attribute(
                    "paymentSummaryViewModel",
                    PaymentSummaryViewModel.from(payment, LocalDate.of(2027, 12, 16)),
                ),
            )
    }

    // TODO PDJB-1734: Remove this test when we remove the PAYMENTS flag
    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `getConfirmation does not include the payment summary when payments is disabled`() {
        val propertyRegistrationNumber = 0L
        val propertyOwnership =
            createPropertyOwnership(
                registrationNumber = RegistrationNumber(RegistrationNumberType.PROPERTY, propertyRegistrationNumber),
            )

        whenever(propertyConfirmationService.getLastPrnRegisteredThisSession()).thenReturn(propertyRegistrationNumber)
        whenever(propertyOwnershipService.retrievePropertyOwnership(propertyRegistrationNumber)).thenReturn(propertyOwnership)
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(createIndividualLandlord())
        whenever(propertyOwnershipService.getPropertyCountForLandlord(any())).thenReturn(1)
        whenever(featureFlagManager.checkFeature(PAYMENTS)).thenReturn(false)

        mvc
            .perform(
                MockMvcRequestBuilders
                    .get("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/$CONFIRMATION_PATH_SEGMENT")
                    .sessionAttr(PROPERTY_REGISTRATION_NUMBER, propertyRegistrationNumber),
            ).andExpect(MockMvcResultMatchers.status().isOk)
            .andExpect(MockMvcResultMatchers.model().attributeDoesNotExist("paymentSummaryViewModel"))

        verify(paymentService, never()).getLatestSucceededPaymentForProperty(any())
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `getConfirmation throws when the property has no succeeded payment`() {
        val propertyRegistrationNumber = 0L
        val propertyOwnership =
            createPropertyOwnership(
                registrationNumber = RegistrationNumber(RegistrationNumberType.PROPERTY, propertyRegistrationNumber),
            )

        whenever(propertyConfirmationService.getLastPrnRegisteredThisSession()).thenReturn(propertyRegistrationNumber)
        whenever(propertyOwnershipService.retrievePropertyOwnership(propertyRegistrationNumber)).thenReturn(propertyOwnership)
        whenever(userToLandlordService.getCurrentLandlordForUser()).thenReturn(createIndividualLandlord())
        whenever(propertyOwnershipService.getPropertyCountForLandlord(any())).thenReturn(1)
        whenever(featureFlagManager.checkFeature(PAYMENTS)).thenReturn(true)
        whenever(paymentService.getLatestSucceededPaymentForProperty(propertyOwnership)).thenReturn(null)

        assertThrows<ServletException> {
            mvc.perform(
                MockMvcRequestBuilders
                    .get("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/$CONFIRMATION_PATH_SEGMENT")
                    .sessionAttr(PROPERTY_REGISTRATION_NUMBER, propertyRegistrationNumber),
            )
        }
    }
}
