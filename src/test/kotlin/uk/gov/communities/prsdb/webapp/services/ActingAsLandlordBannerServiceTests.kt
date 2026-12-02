package uk.gov.communities.prsdb.webapp.services

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.constants.enums.RegistrationNumberType
import uk.gov.communities.prsdb.webapp.controllers.ActingAsLandlordController.Companion.STOP_ACTING_ROUTE
import uk.gov.communities.prsdb.webapp.database.entity.RegistrationNumber
import uk.gov.communities.prsdb.webapp.exceptions.MultipleLandlordsForUserException
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.ActingAsLandlordBannerViewModel
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData.Companion.createIndividualLandlord
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData.Companion.createOrgLandlord
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData.Companion.createOrganisationalLandlordUser
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData.Companion.createPrsdbUser

@ExtendWith(MockitoExtension::class)
class ActingAsLandlordBannerServiceTests {
    @Mock
    private lateinit var actingAsLandlordSessionService: ActingAsLandlordSessionService

    @Mock
    private lateinit var userToLandlordService: UserToLandlordService

    @Mock
    private lateinit var organisationalLandlordUserService: OrganisationalLandlordUserService

    @InjectMocks
    private lateinit var actingAsLandlordBannerService: ActingAsLandlordBannerService

    @Test
    fun `getActingAsLandlordBannerViewModel returns null when not acting as a landlord`() {
        // Arrange
        whenever(actingAsLandlordSessionService.getActingAsUserId()).thenReturn(null)

        // Act
        val result = actingAsLandlordBannerService.getActingAsLandlordBannerViewModel()

        // Assert
        assertNull(result)
        verifyNoInteractions(userToLandlordService, organisationalLandlordUserService)
    }

    @Test
    fun `getActingAsLandlordBannerViewModel returns the individual landlord's name and registration number`() {
        // Arrange
        val registrationNumber = RegistrationNumber(RegistrationNumberType.LANDLORD, 123456L)
        val landlord =
            createIndividualLandlord(
                baseUser = createPrsdbUser("landlord-user-id"),
                name = "Jane Smith",
                registrationNumber = registrationNumber,
            )
        whenever(actingAsLandlordSessionService.getActingAsUserId()).thenReturn("landlord-user-id")
        whenever(userToLandlordService.getLandlordForBaseUserIdOrNull("landlord-user-id")).thenReturn(landlord)

        // Act
        val result = actingAsLandlordBannerService.getActingAsLandlordBannerViewModel()

        // Assert
        assertEquals(
            ActingAsLandlordBannerViewModel(
                landlordName = "Jane Smith",
                organisationName = null,
                registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(registrationNumber).toString(),
                stopActingUrl = STOP_ACTING_ROUTE,
            ),
            result,
        )
    }

    @Test
    fun `getActingAsLandlordBannerViewModel returns the member's name with the organisation's name and registration number`() {
        // Arrange
        val registrationNumber = RegistrationNumber(RegistrationNumberType.LANDLORD, 654321L)
        val organisation = createOrgLandlord(name = "Acme Lettings Ltd", registrationNumber = registrationNumber)
        val member =
            createOrganisationalLandlordUser(
                baseUser = createPrsdbUser("member-user-id"),
                organisationalLandlord = organisation,
                name = "John Doe",
            )

        whenever(actingAsLandlordSessionService.getActingAsUserId()).thenReturn("member-user-id")
        whenever(userToLandlordService.getLandlordForBaseUserIdOrNull("member-user-id")).thenReturn(organisation)
        whenever(
            organisationalLandlordUserService.getOrganisationalLandlordUserInOrganisationByBaseUserId(organisation.id, "member-user-id"),
        )
            .thenReturn(member)

        // Act
        val result = actingAsLandlordBannerService.getActingAsLandlordBannerViewModel()

        // Assert
        assertEquals(
            ActingAsLandlordBannerViewModel(
                landlordName = "John Doe",
                organisationName = "Acme Lettings Ltd",
                registrationNumber = RegistrationNumberDataModel.fromRegistrationNumber(registrationNumber).toString(),
                stopActingUrl = STOP_ACTING_ROUTE,
            ),
            result,
        )
    }

    @Test
    fun `getActingAsLandlordBannerViewModel returns only the stop acting URL when no landlord is found`() {
        // Arrange
        whenever(actingAsLandlordSessionService.getActingAsUserId()).thenReturn("orphan-user-id")
        whenever(userToLandlordService.getLandlordForBaseUserIdOrNull("orphan-user-id")).thenReturn(null)

        // Act
        val result = actingAsLandlordBannerService.getActingAsLandlordBannerViewModel()

        // Assert
        assertEquals(ActingAsLandlordBannerViewModel(null, null, null, STOP_ACTING_ROUTE), result)
    }

    @Test
    fun `getActingAsLandlordBannerViewModel returns only the stop acting URL when multiple landlords are found`() {
        // Arrange
        whenever(actingAsLandlordSessionService.getActingAsUserId()).thenReturn("multiple-landlord-user-id")
        whenever(userToLandlordService.getLandlordForBaseUserIdOrNull("multiple-landlord-user-id"))
            .thenThrow(MultipleLandlordsForUserException("Multiple landlords"))

        // Act
        val result = actingAsLandlordBannerService.getActingAsLandlordBannerViewModel()

        // Assert
        assertEquals(ActingAsLandlordBannerViewModel(null, null, null, STOP_ACTING_ROUTE), result)
    }
}
