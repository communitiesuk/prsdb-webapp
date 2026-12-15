package uk.gov.communities.prsdb.webapp.services

import jakarta.transaction.Transactional
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.MethodSource
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.ArgumentCaptor.captor
import org.mockito.Mock
import org.mockito.Mockito.lenient
import org.mockito.Mockito.verify
import org.mockito.internal.matchers.apachecommons.ReflectionEquals
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.times
import org.mockito.kotlin.whenever
import org.springframework.dao.QueryTimeoutException
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import uk.gov.communities.prsdb.webapp.constants.ENGLAND_OR_WALES
import uk.gov.communities.prsdb.webapp.constants.enums.CharityRegulator
import uk.gov.communities.prsdb.webapp.constants.enums.GoverningBodyMemberType
import uk.gov.communities.prsdb.webapp.constants.enums.RegistrationNumberType
import uk.gov.communities.prsdb.webapp.database.entity.Address
import uk.gov.communities.prsdb.webapp.database.entity.IndividualLandlord
import uk.gov.communities.prsdb.webapp.database.entity.OrganisationalLandlord
import uk.gov.communities.prsdb.webapp.database.entity.PrsdbUser
import uk.gov.communities.prsdb.webapp.database.entity.RegistrationNumber
import uk.gov.communities.prsdb.webapp.database.repository.IndividualLandlordRepository
import uk.gov.communities.prsdb.webapp.database.repository.LandlordRepository
import uk.gov.communities.prsdb.webapp.database.repository.OrganisationLandlordRepository
import uk.gov.communities.prsdb.webapp.exceptions.RepositoryQueryTimeoutException
import uk.gov.communities.prsdb.webapp.exceptions.UpdateConflictException
import uk.gov.communities.prsdb.webapp.models.dataModels.AddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.EntityLastModifiedBy
import uk.gov.communities.prsdb.webapp.models.dataModels.GoverningBodyMemberDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.LandlordSearchResultDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.updateModels.IndividualLandlordUpdateModel
import uk.gov.communities.prsdb.webapp.models.dataModels.updateModels.OrganisationLandlordUpdateModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.IndividualLandlordUpdateConfirmation
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.OrganisationalLandlordUpdateConfirmation
import uk.gov.communities.prsdb.webapp.models.viewModels.searchResultModels.LandlordSearchResultViewModel
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData.Companion.createAddress
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData.Companion.createIndividualLandlord
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData.Companion.createLandlordSearchResultDataModel
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData.Companion.createOrgLandlord
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData.Companion.createPrsdbUser
import java.net.URI
import java.time.LocalDate
import java.time.MonthDay
import java.util.Optional
import kotlin.reflect.full.hasAnnotation
import kotlin.test.assertNull

@ExtendWith(MockitoExtension::class)
class LandlordServiceTests {
    @Mock
    private lateinit var mockIndividualLandlordRepository: IndividualLandlordRepository

    @Mock
    private lateinit var mockOrganisationLandlordRepository: OrganisationLandlordRepository

    @Mock
    private lateinit var mockLandlordRepository: LandlordRepository

    @Mock
    private lateinit var mockUserToLandlordService: UserToLandlordService

    @Mock
    private lateinit var mockAddressService: AddressService

    @Mock
    private lateinit var mockRegistrationNumberService: RegistrationNumberService

    @Mock
    private lateinit var mockBackUrlStorageService: BackUrlStorageService

    @Mock
    private lateinit var individualUpdateConfirmationSender: EmailNotificationService<IndividualLandlordUpdateConfirmation>

    @Mock
    private lateinit var orgUpdateConfirmationSender: EmailNotificationService<OrganisationalLandlordUpdateConfirmation>

    @Mock
    private lateinit var absoluteUrlProvider: AbsoluteUrlProvider

    @Mock
    private lateinit var mockOrganisationGoverningBodyMemberService: OrganisationGoverningBodyMemberService

    @Mock
    private lateinit var mockCurrentUserService: CurrentUserService

    @Mock
    private lateinit var mockSystemOperatorService: SystemOperatorService

    private lateinit var landlordService: LandlordService

    @BeforeEach
    fun setup() {
        landlordService =
            LandlordService(
                mockIndividualLandlordRepository,
                mockOrganisationLandlordRepository,
                mockLandlordRepository,
                mockUserToLandlordService,
                mockAddressService,
                mockRegistrationNumberService,
                mockBackUrlStorageService,
                individualUpdateConfirmationSender,
                orgUpdateConfirmationSender,
                absoluteUrlProvider,
                mockOrganisationGoverningBodyMemberService,
                mockCurrentUserService,
                mockSystemOperatorService,
            )
    }

    @Test
    fun `getAnniversary returns the landlord's anniversary as a MonthDay`() {
        val landlord = createIndividualLandlord()
        landlord.setAnniversaryIfAbsent(MonthDay.of(3, 15))
        whenever(mockLandlordRepository.findById(landlord.id)).thenReturn(Optional.of(landlord))

        val result = landlordService.getAnniversary(landlord.id)

        assertEquals(MonthDay.of(3, 15), result)
    }

    @Test
    fun `getAnniversary returns null when the landlord has no anniversary set`() {
        val landlord = createIndividualLandlord()
        whenever(mockLandlordRepository.findById(landlord.id)).thenReturn(Optional.of(landlord))

        val result = landlordService.getAnniversary(landlord.id)

        assertNull(result)
    }

    @Test
    fun `getAnniversary returns null when the landlord does not exist`() {
        whenever(mockLandlordRepository.findById(999L)).thenReturn(Optional.empty())

        val result = landlordService.getAnniversary(999L)

        assertNull(result)
    }

    @Test
    fun `retrieveLandlordById returns an individual landlord`() {
        val landlord = createIndividualLandlord()
        whenever(mockLandlordRepository.findById(landlord.id)).thenReturn(Optional.of(landlord))

        val result = landlordService.retrieveLandlordById(landlord.id)

        assertEquals(landlord, result)
    }

    @Test
    fun `retrieveLandlordById returns an organisation landlord`() {
        val landlord = createOrgLandlord()
        whenever(mockLandlordRepository.findById(landlord.id)).thenReturn(Optional.of(landlord))

        val result = landlordService.retrieveLandlordById(landlord.id)

        assertEquals(landlord, result)
    }

    @Test
    fun `retrieveLandlordById returns null when landlord does not exist`() {
        whenever(mockLandlordRepository.findById(123L)).thenReturn(Optional.empty())

        val result = landlordService.retrieveLandlordById(123L)

        assertNull(result)
    }

    @Test
    fun `createIndividualLandlord creates a landlord and returns the landlord created`() {
        // Arrange
        val addressDataModel = AddressDataModel("1 Example Road, EG1 2AB")

        val baseUser = PrsdbUser("baseUserId")
        val address = Address(addressDataModel)
        val registrationNumber = RegistrationNumber(RegistrationNumberType.LANDLORD, 1233456)

        val expectedLandlord =
            IndividualLandlord(
                baseUser,
                "name",
                "example@email.com",
                "07123456789",
                address,
                registrationNumber,
                ENGLAND_OR_WALES,
                true,
                true,
                null,
                LocalDate.of(1990, 1, 1),
            )

        whenever(mockAddressService.findOrCreateAddress(addressDataModel)).thenReturn(address)
        whenever(mockRegistrationNumberService.createRegistrationNumber(RegistrationNumberType.LANDLORD)).thenReturn(
            registrationNumber,
        )
        whenever(mockIndividualLandlordRepository.save(any())).thenReturn(expectedLandlord)

        // Act
        val createdLandlord =
            landlordService.createIndividualLandlord(
                baseUser,
                "name",
                "example@email.com",
                "07123456789",
                addressDataModel,
                ENGLAND_OR_WALES,
                true,
                true,
                dateOfBirth = LocalDate.of(1990, 1, 1),
            )

        // Assert
        val landlordCaptor = captor<IndividualLandlord>()
        verify(mockIndividualLandlordRepository).save(landlordCaptor.capture())
        assertTrue(ReflectionEquals(expectedLandlord, "id").matches(landlordCaptor.value))

        assertEquals(expectedLandlord, createdLandlord)
    }

    @Nested
    inner class CreateOrganisationLandlordTests {
        private val orgAddressDataModel = AddressDataModel("1 Org Street, OG1 2AB", postcode = "OG1 2AB")
        private val trusteeAddressDataModel = AddressDataModel("2 Trustee Road, TR1 3CD", postcode = "TR1 3CD")

        private val orgAddress = Address(orgAddressDataModel)
        private val trusteeAddress = Address(trusteeAddressDataModel)
        private val registrationNumber = RegistrationNumber(RegistrationNumberType.LANDLORD, 9999999)

        @BeforeEach
        fun stubCommonDependencies() {
            whenever(mockAddressService.findOrCreateAddress(orgAddressDataModel)).thenReturn(orgAddress)
            whenever(mockRegistrationNumberService.createRegistrationNumber(RegistrationNumberType.LANDLORD))
                .thenReturn(registrationNumber)
            whenever(mockOrganisationLandlordRepository.save(any())).thenAnswer { it.arguments[0] }
        }

        private fun createOrganisationLandlord(
            leadTrusteeName: String? = null,
            leadTrusteeDateOfBirth: LocalDate? = null,
            leadTrusteeEmail: String? = null,
            leadTrusteePhoneNumber: String? = null,
            leadTrusteeAddress: AddressDataModel? = null,
        ): OrganisationalLandlord =
            landlordService.createOrganisationLandlord(
                organisationName = "Test Org",
                organisationAddress = orgAddressDataModel,
                organisationEmail = "org@test.com",
                organisationPhoneNumber = "020 1234 5678",
                isCompany = true,
                isCharity = false,
                isTrust = false,
                companyNumber = "12345678",
                charityRegisteredWith = null,
                charityNumber = null,
                leadTrusteeName = leadTrusteeName,
                leadTrusteeDateOfBirth = leadTrusteeDateOfBirth,
                leadTrusteeEmail = leadTrusteeEmail,
                leadTrusteePhoneNumber = leadTrusteePhoneNumber,
                leadTrusteeAddress = leadTrusteeAddress,
                mainContactName = "Main Contact",
                mainContactEmail = "main@test.com",
                mainContactPhoneNumber = "071",
                registrantName = "Registrant",
                registrantDateOfBirth = LocalDate.of(1990, 1, 1),
                registrantEmail = "registrant@test.com",
                registrantPhoneNumber = "072",
            )

        @Test
        fun `creates an organisation landlord and returns it`() {
            val result = createOrganisationLandlord()

            val landlordCaptor = captor<OrganisationalLandlord>()
            verify(mockOrganisationLandlordRepository).save(landlordCaptor.capture())

            val saved = landlordCaptor.value
            assertEquals("Test Org", saved.name)
            assertEquals(orgAddress, saved.address)
            assertEquals("org@test.com", saved.wholeOrgEmail)
            assertEquals("020 1234 5678", saved.phoneNumber)
            assertEquals(true, saved.isCompany)
            assertEquals(false, saved.isCharity)
            assertEquals(false, saved.isTrust)
            assertEquals("12345678", saved.companyNumber)
            assertEquals("Main Contact", saved.mainContactName)
            assertEquals("main@test.com", saved.mainContactEmail)
            assertEquals("071", saved.mainContactPhone)
            assertEquals("Registrant", saved.registrantName)
            assertEquals(LocalDate.of(1990, 1, 1), saved.registrantDateOfBirth)
            assertEquals("registrant@test.com", saved.registrantEmail)
            assertEquals("072", saved.registrantPhoneNumber)
            assertEquals(registrationNumber, saved.registrationNumber)
            assertTrue(saved.isActive)
            assertEquals(result, saved)
        }

        @Test
        fun `resolves lead trustee address when provided`() {
            whenever(mockAddressService.findOrCreateAddress(trusteeAddressDataModel)).thenReturn(trusteeAddress)

            createOrganisationLandlord(
                leadTrusteeName = "Jane Trustee",
                leadTrusteeDateOfBirth = LocalDate.of(1980, 6, 15),
                leadTrusteeEmail = "trustee@test.com",
                leadTrusteePhoneNumber = "07999",
                leadTrusteeAddress = trusteeAddressDataModel,
            )

            verify(mockAddressService, times(2)).findOrCreateAddress(any())

            val landlordCaptor = captor<OrganisationalLandlord>()
            verify(mockOrganisationLandlordRepository).save(landlordCaptor.capture())
            assertEquals(trusteeAddress, landlordCaptor.value.leadTrusteeAddress)
        }

        @Test
        fun `does not resolve lead trustee address when null`() {
            createOrganisationLandlord(leadTrusteeAddress = null)

            verify(mockAddressService, times(1)).findOrCreateAddress(any())

            val landlordCaptor = captor<OrganisationalLandlord>()
            verify(mockOrganisationLandlordRepository).save(landlordCaptor.capture())
            assertNull(landlordCaptor.value.leadTrusteeAddress)
        }
    }

    @Nested
    inner class SearchForLandlordsTests {
        @Test
        fun `searchForLandlords returns results linking to the system operator view when isSystemOperatorView is true`() {
            // Arrange
            val searchTerm = "searchTerm"
            val systemOperatorBaseUserId = "systemOperatorBaseUserId"
            val pageRequest = PageRequest.of(0, 25)
            val matchingLandlords = listOf(createLandlordSearchResultDataModel())
            whenever(
                mockLandlordRepository.searchMatching(
                    searchTerm,
                    systemOperatorBaseUserId,
                    pageable = pageRequest,
                    includeOrganisationLandlords = true,
                ),
            ).thenReturn(PageImpl(matchingLandlords))
            val currentUrlKey = 77
            whenever(mockBackUrlStorageService.storeCurrentUrlReturningKey()).thenReturn(currentUrlKey)

            // Act
            val searchResults =
                landlordService.searchForLandlords(
                    searchTerm,
                    systemOperatorBaseUserId,
                    requestedPageIndex = 0,
                    pageSize = 25,
                    isSystemOperatorView = true,
                )

            // Assert
            val expectedSearchResults =
                matchingLandlords.map { LandlordSearchResultViewModel.fromDataModel(it, currentUrlKey, isSystemOperatorView = true) }
            assertEquals(expectedSearchResults, searchResults.content)
        }

        @Test
        fun `searchForLandlords returns a corresponding list of LandlordSearchResultViewModels`() {
            // Arrange
            val searchTerm = "searchTerm"
            val lcUserBaseId = "lcUserBaseId"
            val requestedPageNumber = 0
            val pageSize = 25
            val pageRequest = PageRequest.of(requestedPageNumber, pageSize)

            val matchingLandlords =
                listOf(
                    createLandlordSearchResultDataModel(),
                    createLandlordSearchResultDataModel(),
                    createLandlordSearchResultDataModel(),
                )
            whenever(mockLandlordRepository.searchMatching(searchTerm, lcUserBaseId, pageable = pageRequest))
                .thenReturn(PageImpl(matchingLandlords))

            val currentUrlKey = 77
            whenever(mockBackUrlStorageService.storeCurrentUrlReturningKey()).thenReturn(currentUrlKey)

            // Act
            val searchResults =
                landlordService.searchForLandlords(
                    searchTerm,
                    lcUserBaseId,
                    requestedPageIndex = requestedPageNumber,
                    pageSize = pageSize,
                )

            // Assert
            val expectedSearchResults =
                matchingLandlords.map {
                    LandlordSearchResultViewModel.fromDataModel(
                        it,
                        currentUrlKey,
                    )
                }
            assertEquals(expectedSearchResults, searchResults.content)
        }

        @Test
        fun `searchForLandlords returns a corresponding list of LandlordSearchResultViewModels (LRN searchTerm)`() {
            // Arrange
            val searchTerm = "L-CCCC-CCCC"
            val searchLRN =
                RegistrationNumberDataModel.parseTypeOrNull(searchTerm, RegistrationNumberType.LANDLORD)!!.number
            val lcUserBaseId = "lcUserBaseId"
            val requestedPageNumber = 0
            val pageSize = 25
            val pageRequest = PageRequest.of(requestedPageNumber, pageSize)

            val matchingLandlord = listOf(createLandlordSearchResultDataModel())
            whenever(
                mockLandlordRepository.searchMatchingLRN(
                    searchLRN,
                    lcUserBaseId,
                    pageable = pageRequest,
                ),
            ).thenReturn(PageImpl(matchingLandlord))

            val currentUrlKey = 79
            whenever(mockBackUrlStorageService.storeCurrentUrlReturningKey()).thenReturn(currentUrlKey)

            // Act
            val searchResults =
                landlordService.searchForLandlords(
                    searchTerm,
                    lcUserBaseId,
                    requestedPageIndex = requestedPageNumber,
                    pageSize = pageSize,
                )

            // Assert
            val expectedSearchResults =
                matchingLandlord.map {
                    LandlordSearchResultViewModel.fromDataModel(
                        it,
                        currentUrlKey,
                    )
                }
            assertEquals(expectedSearchResults, searchResults.content)
        }

        @Test
        fun `searchForLandlords returns no results when given a non-landlord registration number`() {
            // Arrange
            val searchTerm = "P-CCCC-CCCC"
            val lcUserBaseId = "lcUserBaseId"
            val requestedPageNumber = 0
            val pageSize = 25
            val pageRequest = PageRequest.of(requestedPageNumber, pageSize)

            whenever(mockLandlordRepository.searchMatching(searchTerm, lcUserBaseId, pageable = pageRequest))
                .thenReturn(Page.empty())

            // Act
            val searchResults =
                landlordService.searchForLandlords(
                    searchTerm,
                    lcUserBaseId,
                    requestedPageIndex = requestedPageNumber,
                    pageSize = pageSize,
                )

            // Assert
            val expectedSearchResults = emptyList<LandlordSearchResultViewModel>()
            assertEquals(expectedSearchResults, searchResults.content)
            verify(mockLandlordRepository, never()).searchMatchingLRN(any(), any(), any(), any(), any())
        }

        @Test
        fun `searchForLandlords returns no results when given a searchTerm that has no LRN or fuzzy search matches`() {
            // Arrange
            val searchTerm = "non-matching searchTerm"
            val lcUserBaseId = "lcUserBaseId"
            val requestedPageNumber = 0
            val pageSize = 25
            val pageRequest = PageRequest.of(requestedPageNumber, pageSize)

            whenever(mockLandlordRepository.searchMatching(searchTerm, lcUserBaseId, pageable = pageRequest))
                .thenReturn(Page.empty())

            // Act
            val searchResults =
                landlordService.searchForLandlords(
                    searchTerm,
                    lcUserBaseId,
                    requestedPageIndex = requestedPageNumber,
                    pageSize = pageSize,
                )

            // Assert
            val expectedSearchResults = emptyList<LandlordSearchResultViewModel>()
            assertEquals(expectedSearchResults, searchResults.content)
            verify(mockLandlordRepository, never()).searchMatchingLRN(any(), any(), any(), any(), any())
        }

        @Test
        fun `searchForLandlords returns the requested page of LandlordSearchResultViewModels`() {
            // Arrange
            val searchTerm = "searchTerm"
            val lcUserBaseId = "lcUserBaseId"
            val pageSize = 25

            val matchingLandlords =
                mutableListOf<LandlordSearchResultDataModel>().apply {
                    for (i in 1..40) {
                        add(createLandlordSearchResultDataModel())
                    }
                }

            val pageNumber1 = 0
            val pageRequest1 = PageRequest.of(pageNumber1, pageSize)
            val matchingLandlordsPage1 = matchingLandlords.subList(0, pageSize)
            whenever(mockLandlordRepository.searchMatching(searchTerm, lcUserBaseId, pageable = pageRequest1))
                .thenReturn(PageImpl(matchingLandlordsPage1))

            val pageNumber2 = 1
            val pageRequest2 = PageRequest.of(pageNumber2, pageSize)
            val matchingLandlordsPage2 = matchingLandlords.subList(pageSize, matchingLandlords.size)
            whenever(mockLandlordRepository.searchMatching(searchTerm, lcUserBaseId, pageable = pageRequest2))
                .thenReturn(PageImpl(matchingLandlordsPage2))

            val currentUrlKey = 77
            whenever(mockBackUrlStorageService.storeCurrentUrlReturningKey())
                .thenReturn(currentUrlKey)
                .thenReturn(currentUrlKey)

            // Act
            val searchResults1 =
                landlordService.searchForLandlords(
                    searchTerm,
                    lcUserBaseId,
                    requestedPageIndex = pageNumber1,
                    pageSize = pageSize,
                )

            val searchResults2 =
                landlordService.searchForLandlords(
                    searchTerm,
                    lcUserBaseId,
                    requestedPageIndex = pageNumber2,
                    pageSize = pageSize,
                )

            // Assert
            val expectedSearchResultsPage1 =
                matchingLandlordsPage1.map {
                    LandlordSearchResultViewModel.fromDataModel(it, currentUrlKey)
                }
            assertEquals(expectedSearchResultsPage1, searchResults1.content)

            val expectedSearchResultsPage2 =
                matchingLandlordsPage2.map {
                    LandlordSearchResultViewModel.fromDataModel(it, currentUrlKey)
                }
            assertEquals(expectedSearchResultsPage2, searchResults2.content)
        }

        @Test
        fun `searchForLandlords throws an exception when fuzzy searching times out`() {
            // Arrange
            val searchTerm = "searchTerm"
            val lcUserBaseId = "lcUserBaseId"
            val requestedPageNumber = 0
            val pageSize = 25
            val pageRequest = PageRequest.of(requestedPageNumber, pageSize)

            whenever(mockLandlordRepository.searchMatching(searchTerm, lcUserBaseId, pageable = pageRequest))
                .thenThrow(QueryTimeoutException("Query timed out"))

            // Act & Assert
            assertThrows<RepositoryQueryTimeoutException> {
                landlordService.searchForLandlords(
                    searchTerm,
                    lcUserBaseId,
                    requestedPageIndex = requestedPageNumber,
                    pageSize = pageSize,
                )
            }
        }

        @Test
        fun `searchForLandlords includes organisation landlords in an LRN search for the system operator view`() {
            // Arrange
            val searchTerm = "L-CCCC-CCCC"
            val searchLRN =
                RegistrationNumberDataModel.parseTypeOrNull(searchTerm, RegistrationNumberType.LANDLORD)!!.number
            val systemOperatorBaseUserId = "systemOperatorBaseUserId"
            val pageRequest = PageRequest.of(0, 25)
            whenever(mockLandlordRepository.searchMatchingLRN(any(), any(), any(), any(), any()))
                .thenReturn(PageImpl(listOf(createLandlordSearchResultDataModel())))

            // Act
            landlordService.searchForLandlords(
                searchTerm,
                systemOperatorBaseUserId,
                requestedPageIndex = 0,
                pageSize = 25,
                isSystemOperatorView = true,
            )

            // Assert
            verify(mockLandlordRepository).searchMatchingLRN(
                searchLRN,
                systemOperatorBaseUserId,
                pageable = pageRequest,
                includeOrganisationLandlords = true,
            )
        }

        // TODO PDJB-1280: Update this test once the LC search includes org LLs
        @Test
        fun `searchForLandlords excludes organisation landlords for the local council view`() {
            // Arrange
            val searchTerm = "searchTerm"
            val lcUserBaseId = "lcUserBaseId"
            val pageRequest = PageRequest.of(0, 25)
            whenever(mockLandlordRepository.searchMatching(any(), any(), any(), any(), any()))
                .thenReturn(PageImpl(emptyList()))

            // Act
            landlordService.searchForLandlords(
                searchTerm,
                lcUserBaseId,
                requestedPageIndex = 0,
                pageSize = 25,
            )

            // Assert
            verify(mockLandlordRepository).searchMatching(
                searchTerm,
                lcUserBaseId,
                pageable = pageRequest,
                includeOrganisationLandlords = false,
            )
        }
    }

    @Test
    fun `when update landlord is passed an update model, null fields provided do not change the entity`() {
        // Arrange
        val originalName = "original name"
        val originalEmail = "original email"
        val originalPhoneNumber = "original phone number"
        val originalDateOfBirth = LocalDate.of(1991, 1, 1)
        val landlordEntity =
            createIndividualLandlord(
                name = originalName,
                email = originalEmail,
                phoneNumber = originalPhoneNumber,
                dateOfBirth = originalDateOfBirth,
            )
        val updateModel = IndividualLandlordUpdateModel(null, null, null, null, null)

        whenever(mockUserToLandlordService.getCurrentLandlordForUser()).thenReturn(landlordEntity)

        // Act
        landlordService.updateIndividualLandlordForUser(updateModel) {}

        // Assert
        assertEquals(originalName, landlordEntity.name)
        assertEquals(originalEmail, landlordEntity.email)
        assertEquals(originalPhoneNumber, landlordEntity.phoneNumber)
        assertEquals(originalDateOfBirth, landlordEntity.dateOfBirth)
    }

    @Test
    fun `when update landlord is passed an update model, non-null fields provided are applied to the entity`() {
        // Arrange
        val landlordEntity =
            createIndividualLandlord(
                name = "original name",
                email = "original email",
                phoneNumber = "original phone number",
                address = createAddress("original address"),
                dateOfBirth = LocalDate.of(1991, 1, 1),
            )
        val newAddress = createAddress("new address")
        val updateModel =
            IndividualLandlordUpdateModel(
                "newEmail",
                "newName",
                "new phone number",
                AddressDataModel.fromAddress(newAddress),
                LocalDate.of(1992, 2, 2),
            )

        whenever(mockAddressService.findOrCreateAddress(updateModel.address!!)).thenReturn(newAddress)
        whenever(mockUserToLandlordService.getCurrentLandlordForUser()).thenReturn(landlordEntity)
        whenever(absoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(URI("example.com/landlord-dashboard"))

        // Act
        landlordService.updateIndividualLandlordForUser(updateModel) {}

        // Assert
        assertEquals(updateModel.name, landlordEntity.name)
        assertEquals(updateModel.email, landlordEntity.email)
        assertEquals(updateModel.phoneNumber, landlordEntity.phoneNumber)
        assertEquals(newAddress, landlordEntity.address)
        assertEquals(updateModel.dateOfBirth, landlordEntity.dateOfBirth)
    }

    @Test
    fun `updateLandlordAddress applies the new address to the entity`() {
        // Arrange
        val landlordEntity = createIndividualLandlord(address = createAddress("original address"))
        val newAddress = createAddress("new address")
        val newAddressDataModel = AddressDataModel.fromAddress(newAddress)

        whenever(mockAddressService.findOrCreateAddress(newAddressDataModel)).thenReturn(newAddress)
        whenever(mockUserToLandlordService.getCurrentLandlordForUser()).thenReturn(landlordEntity)
        whenever(absoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(URI("example.com/landlord-dashboard"))

        // Act
        landlordService.updateLandlordAddress(newAddressDataModel)

        // Assert
        assertEquals(newAddress, landlordEntity.address)
    }

    @ParameterizedTest
    @MethodSource("getUpdateAndExpectedEmailPairs")
    fun `when a landlord is updated, a corresponding email is sent to each relevant email`(
        updateModel: IndividualLandlordUpdateModel,
        expectedDetail: String,
    ) {
        // Arrange
        val originalEmailAddress = "original email"
        val landlordEntity =
            createIndividualLandlord(
                name = "original name",
                email = originalEmailAddress,
                phoneNumber = "original phone number",
                address = createAddress("original address"),
                dateOfBirth = LocalDate.of(1991, 1, 1),
            )
        updateModel.address?.let {
            val address = Address(updateModel.address)
            whenever(mockAddressService.findOrCreateAddress(it)).thenReturn(address)
        }
        whenever(mockUserToLandlordService.getCurrentLandlordForUser()).thenReturn(landlordEntity)
        val dashboardUrl = URI("example.com/landlord-dashboard")
        whenever(absoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(dashboardUrl)

        // Act
        landlordService.updateIndividualLandlordForUser(updateModel) {}

        // Assert
        val expectedEmailModel =
            IndividualLandlordUpdateConfirmation(
                landlordEntity.name,
                RegistrationNumberDataModel.fromRegistrationNumber(landlordEntity.registrationNumber).toString(),
                dashboardUrl,
                expectedDetail,
            )

        verify(individualUpdateConfirmationSender).sendEmail(
            eq(originalEmailAddress),
            eq(expectedEmailModel),
        )

        updateModel.email?.let {
            verify(individualUpdateConfirmationSender).sendEmail(
                eq(it),
                eq(expectedEmailModel),
            )
        }
    }

    @Test
    fun `when a landlord updates their email by case only, a single confirmation email is sent and the new casing is stored`() {
        // Arrange
        val originalEmailAddress = "landlord@example.com"
        val newCasingEmailAddress = "Landlord@Example.com"
        val landlordEntity =
            createIndividualLandlord(
                name = "original name",
                email = originalEmailAddress,
                phoneNumber = "original phone number",
                address = createAddress("original address"),
                dateOfBirth = LocalDate.of(1991, 1, 1),
            )
        val updateModel = IndividualLandlordUpdateModel(newCasingEmailAddress, null, null, null, null)
        whenever(mockUserToLandlordService.getCurrentLandlordForUser()).thenReturn(landlordEntity)
        whenever(absoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(URI("example.com/landlord-dashboard"))

        // Act
        val updatedLandlord = landlordService.updateIndividualLandlordForUser(updateModel) {}

        // Assert
        assertEquals(newCasingEmailAddress, (updatedLandlord as IndividualLandlord).email)
        verify(individualUpdateConfirmationSender, times(1)).sendEmail(eq(newCasingEmailAddress), any())
        verify(individualUpdateConfirmationSender, times(1)).sendEmail(any(), any())
    }

    @Test
    fun `when checkUpdateIsValid throws an exception, no update occurs`() {
        // Arrange
        val originalName = "original name"
        val originalEmail = "original email"
        val originalPhoneNumber = "original phone number"
        val originalDateOfBirth = LocalDate.of(1991, 1, 1)
        val landlordEntity =
            createIndividualLandlord(
                name = originalName,
                email = originalEmail,
                phoneNumber = originalPhoneNumber,
                dateOfBirth = originalDateOfBirth,
            )
        val newAddress = createAddress("new address")
        val updateModel =
            IndividualLandlordUpdateModel(
                "newEmail",
                "newName",
                "new phone number",
                AddressDataModel.fromAddress(newAddress),
                LocalDate.of(1992, 2, 2),
            )

        // Act
        try {
            landlordService.updateIndividualLandlordForUser(updateModel) { throw Exception("Invalid update") }
        } catch (_: Exception) {
            // Expected exception, do nothing
        }

        // Assert
        assertEquals(originalName, landlordEntity.name)
        assertEquals(originalEmail, landlordEntity.email)
        assertEquals(originalPhoneNumber, landlordEntity.phoneNumber)
        assertEquals(originalDateOfBirth, landlordEntity.dateOfBirth)
    }

    @Test
    fun `updateIndividualLandlordForUser is annotated with @Transactional`() {
        assertTrue(landlordService::updateIndividualLandlordForUser.hasAnnotation<Transactional>())
    }

    @Test
    fun `updateOrganisationLandlordForUser updates the organisation name`() {
        val orgLandlord = createOrgLandlord(name = "Old Org Name")
        whenever(mockUserToLandlordService.getCurrentOrganisationLandlordForUser()).thenReturn(orgLandlord)

        landlordService.updateOrganisationLandlordForUser(OrganisationLandlordUpdateModel(name = "New Org Name"))

        assertEquals("New Org Name", orgLandlord.name)
        verify(mockUserToLandlordService).getCurrentOrganisationLandlordForUser()
    }

    @Test
    fun `updateOrganisationLandlordForUser updates the organisation phone number`() {
        val orgLandlord = OrganisationalLandlord()
        orgLandlord.phoneNumber = "01111111111"
        whenever(mockUserToLandlordService.getCurrentOrganisationLandlordForUser()).thenReturn(orgLandlord)

        landlordService.updateOrganisationLandlordForUser(OrganisationLandlordUpdateModel(phoneNumber = "02222222222"))

        assertEquals("02222222222", orgLandlord.phoneNumber)
        verify(mockUserToLandlordService).getCurrentOrganisationLandlordForUser()
    }

    @Test
    fun `updateOrganisationLandlordForUser skips null fields`() {
        val orgLandlord = createOrgLandlord(name = "Old Org Name")
        whenever(mockUserToLandlordService.getCurrentOrganisationLandlordForUser()).thenReturn(orgLandlord)

        landlordService.updateOrganisationLandlordForUser(OrganisationLandlordUpdateModel(name = null))

        assertEquals("Old Org Name", orgLandlord.name)
    }

    @Test
    fun `updateOrganisationLandlordName updates the organisation name via updateOrganisationLandlordForUser`() {
        val orgLandlord = createOrgLandlord(name = "Old Org Name")
        whenever(mockUserToLandlordService.getCurrentOrganisationLandlordForUser()).thenReturn(orgLandlord)
        whenever(absoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(URI("example.com/landlord-dashboard"))
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(CurrentUserService.RegisteredUserDetails(name = "Admin User", email = "admin@example.com"))

        landlordService.updateOrganisationLandlordName("New Org Name")

        assertEquals("New Org Name", orgLandlord.name)
        verify(orgUpdateConfirmationSender).sendEmail(
            eq("admin@example.com"),
            eq(
                OrganisationalLandlordUpdateConfirmation(
                    recipientName = "Admin User",
                    organisationName = orgLandlord.name,
                    registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(orgLandlord.registrationNumber).toString(),
                    dashboardUrl = URI("example.com/landlord-dashboard"),
                    updatedDetail = "organisation name",
                ),
            ),
        )
    }

    @Test
    fun `updateOrganisationLandlordForUser is annotated with @Transactional`() {
        assertTrue(landlordService::updateOrganisationLandlordForUser.hasAnnotation<Transactional>())
    }

    @Test
    fun `updateOrganisationLandlordName is annotated with @Transactional`() {
        assertTrue(landlordService::updateOrganisationLandlordName.hasAnnotation<Transactional>())
    }

    @Test
    fun `updateOrganisationLandlordAddress applies the new address and sends a confirmation email`() {
        val orgLandlord = createOrgLandlord(address = createAddress("original address"))
        val newAddress = createAddress("new address")
        val newAddressDataModel = AddressDataModel.fromAddress(newAddress)
        whenever(mockAddressService.findOrCreateAddress(newAddressDataModel)).thenReturn(newAddress)
        whenever(mockUserToLandlordService.getCurrentOrganisationLandlordForUser()).thenReturn(orgLandlord)
        whenever(absoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(URI("example.com/landlord-dashboard"))
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(CurrentUserService.RegisteredUserDetails(name = "Admin User", email = "admin@example.com"))

        landlordService.updateOrganisationLandlordAddress(newAddressDataModel)

        assertEquals(newAddress, orgLandlord.address)
        verify(orgUpdateConfirmationSender).sendEmail(
            eq("admin@example.com"),
            eq(
                OrganisationalLandlordUpdateConfirmation(
                    recipientName = "Admin User",
                    organisationName = orgLandlord.name,
                    registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(orgLandlord.registrationNumber).toString(),
                    dashboardUrl = URI("example.com/landlord-dashboard"),
                    updatedDetail = "organisation address",
                ),
            ),
        )
    }

    @Test
    fun `updateOrganisationLandlordForUser updates the organisation email`() {
        val orgLandlord = createOrgLandlord(email = "old@example.com")
        whenever(mockUserToLandlordService.getCurrentOrganisationLandlordForUser()).thenReturn(orgLandlord)

        landlordService.updateOrganisationLandlordForUser(
            OrganisationLandlordUpdateModel(email = "new@example.com"),
        )

        assertEquals("new@example.com", orgLandlord.wholeOrgEmail)
    }

    @Test
    fun `updateOrganisationLandlordForUser skips null email field`() {
        val orgLandlord = createOrgLandlord(email = "existing@example.com")
        whenever(mockUserToLandlordService.getCurrentOrganisationLandlordForUser()).thenReturn(orgLandlord)

        landlordService.updateOrganisationLandlordForUser(OrganisationLandlordUpdateModel(email = null))

        assertEquals("existing@example.com", orgLandlord.wholeOrgEmail)
    }

    @Test
    fun `updateOrganisationLandlordEmail sends confirmation to the account email`() {
        val orgLandlord = createOrgLandlord(email = "old-contact@example.com")
        whenever(mockUserToLandlordService.getCurrentOrganisationLandlordForUser()).thenReturn(orgLandlord)
        whenever(absoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(URI("example.com/landlord-dashboard"))
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(CurrentUserService.RegisteredUserDetails(name = "Admin User", email = "admin@example.com"))

        landlordService.updateOrganisationLandlordEmail("new-contact@example.com")

        verify(orgUpdateConfirmationSender).sendEmail(
            eq("admin@example.com"),
            eq(
                OrganisationalLandlordUpdateConfirmation(
                    recipientName = "Admin User",
                    organisationName = orgLandlord.name,
                    registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(orgLandlord.registrationNumber).toString(),
                    dashboardUrl = URI("example.com/landlord-dashboard"),
                    updatedDetail = "organisation email address",
                ),
            ),
        )
    }

    @Test
    fun `updateOrganisationLandlordForUser does not send an email when no address is provided`() {
        val orgLandlord = createOrgLandlord()
        orgLandlord.name = "Old Org Name"
        whenever(mockUserToLandlordService.getCurrentOrganisationLandlordForUser()).thenReturn(orgLandlord)

        landlordService.updateOrganisationLandlordForUser(OrganisationLandlordUpdateModel(name = "New Org Name"))

        verify(orgUpdateConfirmationSender, never()).sendEmail(any(), any())
    }

    @Test
    fun `updateOrganisationLandlordAddress is annotated with @Transactional`() {
        assertTrue(landlordService::updateOrganisationLandlordAddress.hasAnnotation<Transactional>())
    }

    @Test
    fun `updateOrganisationLandlordEmail is annotated with @Transactional`() {
        assertTrue(landlordService::updateOrganisationLandlordEmail.hasAnnotation<Transactional>())
    }

    @Test
    fun `updateOrganisationLandlordForUser updates the main contact details`() {
        val orgLandlord =
            createOrgLandlord(
                mainContactName = "Old Name",
                mainContactEmail = "old@example.com",
                mainContactPhoneNumber = "07111111111",
            )
        whenever(mockUserToLandlordService.getCurrentOrganisationLandlordForUser()).thenReturn(orgLandlord)

        landlordService.updateOrganisationLandlordForUser(
            OrganisationLandlordUpdateModel(
                mainContactName = "New Name",
                mainContactEmail = "new@example.com",
                mainContactPhone = "07222222222",
            ),
        )

        assertEquals("New Name", orgLandlord.mainContactName)
        assertEquals("new@example.com", orgLandlord.mainContactEmail)
        assertEquals("07222222222", orgLandlord.mainContactPhone)
    }

    @Test
    fun `updateOrganisationLandlordMainContact sends a confirmation email`() {
        val orgLandlord = createOrgLandlord()
        whenever(mockUserToLandlordService.getCurrentOrganisationLandlordForUser()).thenReturn(orgLandlord)
        whenever(absoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(URI("example.com/landlord-dashboard"))
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(CurrentUserService.RegisteredUserDetails(name = "Admin User", email = "admin@example.com"))

        landlordService.updateOrganisationLandlordMainContact(
            name = "New Name",
            email = "new@example.com",
            phone = "07222222222",
        )

        verify(orgUpdateConfirmationSender).sendEmail(
            eq("admin@example.com"),
            eq(
                OrganisationalLandlordUpdateConfirmation(
                    recipientName = "Admin User",
                    organisationName = orgLandlord.name,
                    registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(orgLandlord.registrationNumber).toString(),
                    dashboardUrl = URI("example.com/landlord-dashboard"),
                    updatedDetail = "main contact",
                ),
            ),
        )
    }

    @Test
    fun `updateOrganisationLandlordMainContact is annotated with @Transactional`() {
        assertTrue(landlordService::updateOrganisationLandlordMainContact.hasAnnotation<Transactional>())
    }

    @Test
    fun `updateOrganisationLandlordPhoneNumber updates the phone number and sends a confirmation email`() {
        val orgLandlord = createOrgLandlord()
        orgLandlord.phoneNumber = "01111111111"
        whenever(mockUserToLandlordService.getCurrentOrganisationLandlordForUser()).thenReturn(orgLandlord)
        whenever(absoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(URI("example.com/landlord-dashboard"))
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(CurrentUserService.RegisteredUserDetails(name = "Admin User", email = "admin@example.com"))

        landlordService.updateOrganisationLandlordPhoneNumber("02222222222")

        assertEquals("02222222222", orgLandlord.phoneNumber)
        verify(orgUpdateConfirmationSender).sendEmail(
            eq("admin@example.com"),
            eq(
                OrganisationalLandlordUpdateConfirmation(
                    recipientName = "Admin User",
                    organisationName = orgLandlord.name,
                    registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(orgLandlord.registrationNumber).toString(),
                    dashboardUrl = URI("example.com/landlord-dashboard"),
                    updatedDetail = "organisation phone number",
                ),
            ),
        )
    }

    @Test
    fun `updateOrganisationLandlordPhoneNumber is annotated with @Transactional`() {
        assertTrue(landlordService::updateOrganisationLandlordPhoneNumber.hasAnnotation<Transactional>())
    }

    @Test
    fun `updateOrganisationalLandlordToRegisteredCompany sets the companyNumber and clears governing body members`() {
        val orgLandlord = createOrgLandlord(isCompany = false, companyNumber = null)
        whenever(mockUserToLandlordService.getCurrentOrganisationLandlordForUser()).thenReturn(orgLandlord)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(CurrentUserService.RegisteredUserDetails(name = "Admin User", email = "admin@example.com"))
        whenever(absoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(URI("example.com/landlord-dashboard"))

        landlordService.updateOrganisationalLandlordToRegisteredCompany("12345678")

        assertEquals("12345678", orgLandlord.companyNumber)
        verify(mockOrganisationGoverningBodyMemberService).clearGoverningBodyMembers(orgLandlord)
    }

    @Test
    fun `updateOrganisationalLandlordToRegisteredCompany does not change the organisation type flag`() {
        val orgLandlord = createOrgLandlord(isCompany = true, companyNumber = null)
        whenever(mockUserToLandlordService.getCurrentOrganisationLandlordForUser()).thenReturn(orgLandlord)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(CurrentUserService.RegisteredUserDetails(name = "Admin User", email = "admin@example.com"))
        whenever(absoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(URI("example.com/landlord-dashboard"))

        landlordService.updateOrganisationalLandlordToRegisteredCompany("12345678")

        assertTrue(orgLandlord.isCompany)
    }

    @Test
    fun `updateOrganisationalLandlordToRegisteredCompany sends a confirmation email`() {
        val orgLandlord = createOrgLandlord()
        whenever(mockUserToLandlordService.getCurrentOrganisationLandlordForUser()).thenReturn(orgLandlord)
        whenever(absoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(URI("example.com/landlord-dashboard"))
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(CurrentUserService.RegisteredUserDetails(name = "Admin User", email = "admin@example.com"))

        landlordService.updateOrganisationalLandlordToRegisteredCompany("12345678")

        verify(orgUpdateConfirmationSender).sendEmail(
            eq("admin@example.com"),
            eq(
                OrganisationalLandlordUpdateConfirmation(
                    recipientName = "Admin User",
                    organisationName = orgLandlord.name,
                    registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(orgLandlord.registrationNumber).toString(),
                    dashboardUrl = URI("example.com/landlord-dashboard"),
                    updatedDetail = "company registration information",
                ),
            ),
        )
    }

    @Test
    fun `updateOrganisationalLandlordToRegisteredCompany is annotated with @Transactional`() {
        assertTrue(landlordService::updateOrganisationalLandlordToRegisteredCompany.hasAnnotation<Transactional>())
    }

    @Test
    fun `updateOrganisationalLandlordToNonRegisteredCompany clears the companyNumber and sets governing body members`() {
        val orgLandlord = createOrgLandlord(isCompany = true, companyNumber = "12345678")
        whenever(mockUserToLandlordService.getCurrentOrganisationLandlordForUser()).thenReturn(orgLandlord)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(CurrentUserService.RegisteredUserDetails(name = "Admin User", email = "admin@example.com"))
        whenever(absoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(URI("example.com/landlord-dashboard"))
        val governingBodyMembers = listOf(mock<GoverningBodyMemberDataModel>())

        landlordService.updateOrganisationalLandlordToNonRegisteredCompany(governingBodyMembers)

        assertNull(orgLandlord.companyNumber)
        verify(mockOrganisationGoverningBodyMemberService).createGoverningBodyMembers(orgLandlord, governingBodyMembers)
    }

    @Test
    fun `updateOrganisationalLandlordToNonRegisteredCompany does not change the organisation type flag`() {
        val orgLandlord = createOrgLandlord(isCompany = true, companyNumber = "12345678")
        whenever(mockUserToLandlordService.getCurrentOrganisationLandlordForUser()).thenReturn(orgLandlord)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(CurrentUserService.RegisteredUserDetails(name = "Admin User", email = "admin@example.com"))
        whenever(absoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(URI("example.com/landlord-dashboard"))

        landlordService.updateOrganisationalLandlordToNonRegisteredCompany(emptyList())

        assertTrue(orgLandlord.isCompany)
    }

    @Test
    fun `updateOrganisationalLandlordToNonRegisteredCompany sends a confirmation email`() {
        val orgLandlord = createOrgLandlord()
        whenever(mockUserToLandlordService.getCurrentOrganisationLandlordForUser()).thenReturn(orgLandlord)
        whenever(absoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(URI("example.com/landlord-dashboard"))
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(CurrentUserService.RegisteredUserDetails(name = "Admin User", email = "admin@example.com"))

        landlordService.updateOrganisationalLandlordToNonRegisteredCompany(emptyList())

        verify(orgUpdateConfirmationSender).sendEmail(
            eq("admin@example.com"),
            eq(
                OrganisationalLandlordUpdateConfirmation(
                    recipientName = "Admin User",
                    organisationName = orgLandlord.name,
                    registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(orgLandlord.registrationNumber).toString(),
                    dashboardUrl = URI("example.com/landlord-dashboard"),
                    updatedDetail = "company registration information and governing body details",
                ),
            ),
        )
    }

    @Test
    fun `updateOrganisationalLandlordToNonRegisteredCompany is annotated with @Transactional`() {
        assertTrue(landlordService::updateOrganisationalLandlordToNonRegisteredCompany.hasAnnotation<Transactional>())
    }

    @Test
    fun `updateOrganisationLandlordType sends a confirmation email`() {
        val orgLandlord = createOrgLandlord()
        whenever(mockUserToLandlordService.getCurrentOrganisationLandlordForUser()).thenReturn(orgLandlord)
        val dashboardUrl = URI("example.com/landlord-dashboard")
        whenever(absoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(dashboardUrl)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(CurrentUserService.RegisteredUserDetails(name = "Admin User", email = "admin@example.com"))

        landlordService.updateOrganisationLandlordType(isCompany = false, isCharity = false, isTrust = false)

        val expectedEmailModel =
            OrganisationalLandlordUpdateConfirmation(
                recipientName = "Admin User",
                organisationName = orgLandlord.name,
                registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(orgLandlord.registrationNumber).toString(),
                dashboardUrl = dashboardUrl,
                updatedDetail = "organisation type",
            )
        verify(orgUpdateConfirmationSender).sendEmail(eq("admin@example.com"), eq(expectedEmailModel))
    }

    @Test
    fun `updateOrganisationLandlordType is annotated with @Transactional`() {
        assertTrue(landlordService::updateOrganisationLandlordType.hasAnnotation<Transactional>())
    }

    @Test
    fun `updateOrganisationLandlordTypeAndLeadTrustee sends a confirmation email`() {
        val orgLandlord = createOrgLandlord()
        whenever(mockUserToLandlordService.getCurrentOrganisationLandlordForUser()).thenReturn(orgLandlord)
        val dashboardUrl = URI("example.com/landlord-dashboard")
        whenever(absoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(dashboardUrl)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(CurrentUserService.RegisteredUserDetails(name = "Admin User", email = "admin@example.com"))

        landlordService.updateOrganisationLandlordTypeAndLeadTrustee(
            isCompany = false,
            isCharity = false,
            isTrust = true,
        )

        val expectedEmailModel =
            OrganisationalLandlordUpdateConfirmation(
                recipientName = "Admin User",
                organisationName = orgLandlord.name,
                registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(orgLandlord.registrationNumber).toString(),
                dashboardUrl = dashboardUrl,
                updatedDetail = "organisation type and lead trustee details",
            )
        verify(orgUpdateConfirmationSender).sendEmail(eq("admin@example.com"), eq(expectedEmailModel))
    }

    @Test
    fun `updateOrganisationLandlordTypeAndLeadTrustee is annotated with @Transactional`() {
        assertTrue(landlordService::updateOrganisationLandlordTypeAndLeadTrustee.hasAnnotation<Transactional>())
    }

    @ParameterizedTest
    @EnumSource(value = CharityRegulator::class, names = ["ENGLAND_AND_WALES", "SCOTLAND", "NORTHERN_IRELAND"])
    fun `updateOrganisationLandlordCharityRegistration sets the charity details and sends a confirmation email`(
        charityRegulator: CharityRegulator,
    ) {
        val orgLandlord = createOrgLandlord()
        whenever(mockUserToLandlordService.getCurrentOrganisationLandlordForUser()).thenReturn(orgLandlord)
        val dashboardUrl = URI("example.com/landlord-dashboard")
        whenever(absoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(dashboardUrl)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(CurrentUserService.RegisteredUserDetails(name = "Admin User", email = "admin@example.com"))

        landlordService.updateOrganisationLandlordCharityRegistration(charityRegulator, "1234567")

        assertEquals(charityRegulator, orgLandlord.charityRegisteredWith)
        assertEquals("1234567", orgLandlord.charityNumber)
        val expectedEmailModel =
            OrganisationalLandlordUpdateConfirmation(
                recipientName = "Admin User",
                organisationName = orgLandlord.name,
                registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(orgLandlord.registrationNumber).toString(),
                dashboardUrl = dashboardUrl,
                updatedDetail = "charity registration details",
            )
        verify(orgUpdateConfirmationSender).sendEmail(eq("admin@example.com"), eq(expectedEmailModel))
    }

    @Test
    fun `updateOrganisationLandlordAsNotARegisteredCharity clears the charity details`() {
        val orgLandlord = createOrgLandlord()
        orgLandlord.charityRegisteredWith = CharityRegulator.ENGLAND_AND_WALES
        orgLandlord.charityNumber = "1234567"
        whenever(mockUserToLandlordService.getCurrentOrganisationLandlordForUser()).thenReturn(orgLandlord)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(CurrentUserService.RegisteredUserDetails(name = "Admin User", email = "admin@example.com"))
        whenever(absoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(URI("example.com/landlord-dashboard"))

        landlordService.updateOrganisationLandlordAsNotARegisteredCharity()

        assertNull(orgLandlord.charityRegisteredWith)
        assertNull(orgLandlord.charityNumber)
    }

    @Test
    fun `updateOrganisationLandlordAsRegisteredCharityWithNoRegulator clears the charity number`() {
        val orgLandlord = createOrgLandlord()
        orgLandlord.charityRegisteredWith = CharityRegulator.ENGLAND_AND_WALES
        orgLandlord.charityNumber = "1234567"
        whenever(mockUserToLandlordService.getCurrentOrganisationLandlordForUser()).thenReturn(orgLandlord)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(CurrentUserService.RegisteredUserDetails(name = "Admin User", email = "admin@example.com"))
        whenever(absoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(URI("example.com/landlord-dashboard"))

        landlordService.updateOrganisationLandlordAsRegisteredCharityWithNoRegulator()

        assertEquals(CharityRegulator.NONE, orgLandlord.charityRegisteredWith)
        assertNull(orgLandlord.charityNumber)
    }

    @Test
    fun `the organisation landlord charity update methods are annotated with @Transactional`() {
        assertTrue(landlordService::updateOrganisationLandlordAsNotARegisteredCharity.hasAnnotation<Transactional>())
        assertTrue(landlordService::updateOrganisationLandlordAsRegisteredCharityWithNoRegulator.hasAnnotation<Transactional>())
        assertTrue(landlordService::updateOrganisationLandlordCharityRegistration.hasAnnotation<Transactional>())
    }

    @Test
    fun `updateOrganisationLandlordLeadTrustee sends a confirmation email`() {
        val orgLandlord = createOrgLandlord()
        whenever(mockUserToLandlordService.getCurrentOrganisationLandlordForUser()).thenReturn(orgLandlord)
        val dashboardUrl = URI("example.com/landlord-dashboard")
        whenever(absoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(dashboardUrl)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(CurrentUserService.RegisteredUserDetails(name = "Admin User", email = "admin@example.com"))

        landlordService.updateOrganisationLandlordLeadTrustee(
            name = "New Trustee",
            dateOfBirth = LocalDate.of(1990, 1, 1),
            email = "trustee@example.com",
            phone = "07123456789",
            addressDataModel = AddressDataModel("2 Trustee Road, TR1 3CD"),
        )

        val expectedEmailModel =
            OrganisationalLandlordUpdateConfirmation(
                recipientName = "Admin User",
                organisationName = orgLandlord.name,
                registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(orgLandlord.registrationNumber).toString(),
                dashboardUrl = dashboardUrl,
                updatedDetail = "lead trustee details",
            )
        verify(orgUpdateConfirmationSender).sendEmail(eq("admin@example.com"), eq(expectedEmailModel))
    }

    @Test
    fun `updateOrganisationLandlordGoverningBodyMembers clears and recreates members and sends confirmation email`() {
        val orgLandlord = createOrgLandlord()
        whenever(mockUserToLandlordService.getCurrentOrganisationLandlordForUser()).thenReturn(orgLandlord)
        val dashboardUrl = URI("example.com/landlord-dashboard")
        whenever(absoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(dashboardUrl)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(CurrentUserService.RegisteredUserDetails(name = "Admin User", email = "admin@example.com"))

        val members =
            listOf(
                GoverningBodyMemberDataModel(
                    name = "Director Dave",
                    type = GoverningBodyMemberType.DIRECTOR,
                    dateOfBirth = kotlinx.datetime.LocalDate(1985, 3, 15),
                    address = AddressDataModel("1 Director Lane, DL1 2AB"),
                ),
            )

        landlordService.updateOrganisationLandlordGoverningBodyMembers(members)

        verify(mockOrganisationGoverningBodyMemberService).clearGoverningBodyMembers(orgLandlord)
        verify(mockOrganisationGoverningBodyMemberService).createGoverningBodyMembers(orgLandlord, members)
        val expectedEmailModel =
            OrganisationalLandlordUpdateConfirmation(
                recipientName = "Admin User",
                organisationName = orgLandlord.name,
                registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(orgLandlord.registrationNumber).toString(),
                dashboardUrl = dashboardUrl,
                updatedDetail = "governing body members",
            )
        verify(orgUpdateConfirmationSender).sendEmail(eq("admin@example.com"), eq(expectedEmailModel))
    }

    @Test
    fun `updateOrganisationLandlordGoverningBodyMembers is annotated with @Transactional`() {
        assertTrue(landlordService::updateOrganisationLandlordGoverningBodyMembers.hasAnnotation<Transactional>())
    }

    @Test
    fun `organisation update confirmation emails are sent to the acting user not the organisation`() {
        val orgLandlord = createOrgLandlord(email = "organisation@example.com")
        whenever(mockUserToLandlordService.getCurrentOrganisationLandlordForUser()).thenReturn(orgLandlord)
        val dashboardUrl = URI("example.com/landlord-dashboard")
        whenever(absoluteUrlProvider.buildLandlordDashboardUri()).thenReturn(dashboardUrl)
        whenever(mockCurrentUserService.getRegisteredUserDetails())
            .thenReturn(CurrentUserService.RegisteredUserDetails(name = "Admin User", email = "admin@example.com"))
        lenient().`when`(mockAddressService.findOrCreateAddress(any())).thenReturn(createAddress("new address"))

        landlordService.updateOrganisationLandlordName("New Org Name")

        verify(orgUpdateConfirmationSender).sendEmail(
            eq("admin@example.com"),
            eq(
                OrganisationalLandlordUpdateConfirmation(
                    recipientName = "Admin User",
                    organisationName = orgLandlord.name,
                    registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(orgLandlord.registrationNumber).toString(),
                    dashboardUrl = dashboardUrl,
                    updatedDetail = "organisation name",
                ),
            ),
        )
    }

    @Nested
    inner class GetLastModifiedByTests {
        private val landlord = createIndividualLandlord(baseUser = createPrsdbUser("landlord-user-id"), name = "Viewed Landlord")

        @Test
        fun `getLastModifiedBy returns system operator when a system operator made the latest change`() {
            whenever(mockLandlordRepository.findLastModifiedBySubjectIdentifier(landlord.id)).thenReturn("system-operator-id")
            whenever(mockSystemOperatorService.isSystemOperator("system-operator-id")).thenReturn(true)

            assertEquals(EntityLastModifiedBy.SystemOperator, landlordService.getLastModifiedBy(landlord))
        }

        @Test
        fun `getLastModifiedBy returns the other landlord's name when another landlord made the latest change`() {
            whenever(mockLandlordRepository.findLastModifiedBySubjectIdentifier(landlord.id)).thenReturn("joint-landlord-id")
            whenever(mockSystemOperatorService.isSystemOperator("joint-landlord-id")).thenReturn(false)
            whenever(mockUserToLandlordService.getLandlordForBaseUserIdOrNull("joint-landlord-id"))
                .thenReturn(createIndividualLandlord(name = "Joint Landlord"))

            assertEquals(EntityLastModifiedBy.Landlord("Joint Landlord"), landlordService.getLastModifiedBy(landlord))
        }

        @Test
        fun `getLastModifiedBy returns the landlord's name when a user who isn't a landlord or system operator made the change`() {
            whenever(mockLandlordRepository.findLastModifiedBySubjectIdentifier(landlord.id)).thenReturn("other-user-id")
            whenever(mockSystemOperatorService.isSystemOperator("other-user-id")).thenReturn(false)
            whenever(mockUserToLandlordService.getLandlordForBaseUserIdOrNull("other-user-id")).thenReturn(null)

            assertEquals(EntityLastModifiedBy.Landlord("Viewed Landlord"), landlordService.getLastModifiedBy(landlord))
        }

        @Test
        fun `getLastModifiedBy returns the landlord's name without checking for a system operator when the landlord made the change`() {
            whenever(mockLandlordRepository.findLastModifiedBySubjectIdentifier(landlord.id)).thenReturn("landlord-user-id")

            assertEquals(EntityLastModifiedBy.Landlord("Viewed Landlord"), landlordService.getLastModifiedBy(landlord))
            verify(mockSystemOperatorService, never()).isSystemOperator(any())
        }

        @Test
        fun `getLastModifiedBy returns the landlord's name when no user is recorded for the latest change`() {
            whenever(mockLandlordRepository.findLastModifiedBySubjectIdentifier(landlord.id)).thenReturn(null)

            assertEquals(EntityLastModifiedBy.Landlord("Viewed Landlord"), landlordService.getLastModifiedBy(landlord))
        }
    }

    @Nested
    inner class UpdateSystemOperatorNotesTests {
        @Test
        fun `updateSystemOperatorNotes saves the notes on the landlord`() {
            val landlord = createIndividualLandlord()
            whenever(mockLandlordRepository.findById(landlord.id)).thenReturn(Optional.of(landlord))

            landlordService.updateSystemOperatorNotes(landlord.id, "Changed email at landlord's request", landlord.getMostRecentlyUpdated())

            assertEquals("Changed email at landlord's request", landlord.systemOperatorNotes)
            verify(mockLandlordRepository).save(landlord)
        }

        @ParameterizedTest
        @ValueSource(strings = ["", "   ", "\n\t"])
        fun `updateSystemOperatorNotes stores blank notes as null`(notes: String) {
            val landlord = createIndividualLandlord()
            landlord.updateSystemOperatorNotes("Existing notes")
            whenever(mockLandlordRepository.findById(landlord.id)).thenReturn(Optional.of(landlord))

            landlordService.updateSystemOperatorNotes(landlord.id, notes, landlord.getMostRecentlyUpdated())

            assertNull(landlord.systemOperatorNotes)
        }

        @Test
        fun `updateSystemOperatorNotes throws an UpdateConflictException if the landlord has been updated since the journey started`() {
            val landlord = createIndividualLandlord()
            whenever(mockLandlordRepository.findById(landlord.id)).thenReturn(Optional.of(landlord))

            assertThrows<UpdateConflictException> {
                landlordService.updateSystemOperatorNotes(landlord.id, "notes", landlord.getMostRecentlyUpdated().minusSeconds(60))
            }
            verify(mockLandlordRepository, never()).save(any())
        }

        @Test
        fun `updateSystemOperatorNotes is annotated with @Transactional`() {
            assertTrue(landlordService::updateSystemOperatorNotes.hasAnnotation<Transactional>())
        }
    }

    companion object {
        @JvmStatic
        fun getUpdateAndExpectedEmailPairs() =
            listOf(
                Arguments.of(
                    IndividualLandlordUpdateModel(
                        "newEmail",
                        null,
                        null,
                        null,
                        null,
                    ),
                    "email address",
                ),
                Arguments.of(
                    IndividualLandlordUpdateModel(
                        null,
                        "newName",
                        null,
                        null,
                        null,
                    ),
                    "name",
                ),
                Arguments.of(
                    IndividualLandlordUpdateModel(
                        null,
                        null,
                        "new phone number",
                        null,
                        null,
                    ),
                    "telephone number",
                ),
                Arguments.of(
                    IndividualLandlordUpdateModel(
                        null,
                        null,
                        null,
                        AddressDataModel.fromAddress(createAddress("new address")),
                        null,
                    ),
                    "contact address",
                ),
                Arguments.of(
                    IndividualLandlordUpdateModel(
                        null,
                        null,
                        null,
                        null,
                        LocalDate.of(1922, 2, 2),
                    ),
                    "date of birth",
                ),
            )
    }
}
