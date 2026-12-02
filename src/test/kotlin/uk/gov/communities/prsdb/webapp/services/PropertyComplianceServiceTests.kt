package uk.gov.communities.prsdb.webapp.services

import jakarta.persistence.EntityNotFoundException
import kotlinx.datetime.DateTimeUnit.Companion.DAY
import kotlinx.datetime.minus
import kotlinx.datetime.toJavaLocalDate
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Named.named
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments.arguments
import org.junit.jupiter.params.provider.MethodSource
import org.mockito.ArgumentCaptor.captor
import org.mockito.Mock
import org.mockito.Mockito.lenient
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.test.util.ReflectionTestUtils
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.EIC_ISSUE_DATE
import uk.gov.communities.prsdb.webapp.constants.GAS_CERTIFICATE_14_MONTH_EXPIRY
import uk.gov.communities.prsdb.webapp.constants.GAS_SAFETY_CERT_VALIDITY_MONTHS
import uk.gov.communities.prsdb.webapp.constants.PROVIDE_LATER_DEADLINE_DAYS
import uk.gov.communities.prsdb.webapp.constants.enums.CertificateType
import uk.gov.communities.prsdb.webapp.constants.enums.ComplianceCertStatus
import uk.gov.communities.prsdb.webapp.constants.enums.EpcExemptionReason
import uk.gov.communities.prsdb.webapp.constants.enums.FileUploadStatus
import uk.gov.communities.prsdb.webapp.constants.enums.FurnishedStatus
import uk.gov.communities.prsdb.webapp.constants.enums.MeesExemptionReason
import uk.gov.communities.prsdb.webapp.constants.enums.RentFrequency
import uk.gov.communities.prsdb.webapp.database.entity.FileUpload
import uk.gov.communities.prsdb.webapp.database.entity.IndividualLandlord
import uk.gov.communities.prsdb.webapp.database.entity.PropertyCompliance
import uk.gov.communities.prsdb.webapp.database.repository.FileUploadRepository
import uk.gov.communities.prsdb.webapp.database.repository.PropertyComplianceRepository
import uk.gov.communities.prsdb.webapp.database.repository.PropertyOwnershipRepository
import uk.gov.communities.prsdb.webapp.exceptions.PrsdbWebException
import uk.gov.communities.prsdb.webapp.exceptions.UpdateConflictException
import uk.gov.communities.prsdb.webapp.helpers.DateTimeHelper
import uk.gov.communities.prsdb.webapp.models.dataModels.ElectricalSafetyDetailsDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.EpcDetailsDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.GasSafetyDetailsDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.ComplianceUpdateConfirmationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.LettingAgentComplianceUpdateNotificationEmail
import uk.gov.communities.prsdb.webapp.testHelpers.builders.PropertyComplianceBuilder
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockPropertyComplianceData
import java.math.BigDecimal
import java.net.URI
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.collections.listOf

@ExtendWith(MockitoExtension::class)
class PropertyComplianceServiceTests {
    @Mock
    private lateinit var mockPropertyComplianceRepository: PropertyComplianceRepository

    @Mock
    private lateinit var mockPropertyOwnershipRepository: PropertyOwnershipRepository

    @Mock
    private lateinit var mockVirusScanCallbackService: VirusScanCallbackService

    @Mock
    private lateinit var fileUploadRepository: FileUploadRepository

    @Mock
    private lateinit var mockComplianceUpdateConfirmationSender: EmailNotificationService<ComplianceUpdateConfirmationEmail>

    @Mock
    private lateinit var mockLettingAgentComplianceUpdateSender: EmailNotificationService<LettingAgentComplianceUpdateNotificationEmail>

    @Mock
    private lateinit var mockAbsoluteUrlProvider: AbsoluteUrlProvider

    @Mock
    private lateinit var mockUserToLandlordService: UserToLandlordService

    @Mock
    private lateinit var mockPropertyOwnershipService: PropertyOwnershipService

    @Mock
    private lateinit var mockCurrentUserService: CurrentUserService

    // TODO: PDJB-1926 / PDJB-1679: Remove mockFeatureFlagManager once both the 14 month gas expiry and EIC_ISSUE_DATE flags are removed
    @Mock
    private lateinit var mockFeatureFlagManager: FeatureFlagManager

    private lateinit var propertyComplianceService: PropertyComplianceService

    private val propertyOwnershipId = 1L
    private val initialLastModifiedDate = Instant.parse("2025-01-01T00:00:00Z")
    private val loggedInBaseUserId = "logged-in-base-user-id"
    private val mockLoggedInLandlord =
        MockLandlordData.createIndividualLandlord(
            baseUser = MockLandlordData.createPrsdbUser(loggedInBaseUserId),
        )
    private val mockPropertyOwnership =
        MockLandlordData.createPropertyOwnership(landlords = mutableSetOf(mockLoggedInLandlord))
    private val dateFormatter = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK)

    private fun createComplianceWithLastModifiedDate(lastModifiedDate: Instant = initialLastModifiedDate): PropertyCompliance {
        val compliance = MockPropertyComplianceData.createPropertyCompliance(propertyOwnership = mockPropertyOwnership)
        ReflectionTestUtils.setField(compliance, "createdDate", Instant.EPOCH)
        ReflectionTestUtils.setField(compliance, "lastModifiedDate", lastModifiedDate)
        return compliance
    }

    @BeforeEach
    fun setup() {
        propertyComplianceService =
            PropertyComplianceService(
                mockPropertyComplianceRepository,
                mockPropertyOwnershipRepository,
                fileUploadRepository,
                mockVirusScanCallbackService,
                mockComplianceUpdateConfirmationSender,
                mockLettingAgentComplianceUpdateSender,
                mockAbsoluteUrlProvider,
                mockUserToLandlordService,
                mockPropertyOwnershipService,
                mockCurrentUserService,
                AfterPdjb1666EicDateService(),
                mockFeatureFlagManager,
            )
        // TODO: PDJB-1926: Remove this stub
        lenient()
            .`when`(mockFeatureFlagManager.checkFeature(GAS_CERTIFICATE_14_MONTH_EXPIRY))
            .thenReturn(true)
        lenient()
            .`when`(mockAbsoluteUrlProvider.buildLandlordDashboardUri())
            .thenReturn(URI("https://test.example.com"))
        lenient()
            .`when`(
                mockAbsoluteUrlProvider.buildComplianceInformationUri(any<Long>()),
            ).thenReturn(URI("https://test.example.com/compliance"))
    }

    @AfterEach
    fun tearDown() {
        SecurityContextHolder.clearContext()
    }

    private fun setMockPrincipal(landlord: IndividualLandlord = mockLoggedInLandlord) {
        whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(landlord)
        lenient()
            .`when`(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(CurrentUserService.RegisteredUserDetails(name = landlord.name, email = landlord.email))
    }

    @Test
    fun `getComplianceForPropertyOrNull retrieves the compliance record for the given property ownership ID`() {
        val expectedPropertyCompliance = MockPropertyComplianceData.createPropertyCompliance()
        whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(expectedPropertyCompliance.propertyOwnership.id))
            .thenReturn(expectedPropertyCompliance)

        val returnedPropertyCompliance =
            propertyComplianceService.getComplianceForPropertyOrNull(expectedPropertyCompliance.propertyOwnership.id)

        assertEquals(returnedPropertyCompliance, returnedPropertyCompliance)
    }

    @Test
    fun `getComplianceForPropertyOrNull returns null when no compliance record exists for the given property ownership ID`() {
        val propertyOwnershipId = 123L
        whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId)).thenReturn(null)

        val returnedPropertyCompliance = propertyComplianceService.getComplianceForPropertyOrNull(propertyOwnershipId)

        assertNull(returnedPropertyCompliance)
    }

    @Test
    fun `getNumberOfNonCompliantPropertiesForLandlord returns a count of the landlord's non-compliant occupied properties`() {
        // Arrange
        val landlord = MockLandlordData.createIndividualLandlord()
        val nonCompliantProperties =
            listOf(
                PropertyComplianceBuilder.createWithMissingCerts(propertyIsOccupied = true),
                PropertyComplianceBuilder.createWithExpiredCerts(propertyIsOccupied = true),
                PropertyComplianceBuilder.createWithInDateCertsAndLowEpcRating(propertyIsOccupied = true),
            )
        val compliantProperties =
            listOf(
                PropertyComplianceBuilder.createWithInDateCerts(propertyIsOccupied = true),
                PropertyComplianceBuilder.createWithCertExemptions(propertyIsOccupied = true),
            )
        val compliances = nonCompliantProperties + compliantProperties

        whenever(
            mockPropertyComplianceRepository.findAllByPropertyOwnership_OwnershipLinks_Landlord_IdAndPropertyOwnership_IsActiveTrue(
                landlord.id,
            ),
        ).thenReturn(compliances)

        // Act
        val returnedCount = propertyComplianceService.getNumberOfNonCompliantPropertiesForLandlord(landlord)

        // Assert
        assertEquals(nonCompliantProperties.size, returnedCount)
    }

    @Test
    fun `getNumberOfNonCompliantPropertiesForLandlord only includes non-compliant unoccupied properties if they are expired`() {
        // Arrange
        val landlord = MockLandlordData.createIndividualLandlord()
        val nonCompliantProperties =
            listOf(
                PropertyComplianceBuilder.createWithMissingCerts(propertyIsOccupied = false),
                PropertyComplianceBuilder.createWithExpiredCerts(propertyIsOccupied = false),
                PropertyComplianceBuilder.createWithInDateCertsAndLowEpcRating(propertyIsOccupied = false),
            )
        val compliantProperties =
            listOf(
                PropertyComplianceBuilder.createWithInDateCerts(propertyIsOccupied = false),
                PropertyComplianceBuilder.createWithCertExemptions(propertyIsOccupied = false),
            )
        val compliances = nonCompliantProperties + compliantProperties

        whenever(
            mockPropertyComplianceRepository.findAllByPropertyOwnership_OwnershipLinks_Landlord_IdAndPropertyOwnership_IsActiveTrue(
                landlord.id,
            ),
        ).thenReturn(compliances)

        // Act
        val returnedCount = propertyComplianceService.getNumberOfNonCompliantPropertiesForLandlord(landlord)

        // Assert
        assertEquals(1, returnedCount)
    }

    // TODO PDJB-2006: Delete the getNonCompliantPropertiesForLandlord tests when the PROPERTY_REGISTRATION_PHASE_THREE flag is removed
    @Test
    fun `getNonCompliantPropertiesForLandlord returns the landlord's non-compliant occupied properties`() {
        // Arrange
        val landlord = MockLandlordData.createIndividualLandlord()
        val nonCompliantProperties =
            listOf(
                PropertyComplianceBuilder.createWithMissingCerts(propertyIsOccupied = true),
                PropertyComplianceBuilder.createWithExpiredCerts(propertyIsOccupied = true),
                PropertyComplianceBuilder.createWithInDateCertsAndLowEpcRating(propertyIsOccupied = true),
            )
        val compliantProperties =
            listOf(
                PropertyComplianceBuilder.createWithInDateCerts(propertyIsOccupied = true),
                PropertyComplianceBuilder.createWithCertExemptions(propertyIsOccupied = true),
            )
        val compliances = nonCompliantProperties + compliantProperties

        whenever(
            mockPropertyComplianceRepository.findAllByPropertyOwnership_OwnershipLinks_Landlord_IdAndPropertyOwnership_IsActiveTrue(
                landlord.id,
            ),
        ).thenReturn(compliances)

        val expectedNonCompliantProperties =
            nonCompliantProperties.map { propertyComplianceService.getComplianceStatus(it) }

        // Act
        val returnedNonCompliantProperties =
            propertyComplianceService.getNonCompliantPropertiesForLandlord(
                landlord,
                0,
            )

        // Assert
        assertEquals(expectedNonCompliantProperties, returnedNonCompliantProperties.content)
    }

    @Test
    fun `getNonCompliantPropertiesForLandlord returns the only expired non-compliant unoccupied properties`() {
        // Arrange
        val landlord = MockLandlordData.createIndividualLandlord()
        val nonCompliantProperties =
            listOf(
                PropertyComplianceBuilder.createWithMissingCerts(propertyIsOccupied = false),
                PropertyComplianceBuilder.createWithExpiredCerts(propertyIsOccupied = false),
                PropertyComplianceBuilder.createWithInDateCertsAndLowEpcRating(propertyIsOccupied = false),
            )
        val compliantProperties =
            listOf(
                PropertyComplianceBuilder.createWithInDateCerts(propertyIsOccupied = false),
                PropertyComplianceBuilder.createWithCertExemptions(propertyIsOccupied = false),
            )
        val compliances = nonCompliantProperties + compliantProperties

        whenever(
            mockPropertyComplianceRepository.findAllByPropertyOwnership_OwnershipLinks_Landlord_IdAndPropertyOwnership_IsActiveTrue(
                landlord.id,
            ),
        ).thenReturn(compliances)

        val expectedNonCompliantProperties =
            listOf(propertyComplianceService.getComplianceStatus(nonCompliantProperties[1]))

        // Act
        val returnedNonCompliantProperties =
            propertyComplianceService.getNonCompliantPropertiesForLandlord(
                landlord,
                0,
            )

        // Assert
        assertEquals(expectedNonCompliantProperties, returnedNonCompliantProperties.content)
    }

    @Suppress("ktlint:standard:max-line-length")
    @Test
    fun `getNonCompliantPropertiesForLandlord anchors the provide-later deadline to the registration date when the property was occupied since registration`() {
        // Arrange
        val landlord = MockLandlordData.createIndividualLandlord()
        val registrationDate = LocalDate.of(2025, 3, 1)
        val propertyOwnership =
            MockLandlordData.createOccupiedPropertyOwnership(
                createdDate = registrationDate.atStartOfDay(DateTimeHelper.UK_ZONE).toInstant(),
                lastOccupiedDate = registrationDate,
            )
        val compliance =
            PropertyComplianceBuilder()
                .withPropertyOwnership(propertyOwnership)
                .withHasGasSupply()
                .withGasSafetyCertProvideLater()
                .build()

        whenever(
            mockPropertyComplianceRepository.findAllByPropertyOwnership_OwnershipLinks_Landlord_IdAndPropertyOwnership_IsActiveTrue(
                landlord.id,
            ),
        ).thenReturn(listOf(compliance))

        // Act
        val returnedProperties = propertyComplianceService.getNonCompliantPropertiesForLandlord(landlord, 0)

        // Assert
        assertEquals(
            registrationDate.plusDays(PROVIDE_LATER_DEADLINE_DAYS.toLong()),
            returnedProperties.content.single().provideLaterDeadline,
        )
    }

    @Test
    fun `getNonCompliantPropertiesForLandlord leaves the provide-later deadline null when the property was occupied after registration`() {
        // Arrange
        val landlord = MockLandlordData.createIndividualLandlord()
        val registrationDate = LocalDate.of(2025, 3, 1)
        val propertyOwnership =
            MockLandlordData.createOccupiedPropertyOwnership(
                createdDate = registrationDate.atStartOfDay(DateTimeHelper.UK_ZONE).toInstant(),
                lastOccupiedDate = registrationDate.plusDays(30),
            )
        val compliance =
            PropertyComplianceBuilder()
                .withPropertyOwnership(propertyOwnership)
                .withHasGasSupply()
                .withGasSafetyCertProvideLater()
                .build()

        whenever(
            mockPropertyComplianceRepository.findAllByPropertyOwnership_OwnershipLinks_Landlord_IdAndPropertyOwnership_IsActiveTrue(
                landlord.id,
            ),
        ).thenReturn(listOf(compliance))

        // Act
        val returnedProperties = propertyComplianceService.getNonCompliantPropertiesForLandlord(landlord, 0)

        // Assert
        assertNull(returnedProperties.content.single().provideLaterDeadline)
    }

    private fun createOccupiedPropertyOwnership() =
        MockLandlordData.createPropertyOwnership(
            landlords = mutableSetOf(mockLoggedInLandlord),
            currentNumHouseholds = 1,
            currentNumTenants = 1,
            numberOfBedrooms = 2,
            furnishedStatus = FurnishedStatus.FURNISHED,
            rentFrequency = RentFrequency.MONTHLY,
            rentAmount = BigDecimal("1000"),
        )

    @Nested
    inner class SaveRegistrationComplianceData {
        private val mockPropertyOwnership = MockLandlordData.createPropertyOwnership()
        private val registrationNumberValue = 12345L

        @Test
        fun `creates new compliance record and sets all compliance fields correctly`() {
            whenever(mockPropertyOwnershipRepository.findByRegistrationNumber_Number(registrationNumberValue))
                .thenReturn(mockPropertyOwnership)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            val gasCertIssueDate = LocalDate.of(2024, 6, 15)
            val electricalSafetyExpiryDate = LocalDate.of(2029, 3, 20)
            val epcUrl = "https://epc.example.com/cert/1234"
            val epcExpiryDate = LocalDate.of(2030, 1, 1)
            val epcEnergyRating = "C"
            val epcExemptionReason = EpcExemptionReason.PROTECTED_ARCHITECTURAL_OR_HISTORICAL_MERIT
            val meesExemptionReason = MeesExemptionReason.HIGH_COST

            propertyComplianceService.saveRegistrationComplianceData(
                registrationNumberValue = registrationNumberValue,
                gasSafetyCertIssueDate = gasCertIssueDate,
                electricalCertType = CertificateType.Eicr,
                eicrExpiryDate = electricalSafetyExpiryDate,
                epcCertificateUrl = epcUrl,
                epcExpiryDate = epcExpiryDate,
                epcEnergyRating = epcEnergyRating,
                tenancyStartedBeforeEpcExpiry = true,
                epcExemptionReason = epcExemptionReason,
                epcMeesExemptionReason = meesExemptionReason,
            )

            val captor = captor<PropertyCompliance>()
            verify(mockPropertyComplianceRepository).save(captor.capture())
            val saved = captor.value
            assertEquals(gasCertIssueDate, saved.gasSafetyCertIssueDate)
            assertEquals(electricalSafetyExpiryDate, saved.eicrExpiryDate)
            assertEquals(epcUrl, saved.epcUrl)
            assertEquals(epcExpiryDate, saved.epcExpiryDate)
            assertEquals(epcEnergyRating, saved.epcEnergyRating)
            assertEquals(true, saved.tenancyStartedBeforeEpcExpiry)
            assertEquals(epcExemptionReason, saved.epcExemptionReason)
            assertEquals(meesExemptionReason, saved.epcMeesExemptionReason)
        }

        @Test
        fun `stores the EIC issue date with no EICR expiry date when an EIC issue date is provided`() {
            whenever(mockPropertyOwnershipRepository.findByRegistrationNumber_Number(registrationNumberValue))
                .thenReturn(mockPropertyOwnership)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.saveRegistrationComplianceData(
                registrationNumberValue = registrationNumberValue,
                electricalCertType = CertificateType.Eic,
                eicIssueDate = LocalDate.of(2024, 3, 20),
            )

            val captor = captor<PropertyCompliance>()
            verify(mockPropertyComplianceRepository).save(captor.capture())
            assertEquals(CertificateType.Eic, captor.value.electricalCertType)
            assertEquals(LocalDate.of(2024, 3, 20), captor.value.eicIssueDate)
            assertNull(captor.value.eicrExpiryDate)
        }

        // TODO PDJB-1679: Remove this test when the EIC_ISSUE_DATE flag is removed
        @Test
        fun `stores an issue date 5 years before the EIC expiry date when an EIC expiry date is provided`() {
            whenever(mockPropertyOwnershipRepository.findByRegistrationNumber_Number(registrationNumberValue))
                .thenReturn(mockPropertyOwnership)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.saveRegistrationComplianceData(
                registrationNumberValue = registrationNumberValue,
                electricalCertType = CertificateType.Eic,
                eicExpiryDate = LocalDate.of(2029, 3, 20),
            )

            val captor = captor<PropertyCompliance>()
            verify(mockPropertyComplianceRepository).save(captor.capture())
            assertEquals(LocalDate.of(2024, 3, 20), captor.value.eicIssueDate)
            assertNull(captor.value.eicrExpiryDate)
        }

        @Test
        fun `sets gasSafetyCertProvideLater when provided`() {
            whenever(mockPropertyOwnershipRepository.findByRegistrationNumber_Number(registrationNumberValue))
                .thenReturn(mockPropertyOwnership)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.saveRegistrationComplianceData(
                registrationNumberValue = registrationNumberValue,
                gasSafetyCertProvideLater = true,
            )

            val captor = captor<PropertyCompliance>()
            verify(mockPropertyComplianceRepository).save(captor.capture())
            assertEquals(true, captor.value.gasSafetyCertProvideLater)
        }

        @Test
        fun `sets electricalSafetyCertProvideLater when provided`() {
            whenever(mockPropertyOwnershipRepository.findByRegistrationNumber_Number(registrationNumberValue))
                .thenReturn(mockPropertyOwnership)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.saveRegistrationComplianceData(
                registrationNumberValue = registrationNumberValue,
                electricalSafetyCertProvideLater = true,
            )

            val captor = captor<PropertyCompliance>()
            verify(mockPropertyComplianceRepository).save(captor.capture())
            assertEquals(true, captor.value.electricalSafetyCertProvideLater)
        }

        @Test
        fun `sets epcProvideLater when provided`() {
            whenever(mockPropertyOwnershipRepository.findByRegistrationNumber_Number(registrationNumberValue))
                .thenReturn(mockPropertyOwnership)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.saveRegistrationComplianceData(
                registrationNumberValue = registrationNumberValue,
                epcProvideLater = true,
            )

            val captor = captor<PropertyCompliance>()
            verify(mockPropertyComplianceRepository).save(captor.capture())
            assertEquals(true, captor.value.epcProvideLater)
        }

        @Test
        fun `provideLater flags default to null when not specified`() {
            whenever(mockPropertyOwnershipRepository.findByRegistrationNumber_Number(registrationNumberValue))
                .thenReturn(mockPropertyOwnership)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.saveRegistrationComplianceData(
                registrationNumberValue = registrationNumberValue,
            )

            val captor = captor<PropertyCompliance>()
            verify(mockPropertyComplianceRepository).save(captor.capture())
            val saved = captor.value
            assertNull(saved.gasSafetyCertProvideLater)
            assertNull(saved.electricalSafetyCertProvideLater)
            assertNull(saved.epcProvideLater)
        }

        @Test
        fun `throws EntityNotFoundException when property ownership is not found`() {
            whenever(mockPropertyOwnershipRepository.findByRegistrationNumber_Number(registrationNumberValue))
                .thenReturn(null)

            assertThrows<EntityNotFoundException> {
                propertyComplianceService.saveRegistrationComplianceData(
                    registrationNumberValue = registrationNumberValue,
                )
            }
        }

        @Test
        fun `sets hasGasSupply when hasGasSupply is false`() {
            whenever(mockPropertyOwnershipRepository.findByRegistrationNumber_Number(registrationNumberValue))
                .thenReturn(mockPropertyOwnership)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.saveRegistrationComplianceData(
                registrationNumberValue = registrationNumberValue,
                hasGasSupply = false,
            )

            val captor = captor<PropertyCompliance>()
            verify(mockPropertyComplianceRepository).save(captor.capture())
            assertEquals(false, captor.value.hasGasSupply)
        }

        @Test
        fun `sets hasGasSupply when hasGasSupply is true`() {
            whenever(mockPropertyOwnershipRepository.findByRegistrationNumber_Number(registrationNumberValue))
                .thenReturn(mockPropertyOwnership)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.saveRegistrationComplianceData(
                registrationNumberValue = registrationNumberValue,
                hasGasSupply = true,
            )

            val captor = captor<PropertyCompliance>()
            verify(mockPropertyComplianceRepository).save(captor.capture())
            assertEquals(true, captor.value.hasGasSupply)
        }

        @Test
        fun `sets up virus scan callbacks for file uploads`() {
            val gasUpload = FileUpload(FileUploadStatus.QUARANTINED, "gas-1", "pdf", "etag1", "v1")
            val electricalUpload = FileUpload(FileUploadStatus.QUARANTINED, "eicr-1", "pdf", "etag2", "v2")

            whenever(mockPropertyOwnershipRepository.findByRegistrationNumber_Number(registrationNumberValue))
                .thenReturn(mockPropertyOwnership)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }
            whenever(fileUploadRepository.getReferenceById(10L)).thenReturn(gasUpload)
            whenever(fileUploadRepository.getReferenceById(20L)).thenReturn(electricalUpload)

            propertyComplianceService.saveRegistrationComplianceData(
                registrationNumberValue = registrationNumberValue,
                gasSafetyFileUploadIds = listOf(10L),
                electricalSafetyFileUploadIds = listOf(20L),
                electricalCertType = CertificateType.Eicr,
            )

            verify(mockVirusScanCallbackService).updateCallbacksToOwner(
                10L,
                mockPropertyOwnership.id,
                CertificateType.GasSafetyCert,
            )
            verify(mockVirusScanCallbackService).updateCallbacksToOwner(
                20L,
                mockPropertyOwnership.id,
                CertificateType.Eicr,
            )
        }

        @Test
        fun `does not set up virus scan callbacks when no file uploads provided`() {
            whenever(mockPropertyOwnershipRepository.findByRegistrationNumber_Number(registrationNumberValue))
                .thenReturn(mockPropertyOwnership)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.saveRegistrationComplianceData(
                registrationNumberValue = registrationNumberValue,
            )

            verify(mockVirusScanCallbackService, never()).updateCallbacksToOwner(any<Long>(), any(), any())
        }

        @Test
        fun `throws IllegalArgumentException when electrical uploads are present but electricalCertType is null`() {
            whenever(mockPropertyOwnershipRepository.findByRegistrationNumber_Number(registrationNumberValue))
                .thenReturn(mockPropertyOwnership)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }
            whenever(fileUploadRepository.getReferenceById(10L))
                .thenReturn(FileUpload(FileUploadStatus.QUARANTINED, "eicr-1", "pdf", "etag1", "v1"))

            assertThrows<IllegalArgumentException> {
                propertyComplianceService.saveRegistrationComplianceData(
                    registrationNumberValue = registrationNumberValue,
                    electricalSafetyFileUploadIds = listOf(10L),
                    electricalCertType = null,
                )
            }
        }

        @Test
        fun `attaches file uploads to compliance record`() {
            val gasUpload1 = FileUpload(FileUploadStatus.QUARANTINED, "gas-1", "pdf", "etag1", "v1")
            val gasUpload2 = FileUpload(FileUploadStatus.QUARANTINED, "gas-2", "pdf", "etag2", "v2")
            val electricalUpload1 = FileUpload(FileUploadStatus.QUARANTINED, "eicr-1", "pdf", "etag3", "v3")

            whenever(mockPropertyOwnershipRepository.findByRegistrationNumber_Number(registrationNumberValue))
                .thenReturn(mockPropertyOwnership)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }
            whenever(fileUploadRepository.getReferenceById(10L)).thenReturn(gasUpload1)
            whenever(fileUploadRepository.getReferenceById(20L)).thenReturn(gasUpload2)
            whenever(fileUploadRepository.getReferenceById(30L)).thenReturn(electricalUpload1)

            propertyComplianceService.saveRegistrationComplianceData(
                registrationNumberValue = registrationNumberValue,
                gasSafetyFileUploadIds = listOf(10L, 20L),
                electricalSafetyFileUploadIds = listOf(30L),
                electricalCertType = CertificateType.Eicr,
            )

            val captor = captor<PropertyCompliance>()
            verify(mockPropertyComplianceRepository).save(captor.capture())
            assertEquals(listOf(gasUpload1, gasUpload2), captor.value.gasSafetyFileUploads)
            assertEquals(listOf(electricalUpload1), captor.value.electricalSafetyFileUploads)
        }
    }

    @Nested
    inner class SaveReactivationComplianceData {
        private val compliance =
            MockPropertyComplianceData.createPropertyCompliance(propertyOwnership = mockPropertyOwnership).apply {
                gasSafetyCertProvideLater = true
                electricalSafetyCertProvideLater = true
                epcProvideLater = true
            }

        @Test
        fun `updates the gas safety details and leaves the others unchanged when only gas safety is provided, without sending emails`() {
            // Arrange
            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId)).thenReturn(compliance)
            whenever(fileUploadRepository.getReferenceById(10L))
                .thenReturn(FileUpload(FileUploadStatus.QUARANTINED, "gas-safety", "pdf", "etag", "versionId"))
            val issueDate = LocalDate.of(2025, 1, 2)

            // Act
            propertyComplianceService.saveReactivationComplianceData(
                propertyOwnership = mockPropertyOwnership,
                gasSafety = GasSafetyDetailsDataModel(hasGasSupply = true, issueDate = issueDate, uploadIds = listOf(10L)),
                electricalSafety = null,
                epc = null,
            )

            // Assert
            verify(mockPropertyComplianceRepository).save(compliance)
            assertEquals(true, compliance.hasGasSupply)
            assertEquals(issueDate, compliance.gasSafetyCertIssueDate)
            assertEquals(false, compliance.gasSafetyCertProvideLater)
            assertEquals(true, compliance.electricalSafetyCertProvideLater)
            assertEquals(true, compliance.epcProvideLater)
            verify(mockVirusScanCallbackService).updateCallbacksToOwner(10L, propertyOwnershipId, CertificateType.GasSafetyCert)
            verifyNoInteractions(mockComplianceUpdateConfirmationSender, mockLettingAgentComplianceUpdateSender)
        }

        @Test
        fun `updates the electrical safety and EPC details when they are provided`() {
            // Arrange
            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId)).thenReturn(compliance)
            whenever(fileUploadRepository.getReferenceById(20L))
                .thenReturn(FileUpload(FileUploadStatus.QUARANTINED, "eicr", "pdf", "etag", "versionId"))
            val eicrExpiryDate = LocalDate.of(2030, 5, 6)
            val epcExpiryDate = LocalDate.of(2031, 7, 8)

            // Act
            propertyComplianceService.saveReactivationComplianceData(
                propertyOwnership = mockPropertyOwnership,
                gasSafety = null,
                electricalSafety =
                    ElectricalSafetyDetailsDataModel(
                        certType = CertificateType.Eicr,
                        eicrExpiryDate = eicrExpiryDate,
                        eicIssueDate = null,
                        eicExpiryDate = null,
                        uploadIds = listOf(20L),
                    ),
                epc =
                    EpcDetailsDataModel(
                        certificateUrl = "https://epc.example/cert",
                        expiryDate = epcExpiryDate,
                        energyRating = "B",
                        tenancyStartedBeforeExpiry = null,
                        exemptionReason = null,
                        meesExemptionReason = null,
                    ),
            )

            // Assert
            verify(mockPropertyComplianceRepository).save(compliance)
            assertEquals(CertificateType.Eicr, compliance.electricalCertType)
            assertEquals(eicrExpiryDate, compliance.eicrExpiryDate)
            assertEquals(false, compliance.electricalSafetyCertProvideLater)
            assertEquals("https://epc.example/cert", compliance.epcUrl)
            assertEquals(epcExpiryDate, compliance.epcExpiryDate)
            assertEquals("B", compliance.epcEnergyRating)
            assertEquals(false, compliance.epcProvideLater)
            assertEquals(true, compliance.gasSafetyCertProvideLater)
            verify(mockVirusScanCallbackService).updateCallbacksToOwner(20L, propertyOwnershipId, CertificateType.Eicr)
        }
    }

    @Nested
    inner class UpdateGasSafety {
        @Test
        fun `updates gas safety fields on the compliance record`() {
            setMockPrincipal()
            val gasUpload1 = FileUpload(FileUploadStatus.QUARANTINED, "gas-1", "pdf", "etag1", "v1")
            val gasUpload2 = FileUpload(FileUploadStatus.QUARANTINED, "gas-2", "pdf", "etag2", "v2")
            val issueDate = LocalDate.of(2025, 6, 15)
            val compliance = createComplianceWithLastModifiedDate()

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }
            whenever(fileUploadRepository.getReferenceById(10L)).thenReturn(gasUpload1)
            whenever(fileUploadRepository.getReferenceById(20L)).thenReturn(gasUpload2)

            propertyComplianceService.updateGasSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                gasSafety =
                    MockPropertyComplianceData.createGasSafetyDetailsDataModel(
                        hasGasSupply = true,
                        issueDate = issueDate,
                        uploadIds = listOf(10L, 20L),
                    ),
            )

            val captor = captor<PropertyCompliance>()
            verify(mockPropertyComplianceRepository).save(captor.capture())
            val saved = captor.value
            assertEquals(true, saved.hasGasSupply)
            assertEquals(issueDate, saved.gasSafetyCertIssueDate)
            assertEquals(listOf(gasUpload1, gasUpload2), saved.gasSafetyFileUploads)
        }

        @Test
        fun `sets hasGasSupply when hasGasSupply is false`() {
            val compliance = createComplianceWithLastModifiedDate()

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.updateGasSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                gasSafety = MockPropertyComplianceData.createGasSafetyDetailsDataModel(hasGasSupply = false),
            )

            val captor = captor<PropertyCompliance>()
            verify(mockPropertyComplianceRepository).save(captor.capture())
            assertEquals(false, captor.value.hasGasSupply)
        }

        @Test
        fun `clears gasSafetyCertProvideLater when gas safety is updated`() {
            setMockPrincipal()
            val compliance = createComplianceWithLastModifiedDate()
            compliance.gasSafetyCertProvideLater = true

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.updateGasSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                gasSafety =
                    MockPropertyComplianceData.createGasSafetyDetailsDataModel(
                        hasGasSupply = true,
                        issueDate = LocalDate.of(2025, 6, 15),
                    ),
            )

            val captor = captor<PropertyCompliance>()
            verify(mockPropertyComplianceRepository).save(captor.capture())
            assertEquals(false, captor.value.gasSafetyCertProvideLater)
        }

        @Test
        fun `sets up virus scan callbacks for gas safety uploads`() {
            setMockPrincipal()
            val gasUpload = FileUpload(FileUploadStatus.QUARANTINED, "gas-1", "pdf", "etag1", "v1")
            val compliance = createComplianceWithLastModifiedDate()

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }
            whenever(fileUploadRepository.getReferenceById(10L)).thenReturn(gasUpload)

            propertyComplianceService.updateGasSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                gasSafety =
                    MockPropertyComplianceData.createGasSafetyDetailsDataModel(
                        hasGasSupply = true,
                        issueDate = LocalDate.of(2025, 6, 15),
                        uploadIds = listOf(10L),
                    ),
            )

            verify(mockVirusScanCallbackService).updateCallbacksToOwner(
                10L,
                propertyOwnershipId,
                CertificateType.GasSafetyCert,
            )
        }

        @Test
        fun `does not set up virus scan callbacks for electrical safety`() {
            setMockPrincipal()
            val gasUpload = FileUpload(FileUploadStatus.QUARANTINED, "gas-1", "pdf", "etag1", "v1")
            val compliance = createComplianceWithLastModifiedDate()

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }
            whenever(fileUploadRepository.getReferenceById(10L)).thenReturn(gasUpload)

            propertyComplianceService.updateGasSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                gasSafety =
                    MockPropertyComplianceData.createGasSafetyDetailsDataModel(
                        hasGasSupply = true,
                        issueDate = LocalDate.of(2025, 6, 15),
                        uploadIds = listOf(10L),
                    ),
            )

            verify(mockVirusScanCallbackService, never()).updateCallbacksToOwner(
                any<Long>(),
                any(),
                eq(CertificateType.Eicr),
            )
        }

        @Test
        fun `throws UpdateConflictException when lastModifiedDate does not match`() {
            val compliance = createComplianceWithLastModifiedDate(Instant.parse("2025-06-01T00:00:00Z"))

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)

            assertThrows<UpdateConflictException> {
                propertyComplianceService.updateGasSafety(
                    propertyOwnershipId = propertyOwnershipId,
                    initialLastModifiedDate = initialLastModifiedDate,
                    gasSafety = MockPropertyComplianceData.createGasSafetyDetailsDataModel(hasGasSupply = true),
                )
            }

            verify(mockPropertyComplianceRepository, never()).save(any<PropertyCompliance>())
        }

        @Test
        fun `throws EntityNotFoundException when no compliance record exists`() {
            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(null)

            assertThrows<EntityNotFoundException> {
                propertyComplianceService.updateGasSafety(
                    propertyOwnershipId = propertyOwnershipId,
                    initialLastModifiedDate = initialLastModifiedDate,
                    gasSafety = MockPropertyComplianceData.createGasSafetyDetailsDataModel(hasGasSupply = true),
                )
            }
        }

        @Test
        fun `does not set up virus scan callbacks when no file uploads provided`() {
            val compliance = createComplianceWithLastModifiedDate()

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.updateGasSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                gasSafety = MockPropertyComplianceData.createGasSafetyDetailsDataModel(hasGasSupply = false),
            )

            verify(mockVirusScanCallbackService, never()).updateCallbacksToOwner(any<Long>(), any(), any())
        }

        @Test
        fun `sends valid gas safety confirmation email when certificate is uploaded and not expired`() {
            setMockPrincipal()
            val gasUpload = FileUpload(FileUploadStatus.QUARANTINED, "gas-1", "pdf", "etag1", "v1")
            val compliance = createComplianceWithLastModifiedDate()
            val issueDate = LocalDate.now()

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }
            whenever(fileUploadRepository.getReferenceById(10L)).thenReturn(gasUpload)

            propertyComplianceService.updateGasSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                gasSafety =
                    MockPropertyComplianceData.createGasSafetyDetailsDataModel(
                        hasGasSupply = true,
                        issueDate = issueDate,
                        uploadIds = listOf(10L),
                    ),
            )

            verify(mockComplianceUpdateConfirmationSender).sendEmail(
                eq(requireNotNull(mockLoggedInLandlord.email)),
                eq(
                    ComplianceUpdateConfirmationEmail(
                        landlordName = mockLoggedInLandlord.name,
                        multiLineAddress = mockPropertyOwnership.address.toMultiLineAddress(),
                        registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(mockPropertyOwnership.registrationNumber),
                        dashboardUrl = URI("https://test.example.com"),
                        newCertificateUrl = URI("https://test.example.com/compliance"),
                        complianceUpdateType = ComplianceUpdateConfirmationEmail.UpdateType.CERTIFICATE_ADDED,
                        certificateType = "gas safety certificate",
                        certificateTypeLabel = "Gas safety certificate",
                        certificateDate = issueDate.plusMonths(GAS_SAFETY_CERT_VALIDITY_MONTHS.toLong()).format(dateFormatter),
                    ),
                ),
            )
        }

        @Test
        fun `sends the acting user's compliance confirmation to their current user details rather than the landlord's`() {
            val actingLandlord = mockLoggedInLandlord
            val propertyOwnership =
                MockLandlordData.createPropertyOwnership(landlords = mutableSetOf(actingLandlord))
            whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(actingLandlord)
            whenever(mockCurrentUserService.getRegisteredUserDetails())
                .thenReturn(
                    CurrentUserService.RegisteredUserDetails(name = "Sub User", email = "sub.user@example.com"),
                )
            val gasUpload = FileUpload(FileUploadStatus.QUARANTINED, "gas-1", "pdf", "etag1", "v1")
            val compliance = MockPropertyComplianceData.createPropertyCompliance(propertyOwnership = propertyOwnership)
            ReflectionTestUtils.setField(compliance, "createdDate", Instant.EPOCH)
            ReflectionTestUtils.setField(compliance, "lastModifiedDate", initialLastModifiedDate)
            val issueDate = LocalDate.now()

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }
            whenever(fileUploadRepository.getReferenceById(10L)).thenReturn(gasUpload)

            propertyComplianceService.updateGasSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                gasSafety =
                    MockPropertyComplianceData.createGasSafetyDetailsDataModel(
                        hasGasSupply = true,
                        issueDate = issueDate,
                        uploadIds = listOf(10L),
                    ),
            )

            verify(mockComplianceUpdateConfirmationSender).sendEmail(
                eq("sub.user@example.com"),
                eq(
                    ComplianceUpdateConfirmationEmail(
                        landlordName = "Sub User",
                        multiLineAddress = propertyOwnership.address.toMultiLineAddress(),
                        registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber),
                        dashboardUrl = URI("https://test.example.com"),
                        newCertificateUrl = URI("https://test.example.com/compliance"),
                        complianceUpdateType = ComplianceUpdateConfirmationEmail.UpdateType.CERTIFICATE_ADDED,
                        certificateType = "gas safety certificate",
                        certificateTypeLabel = "Gas safety certificate",
                        certificateDate = issueDate.plusMonths(GAS_SAFETY_CERT_VALIDITY_MONTHS.toLong()).format(dateFormatter),
                    ),
                ),
            )
        }

        @Test
        fun `notifies other landlords with joint landlord email and does not send them the confirmation email`() {
            val otherLandlord =
                MockLandlordData.createIndividualLandlord(
                    baseUser = MockLandlordData.createPrsdbUser("other-base-user-id"),
                    name = "Other Landlord",
                    email = "other@example.com",
                )
            val propertyOwnership =
                MockLandlordData.createPropertyOwnership(landlords = mutableSetOf(mockLoggedInLandlord, otherLandlord))
            setMockPrincipal()
            val gasUpload = FileUpload(FileUploadStatus.QUARANTINED, "gas-1", "pdf", "etag1", "v1")
            val compliance = MockPropertyComplianceData.createPropertyCompliance(propertyOwnership = propertyOwnership)
            ReflectionTestUtils.setField(compliance, "createdDate", Instant.EPOCH)
            ReflectionTestUtils.setField(compliance, "lastModifiedDate", initialLastModifiedDate)
            val issueDate = LocalDate.now()

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }
            whenever(fileUploadRepository.getReferenceById(10L)).thenReturn(gasUpload)

            propertyComplianceService.updateGasSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                gasSafety =
                    MockPropertyComplianceData.createGasSafetyDetailsDataModel(
                        hasGasSupply = true,
                        issueDate = issueDate,
                        uploadIds = listOf(10L),
                    ),
            )

            verify(mockComplianceUpdateConfirmationSender).sendEmailToLandlord(
                eq(otherLandlord),
                eq(
                    ComplianceUpdateConfirmationEmail(
                        landlordName = otherLandlord.name,
                        multiLineAddress = propertyOwnership.address.toMultiLineAddress(),
                        registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber),
                        dashboardUrl = URI("https://test.example.com"),
                        newCertificateUrl = URI("https://test.example.com/compliance"),
                        complianceUpdateType = ComplianceUpdateConfirmationEmail.UpdateType.CERTIFICATE_ADDED,
                        certificateType = "gas safety certificate",
                        certificateTypeLabel = "Gas safety certificate",
                        certificateDate = issueDate.plusMonths(GAS_SAFETY_CERT_VALIDITY_MONTHS.toLong()).format(dateFormatter),
                        isJointLandlord = true,
                    ),
                ),
            )
        }

        @Test
        fun `sends letting agent compliance notification to all landlords when a letting agent adds a certificate`() {
            val landlordOne = mockLoggedInLandlord
            val landlordTwo =
                MockLandlordData.createIndividualLandlord(
                    baseUser = MockLandlordData.createPrsdbUser("other-base-user-id"),
                    name = "Other Landlord",
                    email = "other@example.com",
                )
            val propertyOwnership =
                MockLandlordData.createPropertyOwnership(landlords = mutableSetOf(landlordOne, landlordTwo))
            val compliance = MockPropertyComplianceData.createPropertyCompliance(propertyOwnership = propertyOwnership)
            ReflectionTestUtils.setField(compliance, "createdDate", Instant.EPOCH)
            ReflectionTestUtils.setField(compliance, "lastModifiedDate", initialLastModifiedDate)
            val issueDate = LocalDate.now()

            whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(null)
            whenever(mockPropertyOwnershipService.getCurrentUserIsAuthorizedToEditRecord(propertyOwnership.id)).thenReturn(true)
            whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyOwnership.id)).thenReturn(URI("http://property"))
            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId)).thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>())).thenAnswer { it.arguments[0] }
            whenever(fileUploadRepository.getReferenceById(10L))
                .thenReturn(FileUpload(FileUploadStatus.QUARANTINED, "gas-1", "pdf", "etag1", "v1"))

            propertyComplianceService.updateGasSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                gasSafety =
                    MockPropertyComplianceData.createGasSafetyDetailsDataModel(
                        hasGasSupply = true,
                        issueDate = issueDate,
                        uploadIds = listOf(10L),
                    ),
            )

            verify(mockLettingAgentComplianceUpdateSender).sendEmailToLandlord(
                eq(landlordOne),
                eq(
                    LettingAgentComplianceUpdateNotificationEmail(
                        recipientName = landlordOne.name,
                        multiLineAddress = propertyOwnership.address.toMultiLineAddress(),
                        registrationNumber =
                            RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber).toString(),
                        certificateType = "gas safety certificate",
                        certificateTypeLabel = "Gas safety certificate",
                        certificateDate = issueDate.plusMonths(GAS_SAFETY_CERT_VALIDITY_MONTHS.toLong()).format(dateFormatter),
                        propertyRecordUrl = "http://property",
                    ),
                ),
            )
            verify(mockLettingAgentComplianceUpdateSender).sendEmailToLandlord(eq(landlordTwo), any())
            verify(mockComplianceUpdateConfirmationSender, never()).sendEmail(any(), any())
            verify(mockComplianceUpdateConfirmationSender, never()).sendEmailToLandlord(any(), any())
        }

        @Test
        fun `sends a letting agent notification and an expiry email when a letting agent uploads an expired certificate`() {
            val propertyOwnership =
                MockLandlordData.createPropertyOwnership(landlords = mutableSetOf(mockLoggedInLandlord))
            val compliance = MockPropertyComplianceData.createPropertyCompliance(propertyOwnership = propertyOwnership)
            ReflectionTestUtils.setField(compliance, "createdDate", Instant.EPOCH)
            ReflectionTestUtils.setField(compliance, "lastModifiedDate", initialLastModifiedDate)
            val expiredIssueDate = LocalDate.now().minusYears(2)

            whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(null)
            whenever(mockPropertyOwnershipService.getCurrentUserIsAuthorizedToEditRecord(propertyOwnership.id)).thenReturn(true)
            whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyOwnership.id)).thenReturn(URI("http://property"))
            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId)).thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>())).thenAnswer { it.arguments[0] }
            whenever(fileUploadRepository.getReferenceById(10L))
                .thenReturn(FileUpload(FileUploadStatus.QUARANTINED, "gas-1", "pdf", "etag1", "v1"))

            propertyComplianceService.updateGasSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                gasSafety =
                    MockPropertyComplianceData.createGasSafetyDetailsDataModel(
                        hasGasSupply = true,
                        issueDate = expiredIssueDate,
                        uploadIds = listOf(10L),
                    ),
            )

            verify(mockLettingAgentComplianceUpdateSender).sendEmailToLandlord(
                eq(mockLoggedInLandlord),
                eq(
                    LettingAgentComplianceUpdateNotificationEmail(
                        recipientName = mockLoggedInLandlord.name,
                        multiLineAddress = propertyOwnership.address.toMultiLineAddress(),
                        registrationNumber =
                            RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber).toString(),
                        certificateType = "gas safety certificate",
                        certificateTypeLabel = "Gas safety certificate",
                        certificateDate = expiredIssueDate.plusMonths(GAS_SAFETY_CERT_VALIDITY_MONTHS.toLong()).format(dateFormatter),
                        propertyRecordUrl = "http://property",
                    ),
                ),
            )
            verify(mockComplianceUpdateConfirmationSender).sendEmailToLandlord(
                eq(mockLoggedInLandlord),
                eq(
                    ComplianceUpdateConfirmationEmail(
                        landlordName = mockLoggedInLandlord.name,
                        multiLineAddress = propertyOwnership.address.toMultiLineAddress(),
                        registrationNumber =
                            RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber),
                        dashboardUrl = URI("https://test.example.com"),
                        newCertificateUrl = URI("https://test.example.com/compliance"),
                        complianceUpdateType = ComplianceUpdateConfirmationEmail.UpdateType.EXPIRED_CERTIFICATE_UNOCCUPIED,
                        certificateType = "gas safety certificate",
                        certificateTypeLabel = "Gas safety certificate",
                    ),
                ),
            )
        }

        @Test
        fun `does not send an expiry email when a letting agent uploads a valid certificate`() {
            val propertyOwnership =
                MockLandlordData.createPropertyOwnership(landlords = mutableSetOf(mockLoggedInLandlord))
            val compliance = MockPropertyComplianceData.createPropertyCompliance(propertyOwnership = propertyOwnership)
            ReflectionTestUtils.setField(compliance, "createdDate", Instant.EPOCH)
            ReflectionTestUtils.setField(compliance, "lastModifiedDate", initialLastModifiedDate)

            whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(null)
            whenever(mockPropertyOwnershipService.getCurrentUserIsAuthorizedToEditRecord(propertyOwnership.id)).thenReturn(true)
            whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyOwnership.id)).thenReturn(URI("http://property"))
            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId)).thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>())).thenAnswer { it.arguments[0] }
            whenever(fileUploadRepository.getReferenceById(10L))
                .thenReturn(FileUpload(FileUploadStatus.QUARANTINED, "gas-1", "pdf", "etag1", "v1"))

            propertyComplianceService.updateGasSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                gasSafety =
                    MockPropertyComplianceData.createGasSafetyDetailsDataModel(
                        hasGasSupply = true,
                        issueDate = LocalDate.now(),
                        uploadIds = listOf(10L),
                    ),
            )

            verify(mockLettingAgentComplianceUpdateSender).sendEmailToLandlord(eq(mockLoggedInLandlord), any())
            verify(mockComplianceUpdateConfirmationSender, never()).sendEmail(any(), any())
            verify(mockComplianceUpdateConfirmationSender, never()).sendEmailToLandlord(any(), any())
        }

        @Test
        fun `notifies other landlords with the expiry joint landlord email when an updated certificate is expired`() {
            val otherLandlord =
                MockLandlordData.createIndividualLandlord(
                    baseUser = MockLandlordData.createPrsdbUser("other-base-user-id"),
                    name = "Other Landlord",
                    email = "other@example.com",
                )
            val propertyOwnership =
                MockLandlordData.createPropertyOwnership(landlords = mutableSetOf(mockLoggedInLandlord, otherLandlord))
            setMockPrincipal()
            val gasUpload = FileUpload(FileUploadStatus.QUARANTINED, "gas-1", "pdf", "etag1", "v1")
            val compliance = MockPropertyComplianceData.createPropertyCompliance(propertyOwnership = propertyOwnership)
            ReflectionTestUtils.setField(compliance, "createdDate", Instant.EPOCH)
            ReflectionTestUtils.setField(compliance, "lastModifiedDate", initialLastModifiedDate)

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }
            whenever(fileUploadRepository.getReferenceById(10L)).thenReturn(gasUpload)

            val issueDate = LocalDate.now().minusYears(2)
            propertyComplianceService.updateGasSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                gasSafety =
                    MockPropertyComplianceData.createGasSafetyDetailsDataModel(
                        hasGasSupply = true,
                        issueDate = issueDate,
                        uploadIds = listOf(10L),
                    ),
            )

            verify(mockComplianceUpdateConfirmationSender).sendEmailToLandlord(
                eq(otherLandlord),
                eq(
                    ComplianceUpdateConfirmationEmail(
                        landlordName = otherLandlord.name,
                        multiLineAddress = propertyOwnership.address.toMultiLineAddress(),
                        registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber),
                        dashboardUrl = URI("https://test.example.com"),
                        newCertificateUrl = URI("https://test.example.com/compliance"),
                        complianceUpdateType = ComplianceUpdateConfirmationEmail.UpdateType.EXPIRED_CERTIFICATE_UNOCCUPIED,
                        certificateType = "gas safety certificate",
                        certificateTypeLabel = "Gas safety certificate",
                        isJointLandlord = true,
                    ),
                ),
            )
        }

        @Test
        fun `sends expired unoccupied gas safety confirmation email when certificate is expired and property is unoccupied`() {
            setMockPrincipal()
            val gasUpload = FileUpload(FileUploadStatus.QUARANTINED, "gas-1", "pdf", "etag1", "v1")
            val compliance = createComplianceWithLastModifiedDate()

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }
            whenever(fileUploadRepository.getReferenceById(10L)).thenReturn(gasUpload)

            val issueDate = LocalDate.now().minusYears(2)
            propertyComplianceService.updateGasSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                gasSafety =
                    MockPropertyComplianceData.createGasSafetyDetailsDataModel(
                        hasGasSupply = true,
                        issueDate = issueDate,
                        uploadIds = listOf(10L),
                    ),
            )

            verify(mockComplianceUpdateConfirmationSender).sendEmail(
                eq(requireNotNull(mockLoggedInLandlord.email)),
                eq(
                    ComplianceUpdateConfirmationEmail(
                        landlordName = mockLoggedInLandlord.name,
                        multiLineAddress = mockPropertyOwnership.address.toMultiLineAddress(),
                        registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(mockPropertyOwnership.registrationNumber),
                        dashboardUrl = URI("https://test.example.com"),
                        newCertificateUrl = URI("https://test.example.com/compliance"),
                        complianceUpdateType = ComplianceUpdateConfirmationEmail.UpdateType.EXPIRED_CERTIFICATE_UNOCCUPIED,
                        certificateType = "gas safety certificate",
                        certificateTypeLabel = "Gas safety certificate",
                    ),
                ),
            )
        }

        @Test
        fun `sends expired occupied gas safety confirmation email when certificate is expired and property is occupied`() {
            setMockPrincipal()
            val gasUpload = FileUpload(FileUploadStatus.QUARANTINED, "gas-1", "pdf", "etag1", "v1")
            val occupiedPropertyOwnership = createOccupiedPropertyOwnership()
            val compliance =
                MockPropertyComplianceData.createPropertyCompliance(propertyOwnership = occupiedPropertyOwnership)
            ReflectionTestUtils.setField(compliance, "createdDate", Instant.EPOCH)
            ReflectionTestUtils.setField(compliance, "lastModifiedDate", initialLastModifiedDate)

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }
            whenever(fileUploadRepository.getReferenceById(10L)).thenReturn(gasUpload)

            val issueDate = LocalDate.now().minusYears(2)
            propertyComplianceService.updateGasSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                gasSafety =
                    MockPropertyComplianceData.createGasSafetyDetailsDataModel(
                        hasGasSupply = true,
                        issueDate = issueDate,
                        uploadIds = listOf(10L),
                    ),
            )

            verify(mockComplianceUpdateConfirmationSender).sendEmail(
                eq(requireNotNull(mockLoggedInLandlord.email)),
                eq(
                    ComplianceUpdateConfirmationEmail(
                        landlordName = mockLoggedInLandlord.name,
                        multiLineAddress = occupiedPropertyOwnership.address.toMultiLineAddress(),
                        registrationNumber =
                            RegistrationNumberDataModel.fromRegistrationNumber(
                                occupiedPropertyOwnership.registrationNumber,
                            ),
                        dashboardUrl = URI("https://test.example.com"),
                        newCertificateUrl = URI("https://test.example.com/compliance"),
                        complianceUpdateType = ComplianceUpdateConfirmationEmail.UpdateType.EXPIRED_CERTIFICATE_OCCUPIED,
                        certificateType = "gas safety certificate",
                        certificateTypeLabel = "Gas safety certificate",
                        deadlineDate =
                            LocalDate
                                .now()
                                .plusDays(PROVIDE_LATER_DEADLINE_DAYS.toLong())
                                .format(dateFormatter),
                    ),
                ),
            )
        }

        @Test
        fun `sends expired unoccupied gas safety confirmation email when certificate is expired and no uploads are provided`() {
            setMockPrincipal()
            val compliance = createComplianceWithLastModifiedDate()

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            val issueDate = LocalDate.now().minusYears(2)
            propertyComplianceService.updateGasSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                gasSafety =
                    MockPropertyComplianceData.createGasSafetyDetailsDataModel(
                        hasGasSupply = true,
                        issueDate = issueDate,
                        uploadIds = emptyList(),
                    ),
            )

            verify(mockComplianceUpdateConfirmationSender).sendEmail(
                eq(requireNotNull(mockLoggedInLandlord.email)),
                eq(
                    ComplianceUpdateConfirmationEmail(
                        landlordName = mockLoggedInLandlord.name,
                        multiLineAddress = mockPropertyOwnership.address.toMultiLineAddress(),
                        registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(mockPropertyOwnership.registrationNumber),
                        dashboardUrl = URI("https://test.example.com"),
                        newCertificateUrl = URI("https://test.example.com/compliance"),
                        complianceUpdateType = ComplianceUpdateConfirmationEmail.UpdateType.EXPIRED_CERTIFICATE_UNOCCUPIED,
                        certificateType = "gas safety certificate",
                        certificateTypeLabel = "Gas safety certificate",
                    ),
                ),
            )
        }

        @Test
        fun `sends expired occupied gas safety confirmation email when certificate is expired and no uploads are provided`() {
            setMockPrincipal()
            val occupiedPropertyOwnership = createOccupiedPropertyOwnership()
            val compliance =
                MockPropertyComplianceData.createPropertyCompliance(propertyOwnership = occupiedPropertyOwnership)
            ReflectionTestUtils.setField(compliance, "createdDate", Instant.EPOCH)
            ReflectionTestUtils.setField(compliance, "lastModifiedDate", initialLastModifiedDate)

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            val issueDate = LocalDate.now().minusYears(2)
            propertyComplianceService.updateGasSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                gasSafety =
                    MockPropertyComplianceData.createGasSafetyDetailsDataModel(
                        hasGasSupply = true,
                        issueDate = issueDate,
                        uploadIds = emptyList(),
                    ),
            )

            verify(mockComplianceUpdateConfirmationSender).sendEmail(
                eq(requireNotNull(mockLoggedInLandlord.email)),
                eq(
                    ComplianceUpdateConfirmationEmail(
                        landlordName = mockLoggedInLandlord.name,
                        multiLineAddress = occupiedPropertyOwnership.address.toMultiLineAddress(),
                        registrationNumber =
                            RegistrationNumberDataModel.fromRegistrationNumber(
                                occupiedPropertyOwnership.registrationNumber,
                            ),
                        dashboardUrl = URI("https://test.example.com"),
                        newCertificateUrl = URI("https://test.example.com/compliance"),
                        complianceUpdateType = ComplianceUpdateConfirmationEmail.UpdateType.EXPIRED_CERTIFICATE_OCCUPIED,
                        certificateType = "gas safety certificate",
                        certificateTypeLabel = "Gas safety certificate",
                        deadlineDate =
                            LocalDate
                                .now()
                                .plusDays(PROVIDE_LATER_DEADLINE_DAYS.toLong())
                                .format(dateFormatter),
                    ),
                ),
            )
        }

        @Test
        fun `does not send confirmation email when no gas safety certificate issue date is provided`() {
            val compliance = createComplianceWithLastModifiedDate()

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.updateGasSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                gasSafety = MockPropertyComplianceData.createGasSafetyDetailsDataModel(hasGasSupply = false),
            )

            verify(mockComplianceUpdateConfirmationSender, never()).sendEmail(any(), any())
            verify(mockComplianceUpdateConfirmationSender, never()).sendEmailToLandlord(any(), any())
        }
    }

    @Nested
    inner class UpdateElectricalSafety {
        @Test
        fun `updates electrical safety fields on the compliance record`() {
            setMockPrincipal()
            val eicrUpload1 = FileUpload(FileUploadStatus.QUARANTINED, "eicr-1", "pdf", "etag1", "v1")
            val eicrUpload2 = FileUpload(FileUploadStatus.QUARANTINED, "eicr-2", "pdf", "etag2", "v2")
            val expiryDate = LocalDate.of(2030, 3, 20)
            val compliance = createComplianceWithLastModifiedDate()

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }
            whenever(fileUploadRepository.getReferenceById(10L)).thenReturn(eicrUpload1)
            whenever(fileUploadRepository.getReferenceById(20L)).thenReturn(eicrUpload2)

            propertyComplianceService.updateElectricalSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                electricalSafety =
                    MockPropertyComplianceData.createElectricalSafetyDetailsDataModel(
                        certType = CertificateType.Eicr,
                        eicrExpiryDate = expiryDate,
                        uploadIds = listOf(10L, 20L),
                    ),
            )

            val captor = captor<PropertyCompliance>()
            verify(mockPropertyComplianceRepository).save(captor.capture())
            val saved = captor.value
            assertEquals(expiryDate, saved.eicrExpiryDate)
            assertEquals(CertificateType.Eicr, saved.electricalCertType)
            assertEquals(listOf(eicrUpload1, eicrUpload2), saved.electricalSafetyFileUploads)
        }

        @Test
        fun `stores the EIC issue date and clears any EICR expiry date when an EIC issue date is provided`() {
            setMockPrincipal()
            val compliance = createComplianceWithLastModifiedDate()
            compliance.eicrExpiryDate = LocalDate.of(2027, 1, 1)
            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId)).thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>())).thenAnswer { it.arguments[0] }

            propertyComplianceService.updateElectricalSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                electricalSafety =
                    MockPropertyComplianceData.createElectricalSafetyDetailsDataModel(
                        certType = CertificateType.Eic,
                        eicIssueDate = LocalDate.of(2024, 3, 20),
                    ),
            )

            val captor = captor<PropertyCompliance>()
            verify(mockPropertyComplianceRepository).save(captor.capture())
            assertEquals(LocalDate.of(2024, 3, 20), captor.value.eicIssueDate)
            assertNull(captor.value.eicrExpiryDate)
            assertEquals(CertificateType.Eic, captor.value.electricalCertType)
        }

        // TODO PDJB-1679: Remove this test when the EIC_ISSUE_DATE flag is removed
        @Test
        fun `stores an issue date 5 years before the EIC expiry date when an EIC expiry date is provided`() {
            setMockPrincipal()
            val compliance = createComplianceWithLastModifiedDate()
            compliance.eicrExpiryDate = LocalDate.of(2027, 1, 1)
            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId)).thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>())).thenAnswer { it.arguments[0] }

            propertyComplianceService.updateElectricalSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                electricalSafety =
                    MockPropertyComplianceData.createElectricalSafetyDetailsDataModel(
                        certType = CertificateType.Eic,
                        eicExpiryDate = LocalDate.of(2030, 3, 20),
                    ),
            )

            val captor = captor<PropertyCompliance>()
            verify(mockPropertyComplianceRepository).save(captor.capture())
            assertEquals(LocalDate.of(2025, 3, 20), captor.value.eicIssueDate)
            assertNull(captor.value.eicrExpiryDate)
        }

        @Test
        fun `stores an EICR as an expiry date and clears any EIC issue date`() {
            setMockPrincipal()
            val compliance = createComplianceWithLastModifiedDate()
            compliance.eicIssueDate = LocalDate.of(2024, 1, 1)
            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId)).thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>())).thenAnswer { it.arguments[0] }

            propertyComplianceService.updateElectricalSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                electricalSafety =
                    MockPropertyComplianceData.createElectricalSafetyDetailsDataModel(
                        certType = CertificateType.Eicr,
                        eicrExpiryDate = LocalDate.of(2030, 3, 20),
                    ),
            )

            val captor = captor<PropertyCompliance>()
            verify(mockPropertyComplianceRepository).save(captor.capture())
            assertEquals(LocalDate.of(2030, 3, 20), captor.value.eicrExpiryDate)
            assertNull(captor.value.eicIssueDate)
        }

        // TODO PDJB-1679: Remove this test when the EIC_ISSUE_DATE flag is removed
        @Test
        fun `sends EIC confirmation email with the expiry date when the EIC issue date flag is disabled`() {
            setMockPrincipal()
            val compliance = createComplianceWithLastModifiedDate()
            val issueDate = LocalDate.now().minusYears(1)

            whenever(mockFeatureFlagManager.checkFeature(EIC_ISSUE_DATE)).thenReturn(false)
            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.updateElectricalSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                electricalSafety =
                    MockPropertyComplianceData.createElectricalSafetyDetailsDataModel(
                        certType = CertificateType.Eic,
                        eicIssueDate = issueDate,
                    ),
            )

            verify(mockComplianceUpdateConfirmationSender).sendEmail(
                eq(requireNotNull(mockLoggedInLandlord.email)),
                eq(
                    ComplianceUpdateConfirmationEmail(
                        landlordName = mockLoggedInLandlord.name,
                        multiLineAddress = mockPropertyOwnership.address.toMultiLineAddress(),
                        registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(mockPropertyOwnership.registrationNumber),
                        dashboardUrl = URI("https://test.example.com"),
                        newCertificateUrl = URI("https://test.example.com/compliance"),
                        complianceUpdateType = ComplianceUpdateConfirmationEmail.UpdateType.CERTIFICATE_ADDED,
                        certificateType = "electrical safety certificate",
                        certificateTypeLabel = "Electrical safety certificate (EIC)",
                        certificateDate = issueDate.plusYears(5).format(dateFormatter),
                        certificateDateHeading = "Expiry date",
                    ),
                ),
            )
        }

        // TODO PDJB-1679: Remove the flag stub when the EIC_ISSUE_DATE flag is removed
        @Test
        fun `sends EIC confirmation and joint landlord emails with the issue date when the EIC issue date flag is enabled`() {
            val otherLandlord =
                MockLandlordData.createIndividualLandlord(
                    baseUser = MockLandlordData.createPrsdbUser("other-base-user-id"),
                    name = "Other Landlord",
                    email = "other@example.com",
                )
            val propertyOwnership =
                MockLandlordData.createPropertyOwnership(landlords = mutableSetOf(mockLoggedInLandlord, otherLandlord))
            setMockPrincipal()
            val compliance = MockPropertyComplianceData.createPropertyCompliance(propertyOwnership = propertyOwnership)
            ReflectionTestUtils.setField(compliance, "createdDate", Instant.EPOCH)
            ReflectionTestUtils.setField(compliance, "lastModifiedDate", initialLastModifiedDate)
            val issueDate = LocalDate.now().minusYears(1)

            whenever(mockFeatureFlagManager.checkFeature(EIC_ISSUE_DATE)).thenReturn(true)
            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.updateElectricalSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                electricalSafety =
                    MockPropertyComplianceData.createElectricalSafetyDetailsDataModel(
                        certType = CertificateType.Eic,
                        eicIssueDate = issueDate,
                    ),
            )

            fun expectedEmail(
                landlordName: String,
                isJointLandlord: Boolean,
            ) = ComplianceUpdateConfirmationEmail(
                landlordName = landlordName,
                multiLineAddress = propertyOwnership.address.toMultiLineAddress(),
                registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber),
                dashboardUrl = URI("https://test.example.com"),
                newCertificateUrl = URI("https://test.example.com/compliance"),
                complianceUpdateType = ComplianceUpdateConfirmationEmail.UpdateType.CERTIFICATE_ADDED,
                certificateType = "electrical safety certificate",
                certificateTypeLabel = "Electrical safety certificate (EIC)",
                certificateDate = issueDate.format(dateFormatter),
                certificateDateHeading = "Issue date",
                isJointLandlord = isJointLandlord,
            )
            verify(mockComplianceUpdateConfirmationSender).sendEmail(
                eq(requireNotNull(mockLoggedInLandlord.email)),
                eq(expectedEmail(mockLoggedInLandlord.name, isJointLandlord = false)),
            )
            verify(mockComplianceUpdateConfirmationSender).sendEmailToLandlord(
                eq(otherLandlord),
                eq(expectedEmail(otherLandlord.name, isJointLandlord = true)),
            )
        }

        // TODO PDJB-1679: Remove the flag stub when the EIC_ISSUE_DATE flag is removed
        @Test
        fun `sends letting agent EIC notification with the issue date when the EIC issue date flag is enabled`() {
            val propertyOwnership =
                MockLandlordData.createPropertyOwnership(landlords = mutableSetOf(mockLoggedInLandlord))
            val compliance = MockPropertyComplianceData.createPropertyCompliance(propertyOwnership = propertyOwnership)
            ReflectionTestUtils.setField(compliance, "createdDate", Instant.EPOCH)
            ReflectionTestUtils.setField(compliance, "lastModifiedDate", initialLastModifiedDate)
            val issueDate = LocalDate.now().minusYears(1)

            whenever(mockFeatureFlagManager.checkFeature(EIC_ISSUE_DATE)).thenReturn(true)
            whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(null)
            whenever(mockPropertyOwnershipService.getCurrentUserIsAuthorizedToEditRecord(propertyOwnership.id)).thenReturn(true)
            whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyOwnership.id)).thenReturn(URI("http://property"))
            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId)).thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>())).thenAnswer { it.arguments[0] }

            propertyComplianceService.updateElectricalSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                electricalSafety =
                    MockPropertyComplianceData.createElectricalSafetyDetailsDataModel(
                        certType = CertificateType.Eic,
                        eicIssueDate = issueDate,
                    ),
            )

            verify(mockLettingAgentComplianceUpdateSender).sendEmailToLandlord(
                eq(mockLoggedInLandlord),
                eq(
                    LettingAgentComplianceUpdateNotificationEmail(
                        recipientName = mockLoggedInLandlord.name,
                        multiLineAddress = propertyOwnership.address.toMultiLineAddress(),
                        registrationNumber =
                            RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber).toString(),
                        certificateType = "electrical safety certificate",
                        certificateTypeLabel = "Electrical safety certificate",
                        certificateDate = issueDate.format(dateFormatter),
                        certificateDateHeading = "Issue date",
                        propertyRecordUrl = "http://property",
                    ),
                ),
            )
        }

        @Test
        fun `sends expired electrical safety confirmation email when an EIC issue date more than 5 years ago is provided`() {
            setMockPrincipal()
            val compliance = createComplianceWithLastModifiedDate()

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.updateElectricalSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                electricalSafety =
                    MockPropertyComplianceData.createElectricalSafetyDetailsDataModel(
                        certType = CertificateType.Eic,
                        eicIssueDate = LocalDate.now().minusYears(6),
                    ),
            )

            verify(mockComplianceUpdateConfirmationSender).sendEmail(
                eq(requireNotNull(mockLoggedInLandlord.email)),
                eq(
                    ComplianceUpdateConfirmationEmail(
                        landlordName = mockLoggedInLandlord.name,
                        multiLineAddress = mockPropertyOwnership.address.toMultiLineAddress(),
                        registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(mockPropertyOwnership.registrationNumber),
                        dashboardUrl = URI("https://test.example.com"),
                        newCertificateUrl = URI("https://test.example.com/compliance"),
                        complianceUpdateType = ComplianceUpdateConfirmationEmail.UpdateType.EXPIRED_CERTIFICATE_UNOCCUPIED,
                        certificateType = "electrical safety certificate",
                        certificateTypeLabel = "Electrical safety certificate (EIC)",
                    ),
                ),
            )
        }

        @Test
        fun `sets up virus scan callbacks for electrical safety uploads`() {
            setMockPrincipal()
            val eicrUpload = FileUpload(FileUploadStatus.QUARANTINED, "eicr-1", "pdf", "etag1", "v1")
            val compliance = createComplianceWithLastModifiedDate()

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }
            whenever(fileUploadRepository.getReferenceById(10L)).thenReturn(eicrUpload)

            propertyComplianceService.updateElectricalSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                electricalSafety =
                    MockPropertyComplianceData.createElectricalSafetyDetailsDataModel(
                        certType = CertificateType.Eicr,
                        eicrExpiryDate = LocalDate.of(2030, 3, 20),
                        uploadIds = listOf(10L),
                    ),
            )

            verify(mockVirusScanCallbackService).updateCallbacksToOwner(10L, propertyOwnershipId, CertificateType.Eicr)
        }

        @Test
        fun `clears electricalSafetyCertProvideLater when electrical safety is updated`() {
            setMockPrincipal()
            val compliance = createComplianceWithLastModifiedDate()
            compliance.electricalSafetyCertProvideLater = true

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.updateElectricalSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                electricalSafety =
                    MockPropertyComplianceData.createElectricalSafetyDetailsDataModel(
                        certType = CertificateType.Eicr,
                        eicrExpiryDate = LocalDate.of(2030, 3, 20),
                    ),
            )

            val captor = captor<PropertyCompliance>()
            verify(mockPropertyComplianceRepository).save(captor.capture())
            assertEquals(false, captor.value.electricalSafetyCertProvideLater)
        }

        @Test
        fun `does not set up virus scan callbacks for gas safety`() {
            setMockPrincipal()
            val eicrUpload = FileUpload(FileUploadStatus.QUARANTINED, "eicr-1", "pdf", "etag1", "v1")
            val compliance = createComplianceWithLastModifiedDate()

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }
            whenever(fileUploadRepository.getReferenceById(10L)).thenReturn(eicrUpload)

            propertyComplianceService.updateElectricalSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                electricalSafety =
                    MockPropertyComplianceData.createElectricalSafetyDetailsDataModel(
                        certType = CertificateType.Eicr,
                        eicrExpiryDate = LocalDate.of(2030, 3, 20),
                        uploadIds = listOf(10L),
                    ),
            )

            verify(mockVirusScanCallbackService, never()).updateCallbacksToOwner(
                any<Long>(),
                any(),
                eq(CertificateType.GasSafetyCert),
            )
        }

        @Test
        fun `throws UpdateConflictException when lastModifiedDate does not match`() {
            val compliance = createComplianceWithLastModifiedDate(Instant.parse("2025-06-01T00:00:00Z"))

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)

            assertThrows<UpdateConflictException> {
                propertyComplianceService.updateElectricalSafety(
                    propertyOwnershipId = propertyOwnershipId,
                    initialLastModifiedDate = initialLastModifiedDate,
                    electricalSafety = MockPropertyComplianceData.createElectricalSafetyDetailsDataModel(certType = CertificateType.Eicr),
                )
            }

            verify(mockPropertyComplianceRepository, never()).save(any<PropertyCompliance>())
        }

        @Test
        fun `throws EntityNotFoundException when no compliance record exists`() {
            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(null)

            assertThrows<EntityNotFoundException> {
                propertyComplianceService.updateElectricalSafety(
                    propertyOwnershipId = propertyOwnershipId,
                    initialLastModifiedDate = initialLastModifiedDate,
                    electricalSafety = MockPropertyComplianceData.createElectricalSafetyDetailsDataModel(certType = CertificateType.Eicr),
                )
            }
        }

        @Test
        fun `does not set up virus scan callbacks when no file uploads provided`() {
            setMockPrincipal()
            val compliance = createComplianceWithLastModifiedDate()

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.updateElectricalSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                electricalSafety =
                    MockPropertyComplianceData.createElectricalSafetyDetailsDataModel(
                        certType = CertificateType.Eicr,
                        eicrExpiryDate = LocalDate.of(2030, 3, 20),
                    ),
            )

            verify(mockVirusScanCallbackService, never()).updateCallbacksToOwner(any<Long>(), any(), any())
        }

        @Test
        fun `clears electrical safety fields when no cert type provided`() {
            val compliance = createComplianceWithLastModifiedDate()
            compliance.eicIssueDate = LocalDate.of(2024, 1, 1)

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.updateElectricalSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                electricalSafety = MockPropertyComplianceData.createElectricalSafetyDetailsDataModel(),
            )

            val captor = captor<PropertyCompliance>()
            verify(mockPropertyComplianceRepository).save(captor.capture())
            val saved = captor.value
            assertNull(saved.eicrExpiryDate)
            assertNull(saved.eicIssueDate)
            assertNull(saved.electricalCertType)
            assertTrue(saved.electricalSafetyFileUploads.isEmpty())
        }

        @Test
        fun `sends valid EICR confirmation email with the expiry date when certificate is uploaded and not expired`() {
            setMockPrincipal()
            val eicrUpload = FileUpload(FileUploadStatus.QUARANTINED, "eicr-1", "pdf", "etag1", "v1")
            val compliance = createComplianceWithLastModifiedDate()
            val expiryDate = LocalDate.now().plusYears(1)

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }
            whenever(fileUploadRepository.getReferenceById(10L)).thenReturn(eicrUpload)

            propertyComplianceService.updateElectricalSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                electricalSafety =
                    MockPropertyComplianceData.createElectricalSafetyDetailsDataModel(
                        certType = CertificateType.Eicr,
                        eicrExpiryDate = expiryDate,
                        uploadIds = listOf(10L),
                    ),
            )

            verify(mockComplianceUpdateConfirmationSender).sendEmail(
                eq(requireNotNull(mockLoggedInLandlord.email)),
                eq(
                    ComplianceUpdateConfirmationEmail(
                        landlordName = mockLoggedInLandlord.name,
                        multiLineAddress = mockPropertyOwnership.address.toMultiLineAddress(),
                        registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(mockPropertyOwnership.registrationNumber),
                        dashboardUrl = URI("https://test.example.com"),
                        newCertificateUrl = URI("https://test.example.com/compliance"),
                        complianceUpdateType = ComplianceUpdateConfirmationEmail.UpdateType.CERTIFICATE_ADDED,
                        certificateType = "electrical safety certificate",
                        certificateTypeLabel = "Electrical safety certificate (EICR)",
                        certificateDate = expiryDate.format(dateFormatter),
                        certificateDateHeading = "Expiry date",
                    ),
                ),
            )
        }

        @Test
        fun `sends letting agent electrical notification with a plain certificate label when a letting agent adds the certificate`() {
            val propertyOwnership =
                MockLandlordData.createPropertyOwnership(landlords = mutableSetOf(mockLoggedInLandlord))
            val compliance = MockPropertyComplianceData.createPropertyCompliance(propertyOwnership = propertyOwnership)
            ReflectionTestUtils.setField(compliance, "createdDate", Instant.EPOCH)
            ReflectionTestUtils.setField(compliance, "lastModifiedDate", initialLastModifiedDate)
            val expiryDate = LocalDate.now().plusYears(1)

            whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(null)
            whenever(mockPropertyOwnershipService.getCurrentUserIsAuthorizedToEditRecord(propertyOwnership.id)).thenReturn(true)
            whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyOwnership.id)).thenReturn(URI("http://property"))
            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId)).thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>())).thenAnswer { it.arguments[0] }
            whenever(fileUploadRepository.getReferenceById(10L))
                .thenReturn(FileUpload(FileUploadStatus.QUARANTINED, "eicr-1", "pdf", "etag1", "v1"))

            propertyComplianceService.updateElectricalSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                electricalSafety =
                    MockPropertyComplianceData.createElectricalSafetyDetailsDataModel(
                        certType = CertificateType.Eicr,
                        eicrExpiryDate = expiryDate,
                        uploadIds = listOf(10L),
                    ),
            )

            verify(mockLettingAgentComplianceUpdateSender).sendEmailToLandlord(
                eq(mockLoggedInLandlord),
                eq(
                    LettingAgentComplianceUpdateNotificationEmail(
                        recipientName = mockLoggedInLandlord.name,
                        multiLineAddress = propertyOwnership.address.toMultiLineAddress(),
                        registrationNumber =
                            RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber).toString(),
                        certificateType = "electrical safety certificate",
                        certificateTypeLabel = "Electrical safety certificate",
                        certificateDate = expiryDate.format(dateFormatter),
                        propertyRecordUrl = "http://property",
                    ),
                ),
            )
            verify(mockComplianceUpdateConfirmationSender, never()).sendEmail(any(), any())
            verify(mockComplianceUpdateConfirmationSender, never()).sendEmailToLandlord(any(), any())
        }

        @Test
        fun `sends expired unoccupied electrical safety confirmation email when certificate is expired and property is unoccupied`() {
            setMockPrincipal()
            val eicrUpload = FileUpload(FileUploadStatus.QUARANTINED, "eicr-1", "pdf", "etag1", "v1")
            val compliance = createComplianceWithLastModifiedDate()
            val expiryDate = LocalDate.now().minusDays(1)

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }
            whenever(fileUploadRepository.getReferenceById(10L)).thenReturn(eicrUpload)

            propertyComplianceService.updateElectricalSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                electricalSafety =
                    MockPropertyComplianceData.createElectricalSafetyDetailsDataModel(
                        certType = CertificateType.Eicr,
                        eicrExpiryDate = expiryDate,
                        uploadIds = listOf(10L),
                    ),
            )

            verify(mockComplianceUpdateConfirmationSender).sendEmail(
                eq(requireNotNull(mockLoggedInLandlord.email)),
                eq(
                    ComplianceUpdateConfirmationEmail(
                        landlordName = mockLoggedInLandlord.name,
                        multiLineAddress = mockPropertyOwnership.address.toMultiLineAddress(),
                        registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(mockPropertyOwnership.registrationNumber),
                        dashboardUrl = URI("https://test.example.com"),
                        newCertificateUrl = URI("https://test.example.com/compliance"),
                        complianceUpdateType = ComplianceUpdateConfirmationEmail.UpdateType.EXPIRED_CERTIFICATE_UNOCCUPIED,
                        certificateType = "electrical safety certificate",
                        certificateTypeLabel = "Electrical safety certificate (EICR)",
                    ),
                ),
            )
        }

        @Test
        fun `sends expired occupied electrical safety confirmation email when certificate is expired and property is occupied`() {
            setMockPrincipal()
            val eicrUpload = FileUpload(FileUploadStatus.QUARANTINED, "eicr-1", "pdf", "etag1", "v1")
            val occupiedPropertyOwnership = createOccupiedPropertyOwnership()
            val compliance =
                MockPropertyComplianceData.createPropertyCompliance(propertyOwnership = occupiedPropertyOwnership)
            ReflectionTestUtils.setField(compliance, "createdDate", Instant.EPOCH)
            ReflectionTestUtils.setField(compliance, "lastModifiedDate", initialLastModifiedDate)
            val expiryDate = LocalDate.now().minusDays(1)

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }
            whenever(fileUploadRepository.getReferenceById(10L)).thenReturn(eicrUpload)

            propertyComplianceService.updateElectricalSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                electricalSafety =
                    MockPropertyComplianceData.createElectricalSafetyDetailsDataModel(
                        certType = CertificateType.Eicr,
                        eicrExpiryDate = expiryDate,
                        uploadIds = listOf(10L),
                    ),
            )

            verify(mockComplianceUpdateConfirmationSender).sendEmail(
                eq(requireNotNull(mockLoggedInLandlord.email)),
                eq(
                    ComplianceUpdateConfirmationEmail(
                        landlordName = mockLoggedInLandlord.name,
                        multiLineAddress = occupiedPropertyOwnership.address.toMultiLineAddress(),
                        registrationNumber =
                            RegistrationNumberDataModel.fromRegistrationNumber(
                                occupiedPropertyOwnership.registrationNumber,
                            ),
                        dashboardUrl = URI("https://test.example.com"),
                        newCertificateUrl = URI("https://test.example.com/compliance"),
                        complianceUpdateType = ComplianceUpdateConfirmationEmail.UpdateType.EXPIRED_CERTIFICATE_OCCUPIED,
                        certificateType = "electrical safety certificate",
                        certificateTypeLabel = "Electrical safety certificate (EICR)",
                        deadlineDate =
                            LocalDate
                                .now()
                                .plusDays(PROVIDE_LATER_DEADLINE_DAYS.toLong())
                                .format(dateFormatter),
                    ),
                ),
            )
        }

        @Test
        fun `sends expired unoccupied electrical safety confirmation email when certificate is expired and no uploads are provided`() {
            setMockPrincipal()
            val compliance = createComplianceWithLastModifiedDate()
            val expiryDate = LocalDate.now().minusDays(1)

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.updateElectricalSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                electricalSafety =
                    MockPropertyComplianceData.createElectricalSafetyDetailsDataModel(
                        certType = CertificateType.Eicr,
                        eicrExpiryDate = expiryDate,
                        uploadIds = emptyList(),
                    ),
            )

            verify(mockComplianceUpdateConfirmationSender).sendEmail(
                eq(requireNotNull(mockLoggedInLandlord.email)),
                eq(
                    ComplianceUpdateConfirmationEmail(
                        landlordName = mockLoggedInLandlord.name,
                        multiLineAddress = mockPropertyOwnership.address.toMultiLineAddress(),
                        registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(mockPropertyOwnership.registrationNumber),
                        dashboardUrl = URI("https://test.example.com"),
                        newCertificateUrl = URI("https://test.example.com/compliance"),
                        complianceUpdateType = ComplianceUpdateConfirmationEmail.UpdateType.EXPIRED_CERTIFICATE_UNOCCUPIED,
                        certificateType = "electrical safety certificate",
                        certificateTypeLabel = "Electrical safety certificate (EICR)",
                    ),
                ),
            )
        }

        @Test
        fun `sends expired occupied electrical safety confirmation email when certificate is expired and no uploads are provided`() {
            setMockPrincipal()
            val occupiedPropertyOwnership = createOccupiedPropertyOwnership()
            val compliance =
                MockPropertyComplianceData.createPropertyCompliance(propertyOwnership = occupiedPropertyOwnership)
            ReflectionTestUtils.setField(compliance, "createdDate", Instant.EPOCH)
            ReflectionTestUtils.setField(compliance, "lastModifiedDate", initialLastModifiedDate)
            val expiryDate = LocalDate.now().minusDays(1)

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.updateElectricalSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                electricalSafety =
                    MockPropertyComplianceData.createElectricalSafetyDetailsDataModel(
                        certType = CertificateType.Eicr,
                        eicrExpiryDate = expiryDate,
                        uploadIds = emptyList(),
                    ),
            )

            verify(mockComplianceUpdateConfirmationSender).sendEmail(
                eq(requireNotNull(mockLoggedInLandlord.email)),
                eq(
                    ComplianceUpdateConfirmationEmail(
                        landlordName = mockLoggedInLandlord.name,
                        multiLineAddress = occupiedPropertyOwnership.address.toMultiLineAddress(),
                        registrationNumber =
                            RegistrationNumberDataModel.fromRegistrationNumber(
                                occupiedPropertyOwnership.registrationNumber,
                            ),
                        dashboardUrl = URI("https://test.example.com"),
                        newCertificateUrl = URI("https://test.example.com/compliance"),
                        complianceUpdateType = ComplianceUpdateConfirmationEmail.UpdateType.EXPIRED_CERTIFICATE_OCCUPIED,
                        certificateType = "electrical safety certificate",
                        certificateTypeLabel = "Electrical safety certificate (EICR)",
                        deadlineDate =
                            LocalDate
                                .now()
                                .plusDays(PROVIDE_LATER_DEADLINE_DAYS.toLong())
                                .format(dateFormatter),
                    ),
                ),
            )
        }

        @Test
        fun `does not send confirmation email when no electrical safety expiry date is provided`() {
            val compliance = createComplianceWithLastModifiedDate()

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.updateElectricalSafety(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                electricalSafety = MockPropertyComplianceData.createElectricalSafetyDetailsDataModel(),
            )

            verify(mockComplianceUpdateConfirmationSender, never()).sendEmail(any(), any())
            verify(mockComplianceUpdateConfirmationSender, never()).sendEmailToLandlord(any(), any())
        }
    }

    @Nested
    inner class UpdateEpc {
        @Test
        fun `updates EPC fields, mees exemption and tenancy check on the compliance record`() {
            setMockPrincipal()
            val epcUrl = "https://example.com/epc/1234-5678-9012-3456-7890"
            val expiryDate = DateTimeHelper().getCurrentDateInUK().minus(5, DAY).toJavaLocalDate()
            val energyRating = "F"
            val compliance = createComplianceWithLastModifiedDate()

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.updateEpc(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                epc =
                    MockPropertyComplianceData.createEpcDetailsDataModel(
                        certificateUrl = epcUrl,
                        expiryDate = expiryDate,
                        energyRating = energyRating,
                        tenancyStartedBeforeExpiry = true,
                        meesExemptionReason = MeesExemptionReason.HIGH_COST,
                    ),
            )

            val captor = captor<PropertyCompliance>()
            verify(mockPropertyComplianceRepository).save(captor.capture())
            val saved = captor.value
            assertEquals(epcUrl, saved.epcUrl)
            assertEquals(expiryDate, saved.epcExpiryDate)
            assertEquals(energyRating, saved.epcEnergyRating)
            assertEquals(true, saved.tenancyStartedBeforeEpcExpiry)
            assertNull(saved.epcExemptionReason)
            assertEquals(MeesExemptionReason.HIGH_COST, saved.epcMeesExemptionReason)
        }

        @Test
        fun `updates EPC fields with an Epc exemption reason`() {
            val compliance = createComplianceWithLastModifiedDate()

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.updateEpc(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                epc = MockPropertyComplianceData.createEpcDetailsDataModel(exemptionReason = EpcExemptionReason.DUE_FOR_DEMOLITION),
            )

            val captor = captor<PropertyCompliance>()
            verify(mockPropertyComplianceRepository).save(captor.capture())
            val saved = captor.value
            assertNull(saved.epcUrl)
            assertNull(saved.epcExpiryDate)
            assertNull(saved.epcEnergyRating)
            assertNull(saved.tenancyStartedBeforeEpcExpiry)
            assertEquals(EpcExemptionReason.DUE_FOR_DEMOLITION, saved.epcExemptionReason)
            assertNull(saved.epcMeesExemptionReason)
        }

        @Test
        fun `clears EPC fields when EPC is missing`() {
            val compliance = createComplianceWithLastModifiedDate()

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.updateEpc(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                epc = MockPropertyComplianceData.createEpcDetailsDataModel(),
            )

            val captor = captor<PropertyCompliance>()
            verify(mockPropertyComplianceRepository).save(captor.capture())
            val saved = captor.value
            assertNull(saved.epcUrl)
            assertNull(saved.epcExpiryDate)
            assertNull(saved.epcEnergyRating)
            assertNull(saved.tenancyStartedBeforeEpcExpiry)
            assertNull(saved.epcExemptionReason)
            assertNull(saved.epcMeesExemptionReason)
        }

        @Test
        fun `clears epcProvideLater when EPC is updated`() {
            setMockPrincipal()
            val compliance = createComplianceWithLastModifiedDate()
            compliance.epcProvideLater = true

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.updateEpc(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                epc =
                    MockPropertyComplianceData.createEpcDetailsDataModel(
                        certificateUrl = "https://example.com/epc/1234-5678-9012-3456-7890",
                        expiryDate = LocalDate.now().plusYears(5),
                        energyRating = "C",
                    ),
            )

            val captor = captor<PropertyCompliance>()
            verify(mockPropertyComplianceRepository).save(captor.capture())
            assertEquals(false, captor.value.epcProvideLater)
        }

        @Test
        fun `throws UpdateConflictException when lastModifiedDate does not match`() {
            val compliance = createComplianceWithLastModifiedDate(Instant.parse("2025-06-01T00:00:00Z"))

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)

            assertThrows<UpdateConflictException> {
                propertyComplianceService.updateEpc(
                    propertyOwnershipId = propertyOwnershipId,
                    initialLastModifiedDate = initialLastModifiedDate,
                    epc = MockPropertyComplianceData.createEpcDetailsDataModel(certificateUrl = "https://example.com/epc/1234"),
                )
            }

            verify(mockPropertyComplianceRepository, never()).save(any<PropertyCompliance>())
        }

        @Test
        fun `throws EntityNotFoundException when no compliance record exists`() {
            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(null)

            assertThrows<EntityNotFoundException> {
                propertyComplianceService.updateEpc(
                    propertyOwnershipId = propertyOwnershipId,
                    initialLastModifiedDate = initialLastModifiedDate,
                    epc = MockPropertyComplianceData.createEpcDetailsDataModel(certificateUrl = "https://example.com/epc/1234"),
                )
            }
        }

        @Test
        fun `sends letting agent EPC notification when a letting agent adds the certificate`() {
            val propertyOwnership =
                MockLandlordData.createPropertyOwnership(landlords = mutableSetOf(mockLoggedInLandlord))
            val compliance = MockPropertyComplianceData.createPropertyCompliance(propertyOwnership = propertyOwnership)
            ReflectionTestUtils.setField(compliance, "createdDate", Instant.EPOCH)
            ReflectionTestUtils.setField(compliance, "lastModifiedDate", initialLastModifiedDate)
            val expiryDate = LocalDate.now().plusYears(5)

            whenever(mockUserToLandlordService.getCurrentLandlordForUserOrNull()).thenReturn(null)
            whenever(mockPropertyOwnershipService.getCurrentUserIsAuthorizedToEditRecord(propertyOwnership.id)).thenReturn(true)
            whenever(mockAbsoluteUrlProvider.buildPropertyDetailsUri(propertyOwnership.id)).thenReturn(URI("http://property"))
            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId)).thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>())).thenAnswer { it.arguments[0] }

            propertyComplianceService.updateEpc(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                epc =
                    MockPropertyComplianceData.createEpcDetailsDataModel(
                        certificateUrl = "https://example.com/epc/1234-5678-9012-3456-7890",
                        expiryDate = expiryDate,
                        energyRating = "C",
                    ),
            )

            verify(mockLettingAgentComplianceUpdateSender).sendEmailToLandlord(
                eq(mockLoggedInLandlord),
                eq(
                    LettingAgentComplianceUpdateNotificationEmail(
                        recipientName = mockLoggedInLandlord.name,
                        multiLineAddress = propertyOwnership.address.toMultiLineAddress(),
                        registrationNumber =
                            RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber).toString(),
                        certificateType = "energy performance certificate (EPC)",
                        certificateTypeLabel = "Energy performance certificate (EPC)",
                        certificateDate = expiryDate.format(dateFormatter),
                        propertyRecordUrl = "http://property",
                    ),
                ),
            )
            verify(mockComplianceUpdateConfirmationSender, never()).sendEmail(any(), any())
            verify(mockComplianceUpdateConfirmationSender, never()).sendEmailToLandlord(any(), any())
        }

        @Test
        fun `sends valid EPC confirmation email when EPC URL is provided and not expired`() {
            setMockPrincipal()
            val compliance = createComplianceWithLastModifiedDate()
            val expiryDate = LocalDate.now().plusYears(5)

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.updateEpc(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                epc =
                    MockPropertyComplianceData.createEpcDetailsDataModel(
                        certificateUrl = "https://example.com/epc/1234-5678-9012-3456-7890",
                        expiryDate = expiryDate,
                        energyRating = "C",
                    ),
            )

            verify(mockComplianceUpdateConfirmationSender).sendEmail(
                eq(requireNotNull(mockLoggedInLandlord.email)),
                eq(
                    ComplianceUpdateConfirmationEmail(
                        landlordName = mockLoggedInLandlord.name,
                        multiLineAddress = mockPropertyOwnership.address.toMultiLineAddress(),
                        registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(mockPropertyOwnership.registrationNumber),
                        dashboardUrl = URI("https://test.example.com"),
                        newCertificateUrl = URI("https://test.example.com/compliance"),
                        complianceUpdateType = ComplianceUpdateConfirmationEmail.UpdateType.CERTIFICATE_ADDED,
                        certificateType = "energy performance certificate (EPC)",
                        certificateTypeLabel = "Energy performance certificate (EPC)",
                        certificateDate = expiryDate.format(dateFormatter),
                    ),
                ),
            )
        }

        @Test
        fun `sends expired unoccupied EPC confirmation email when EPC is expired and property is unoccupied`() {
            setMockPrincipal()
            val compliance = createComplianceWithLastModifiedDate()
            val expiryDate = LocalDate.now().minusDays(1)

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.updateEpc(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                epc =
                    MockPropertyComplianceData.createEpcDetailsDataModel(
                        certificateUrl = "https://example.com/epc/1234-5678-9012-3456-7890",
                        expiryDate = expiryDate,
                        energyRating = "C",
                    ),
            )

            verify(mockComplianceUpdateConfirmationSender).sendEmail(
                eq(requireNotNull(mockLoggedInLandlord.email)),
                eq(
                    ComplianceUpdateConfirmationEmail(
                        landlordName = mockLoggedInLandlord.name,
                        multiLineAddress = mockPropertyOwnership.address.toMultiLineAddress(),
                        registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(mockPropertyOwnership.registrationNumber),
                        dashboardUrl = URI("https://test.example.com"),
                        newCertificateUrl = URI("https://test.example.com/compliance"),
                        complianceUpdateType = ComplianceUpdateConfirmationEmail.UpdateType.EXPIRED_CERTIFICATE_UNOCCUPIED,
                        certificateType = "energy performance certificate (EPC)",
                        certificateTypeLabel = "Energy performance certificate (EPC)",
                    ),
                ),
            )
        }

        @Test
        fun `sends expired occupied EPC confirmation email when EPC is expired and property is occupied`() {
            setMockPrincipal()
            val occupiedPropertyOwnership = createOccupiedPropertyOwnership()
            val compliance =
                MockPropertyComplianceData.createPropertyCompliance(propertyOwnership = occupiedPropertyOwnership)
            ReflectionTestUtils.setField(compliance, "createdDate", Instant.EPOCH)
            ReflectionTestUtils.setField(compliance, "lastModifiedDate", initialLastModifiedDate)
            val expiryDate = LocalDate.now().minusDays(1)

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.updateEpc(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                epc =
                    MockPropertyComplianceData.createEpcDetailsDataModel(
                        certificateUrl = "https://example.com/epc/1234-5678-9012-3456-7890",
                        expiryDate = expiryDate,
                        energyRating = "C",
                    ),
            )

            verify(mockComplianceUpdateConfirmationSender).sendEmail(
                eq(requireNotNull(mockLoggedInLandlord.email)),
                eq(
                    ComplianceUpdateConfirmationEmail(
                        landlordName = mockLoggedInLandlord.name,
                        multiLineAddress = occupiedPropertyOwnership.address.toMultiLineAddress(),
                        registrationNumber =
                            RegistrationNumberDataModel.fromRegistrationNumber(
                                occupiedPropertyOwnership.registrationNumber,
                            ),
                        dashboardUrl = URI("https://test.example.com"),
                        newCertificateUrl = URI("https://test.example.com/compliance"),
                        complianceUpdateType = ComplianceUpdateConfirmationEmail.UpdateType.EXPIRED_EPC_OCCUPIED,
                        certificateType = "energy performance certificate (EPC)",
                        certificateTypeLabel = "Energy performance certificate (EPC)",
                    ),
                ),
            )
        }

        @Test
        fun `does not send confirmation email when no EPC URL is provided`() {
            val compliance = createComplianceWithLastModifiedDate()

            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(compliance)
            whenever(mockPropertyComplianceRepository.save(any<PropertyCompliance>()))
                .thenAnswer { it.arguments[0] }

            propertyComplianceService.updateEpc(
                propertyOwnershipId = propertyOwnershipId,
                initialLastModifiedDate = initialLastModifiedDate,
                epc = MockPropertyComplianceData.createEpcDetailsDataModel(),
            )

            verify(mockComplianceUpdateConfirmationSender, never()).sendEmail(any(), any())
            verify(mockComplianceUpdateConfirmationSender, never()).sendEmailToLandlord(any(), any())
        }
    }

    @ParameterizedTest(name = "{1} when expiry date {0}")
    @MethodSource("provideElectricalSafetyExpiryDates")
    fun `isElectricalSafetyExpired is`(
        expiryDate: LocalDate,
        expectedIsExpired: Boolean,
    ) {
        listOf(CertificateType.Eic, CertificateType.Eicr).forEach { certType ->
            val propertyCompliance =
                PropertyComplianceBuilder()
                    .withElectricalSafety(expiryDate, certType = certType)
                    .build()
            assertEquals(
                expectedIsExpired,
                propertyComplianceService.isElectricalSafetyExpired(propertyCompliance),
                "for $certType",
            )
        }
    }

    @Test
    fun `isElectricalSafetyExpired throws when the electrical cert type is missing`() {
        val propertyCompliance =
            PropertyComplianceBuilder()
                .withElectricalSafety(LocalDate.now().minusYears(1), certType = null)
                .build()

        assertThrows<PrsdbWebException> {
            propertyComplianceService.isElectricalSafetyExpired(propertyCompliance)
        }
    }

    @Test
    fun `isElectricalSafetyExpired throws when the electrical cert type is missing but an EIC issue date is stored`() {
        val propertyCompliance = PropertyComplianceBuilder().build()
        propertyCompliance.eicIssueDate = LocalDate.now().minusYears(1)

        assertThrows<PrsdbWebException> {
            propertyComplianceService.isElectricalSafetyExpired(propertyCompliance)
        }
    }

    @Test
    fun `isElectricalSafetyExpired returns null when there is no electrical certificate`() {
        val propertyCompliance = PropertyComplianceBuilder().build()

        assertNull(propertyComplianceService.isElectricalSafetyExpired(propertyCompliance))
    }

    @Test
    fun `isElectricalSafetyMissing is true when there is no electrical certificate`() {
        val propertyCompliance = PropertyComplianceBuilder().build()

        assertTrue(propertyComplianceService.isElectricalSafetyMissing(propertyCompliance))
    }

    @Test
    fun `isElectricalSafetyMissing is false when an electrical certificate is present`() {
        val propertyCompliance =
            PropertyComplianceBuilder().withElectricalSafety(certType = CertificateType.Eicr).build()

        assertFalse(propertyComplianceService.isElectricalSafetyMissing(propertyCompliance))
    }

    // Records created between the migrations that added the expiry date and the cert type columns hold a date
    // with no cert type. They must keep reporting the stored date rather than appearing to have no certificate.
    @Test
    fun `isElectricalSafetyMissing is false when a date is stored without a cert type`() {
        val propertyCompliance =
            PropertyComplianceBuilder().withElectricalSafety(LocalDate.now().plusYears(1), certType = null).build()

        assertFalse(propertyComplianceService.isElectricalSafetyMissing(propertyCompliance))
    }

    @Nested
    inner class EicDateTests {
        private fun eicComplianceWithIssueDate(issueDate: LocalDate): PropertyCompliance =
            PropertyComplianceBuilder().withElectricalCertType(CertificateType.Eic).build().apply {
                eicIssueDate = issueDate
            }

        @Test
        fun `getEicIssueDate returns the stored issue date`() {
            val propertyCompliance = eicComplianceWithIssueDate(LocalDate.of(2025, 6, 1))

            assertEquals(LocalDate.of(2025, 6, 1), propertyComplianceService.getEicIssueDate(propertyCompliance))
        }

        @Test
        fun `getEicExpiryDate derives the expiry date from the stored issue date`() {
            val propertyCompliance = eicComplianceWithIssueDate(LocalDate.of(2025, 6, 1))

            assertEquals(LocalDate.of(2030, 6, 1), propertyComplianceService.getEicExpiryDate(propertyCompliance))
        }

        @Test
        fun `getEicIssueDate throws when the record is not an EIC`() {
            val propertyCompliance =
                PropertyComplianceBuilder().withElectricalSafety(certType = CertificateType.Eicr).build()

            assertThrows<PrsdbWebException> { propertyComplianceService.getEicIssueDate(propertyCompliance) }
        }

        private fun eicComplianceWithLastModifiedDate(): PropertyCompliance {
            val propertyCompliance =
                PropertyComplianceBuilder().withElectricalSafety(certType = CertificateType.Eic).build()
            ReflectionTestUtils.setField(propertyCompliance, "createdDate", Instant.EPOCH)
            ReflectionTestUtils.setField(propertyCompliance, "lastModifiedDate", initialLastModifiedDate)
            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(propertyCompliance)
            return propertyCompliance
        }

        @Test
        fun `setEicIssueDate stores the issue date and saves`() {
            val propertyCompliance = eicComplianceWithLastModifiedDate()

            propertyComplianceService.setEicIssueDate(propertyOwnershipId, initialLastModifiedDate, LocalDate.of(2025, 6, 1))

            assertEquals(LocalDate.of(2025, 6, 1), propertyCompliance.eicIssueDate)
            verify(mockPropertyComplianceRepository).save(propertyCompliance)
        }

        @Test
        fun `setEicExpiryDate stores the derived issue date and saves`() {
            val propertyCompliance = eicComplianceWithLastModifiedDate()

            propertyComplianceService.setEicExpiryDate(propertyOwnershipId, initialLastModifiedDate, LocalDate.of(2030, 6, 1))

            assertEquals(LocalDate.of(2025, 6, 1), propertyCompliance.eicIssueDate)
            verify(mockPropertyComplianceRepository).save(propertyCompliance)
        }

        @Test
        fun `setEicExpiryDate throws when the record was modified after the update session started`() {
            eicComplianceWithLastModifiedDate()

            assertThrows<UpdateConflictException> {
                propertyComplianceService.setEicExpiryDate(
                    propertyOwnershipId,
                    initialLastModifiedDate.plusSeconds(1),
                    LocalDate.of(2030, 6, 1),
                )
            }
            verify(mockPropertyComplianceRepository, never()).save(any<PropertyCompliance>())
        }

        @Test
        fun `setEicIssueDate throws when the record was modified after the update session started`() {
            eicComplianceWithLastModifiedDate()

            assertThrows<UpdateConflictException> {
                propertyComplianceService.setEicIssueDate(
                    propertyOwnershipId,
                    initialLastModifiedDate.plusSeconds(1),
                    LocalDate.of(2025, 6, 1),
                )
            }
            verify(mockPropertyComplianceRepository, never()).save(any<PropertyCompliance>())
        }

        @Test
        fun `setEicExpiryDate throws when the record is not an EIC`() {
            val propertyCompliance =
                PropertyComplianceBuilder().withElectricalSafety(certType = CertificateType.Eicr).build()
            whenever(mockPropertyComplianceRepository.findByPropertyOwnership_Id(propertyOwnershipId))
                .thenReturn(propertyCompliance)

            assertThrows<PrsdbWebException> {
                propertyComplianceService.setEicExpiryDate(propertyOwnershipId, initialLastModifiedDate, LocalDate.of(2030, 6, 1))
            }
            verify(mockPropertyComplianceRepository, never()).save(any<PropertyCompliance>())
        }

        @Test
        fun `getElectricalSafetyExpiryDate derives the expiry date through the EIC date service for an EIC`() {
            val derivedExpiryDate = LocalDate.of(2030, 6, 1)
            val propertyCompliance = PropertyComplianceBuilder().withElectricalCertType(CertificateType.Eic).build()
            val eicDateService = mock<EicDateService>()
            whenever(eicDateService.expiryDateFrom(propertyCompliance)).thenReturn(derivedExpiryDate)

            assertEquals(
                derivedExpiryDate,
                PropertyComplianceService.getElectricalSafetyExpiryDate(propertyCompliance, eicDateService),
            )
        }

        @Test
        fun `getElectricalSafetyExpiryDate returns the stored expiry date for an EICR without using the EIC date service`() {
            val storedExpiryDate = LocalDate.of(2030, 6, 1)
            val propertyCompliance =
                PropertyComplianceBuilder()
                    .withElectricalSafety(expiryDate = storedExpiryDate, certType = CertificateType.Eicr)
                    .build()
            val eicDateService = mock<EicDateService>()

            assertEquals(
                storedExpiryDate,
                PropertyComplianceService.getElectricalSafetyExpiryDate(propertyCompliance, eicDateService),
            )
            verify(eicDateService, never()).expiryDateFrom(any())
        }

        @Test
        fun `getElectricalSafetyExpiryDate returns the stored expiry date when there is no cert type`() {
            val storedExpiryDate = LocalDate.of(2030, 6, 1)
            val propertyCompliance =
                PropertyComplianceBuilder()
                    .withElectricalSafety(expiryDate = storedExpiryDate, certType = null)
                    .build()
            val eicDateService = mock<EicDateService>()

            assertEquals(
                storedExpiryDate,
                PropertyComplianceService.getElectricalSafetyExpiryDate(propertyCompliance, eicDateService),
            )
            verify(eicDateService, never()).expiryDateFrom(any())
        }

        @Test
        fun `getComplianceStatus uses the EIC expiry date from the EIC date service`() {
            val expiryDate = LocalDate.of(2000, 6, 1)
            val propertyCompliance =
                PropertyComplianceBuilder()
                    .withOccupiedPropertyOwnership()
                    .withElectricalSafety(expiryDate = expiryDate, certType = CertificateType.Eic)
                    .build()

            val complianceStatus = propertyComplianceService.getComplianceStatus(propertyCompliance)

            assertEquals(expiryDate, complianceStatus.electricalSafetyExpiryDate)
            assertEquals(ComplianceCertStatus.EXPIRED, complianceStatus.electricalSafetyStatus)
        }

        @Test
        fun `getComplianceStatus preserves EICR expiry`() {
            val expiryDate = LocalDate.now(DateTimeHelper.UK_ZONE).plusDays(1)
            val eicrCompliance =
                PropertyComplianceBuilder()
                    .withOccupiedPropertyOwnership()
                    .withElectricalSafety(expiryDate = expiryDate, certType = CertificateType.Eicr)
                    .build()
            val eicrStatus = propertyComplianceService.getComplianceStatus(eicrCompliance)

            assertEquals(expiryDate, eicrStatus.electricalSafetyExpiryDate)
        }

        @Test
        fun `getComplianceStatus sets the EIC issue date when EIC_ISSUE_DATE is enabled`() {
            whenever(mockFeatureFlagManager.checkFeature(EIC_ISSUE_DATE)).thenReturn(true)
            val issueDate = LocalDate.of(2025, 6, 1)
            val propertyCompliance =
                PropertyComplianceBuilder()
                    .withOccupiedPropertyOwnership()
                    .withEicIssueDate(issueDate)
                    .build()

            val complianceStatus = propertyComplianceService.getComplianceStatus(propertyCompliance)

            assertEquals(issueDate, complianceStatus.eicIssueDate)
        }

        // TODO PDJB-1679: Remove this test when the EIC_ISSUE_DATE flag is removed
        @Test
        fun `getComplianceStatus does not set the EIC issue date when EIC_ISSUE_DATE is disabled`() {
            whenever(mockFeatureFlagManager.checkFeature(EIC_ISSUE_DATE)).thenReturn(false)
            val propertyCompliance =
                PropertyComplianceBuilder()
                    .withOccupiedPropertyOwnership()
                    .withEicIssueDate(LocalDate.of(2025, 6, 1))
                    .build()

            val complianceStatus = propertyComplianceService.getComplianceStatus(propertyCompliance)

            assertNull(complianceStatus.eicIssueDate)
        }
    }

    companion object {
        @JvmStatic
        private fun provideElectricalSafetyExpiryDates() =
            arrayOf(
                arguments(named("was yesterday", LocalDate.now().minusDays(1)), true),
                arguments(named("is today", LocalDate.now()), false),
                arguments(named("is tomorrow", LocalDate.now().plusDays(1)), false),
            )
    }
}
