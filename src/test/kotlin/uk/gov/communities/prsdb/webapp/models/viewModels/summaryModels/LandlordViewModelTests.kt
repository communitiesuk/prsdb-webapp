package uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels

import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toJavaInstant
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toLocalDateTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertIterableEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import org.junit.jupiter.params.provider.ValueSource
import uk.gov.communities.prsdb.webapp.constants.enums.RegistrationNumberType
import uk.gov.communities.prsdb.webapp.controllers.UpdateLandlordAddressController
import uk.gov.communities.prsdb.webapp.database.entity.Address
import uk.gov.communities.prsdb.webapp.database.entity.RegistrationNumber
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.AddressInUkStep
import uk.gov.communities.prsdb.webapp.models.dataModels.AddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId

class LandlordViewModelTests {
    @Test
    fun `Name matches the landlord name`() {
        // Arrange
        val testLandlord = MockLandlordData.createIndividualLandlord()

        // Act
        val viewModel = LandlordViewModel(testLandlord)

        // Assert
        assertEquals(viewModel.name, testLandlord.name)
    }

    @Test
    fun `England or Wales resident landlord personal details are in the correct order`() {
        // Arrange
        val testLandlord = MockLandlordData.createIndividualLandlord(nonEnglandOrWalesAddress = null)

        // Act
        val viewModel = LandlordViewModel(testLandlord)

        // Assert
        val headerList = viewModel.personalDetails.map { it.fieldHeading }

        val expectedHeaderList =
            listOf(
                "landlordDetails.personalDetails.registrationDate",
                "landlordDetails.personalDetails.lrn",
                "landlordDetails.personalDetails.landlordType",
                "landlordDetails.personalDetails.name",
                "landlordDetails.personalDetails.dateOfBirth",
                "landlordDetails.personalDetails.oneLoginVerified",
                "landlordDetails.personalDetails.emailAddress",
                "landlordDetails.personalDetails.telephoneNumber",
                "landlordDetails.personalDetails.homeAddress",
            )

        assertIterableEquals(expectedHeaderList, headerList)
    }

    @Test
    fun `Non England or Wales landlord personal details are in the correct order`() {
        // Arrange
        val testLandlord =
            MockLandlordData.createIndividualLandlord(
                nonEnglandOrWalesAddress = "1600 Pennsylvania Avenue, Washington DC, United States of America",
                countryOfResidence = "USA",
            )

        // Act
        val viewModel = LandlordViewModel(testLandlord)

        // Assert
        val headerList = viewModel.personalDetails.map { it.fieldHeading }

        val expectedHeaderList =
            listOf(
                "landlordDetails.personalDetails.registrationDate",
                "landlordDetails.personalDetails.lrn",
                "landlordDetails.personalDetails.landlordType",
                "landlordDetails.personalDetails.name",
                "landlordDetails.personalDetails.dateOfBirth",
                "landlordDetails.personalDetails.oneLoginVerified",
                "landlordDetails.personalDetails.emailAddress",
                "landlordDetails.personalDetails.telephoneNumber",
                "landlordDetails.personalDetails.country",
                "landlordDetails.personalDetails.nonEnglandOrWalesAddress",
                "landlordDetails.personalDetails.englandOrWalesAddress",
            )

        assertIterableEquals(expectedHeaderList, headerList)
    }

    @ParameterizedTest(name = "on a {0} in {1}")
    @MethodSource("uk.gov.communities.prsdb.webapp.helpers.DateTimeHelperTests#provideInstantsWithLocations")
    fun `Landlord personal details shows the uk date that the user registered`(
        instant: Instant,
        timeZoneID: String,
    ) {
        // Arrange
        val testLandlord =
            MockLandlordData.createIndividualLandlord(
                createdDate = OffsetDateTime.ofInstant(instant.toJavaInstant(), ZoneId.of(timeZoneID)).toInstant(),
            )

        // Act
        val viewModel = LandlordViewModel(testLandlord)

        // Assert
        val registrationDate =
            viewModel.personalDetails
                .single { it.fieldHeading == "landlordDetails.personalDetails.registrationDate" }
                .getConvertedFieldValue()

        assertEquals(registrationDate, instant.toLocalDateTime(TimeZone.of("Europe/London")).date.toJavaLocalDate())
    }

    @Test
    fun `Landlord personal details shows the correct lrn`() {
        // Arrange
        val registrationNumber =
            RegistrationNumberDataModel.parseTypeOrNull("LGYTKPJRR", RegistrationNumberType.LANDLORD)!!
        val testLandlord =
            MockLandlordData.createIndividualLandlord(
                registrationNumber = RegistrationNumber(registrationNumber.type, registrationNumber.number),
            )

        // Act
        val viewModel = LandlordViewModel(testLandlord)

        // Assert
        val lrn =
            viewModel.personalDetails
                .single { it.fieldHeading == "landlordDetails.personalDetails.lrn" }
                .getConvertedFieldValue()
        assertEquals(lrn, registrationNumber.toString())
    }

    @Test
    fun `Landlord personal details shows the correct name`() {
        // Arrange
        val landlordName = "a test name"
        val testLandlord = MockLandlordData.createIndividualLandlord(name = landlordName)

        // Act
        val viewModel = LandlordViewModel(testLandlord)

        // Assert
        val name =
            viewModel.personalDetails
                .single { it.fieldHeading == "landlordDetails.personalDetails.name" }
                .getConvertedFieldValue()

        assertEquals(name, landlordName)
    }

    @Test
    fun `Landlord personal details shows the correct date of birth`() {
        // Arrange
        val landlordDateOfBirth = LocalDate.ofEpochDay(10000)
        val testLandlord = MockLandlordData.createIndividualLandlord(dateOfBirth = landlordDateOfBirth)

        // Act
        val viewModel = LandlordViewModel(testLandlord)

        // Assert
        val dateOfBirth =
            viewModel.personalDetails
                .single { it.fieldHeading == "landlordDetails.personalDetails.dateOfBirth" }
                .getConvertedFieldValue()

        assertEquals(dateOfBirth, landlordDateOfBirth)
    }

    @Test
    fun `Landlord personal details shows the correct email address`() {
        // Arrange
        val landlordEmail = "an email address"
        val testLandlord = MockLandlordData.createIndividualLandlord(email = landlordEmail)

        // Act
        val viewModel = LandlordViewModel(testLandlord)

        // Assert
        val email =
            viewModel.personalDetails
                .single { it.fieldHeading == "landlordDetails.personalDetails.emailAddress" }
                .getConvertedFieldValue()
        assertEquals(email, landlordEmail)
    }

    @Test
    fun `Landlord personal details shows email not provided and no change link when email is missing`() {
        val testLandlord = MockLandlordData.createIndividualLandlord(email = null)

        val emailRow =
            LandlordViewModel(testLandlord).personalDetails.single {
                it.fieldHeading == "landlordDetails.personalDetails.emailAddress"
            }

        assertEquals("commonText.notProvided", emailRow.fieldValue)
        assert(emailRow.actions.isEmpty())
    }

    @Test
    fun `Landlord personal details shows the correct telephone number`() {
        // Arrange
        val landlordPhoneNumber = "a phone number"
        val testLandlord = MockLandlordData.createIndividualLandlord(phoneNumber = landlordPhoneNumber)

        // Act
        val viewModel = LandlordViewModel(testLandlord)

        // Assert
        val phoneNumber =
            viewModel.personalDetails
                .single { it.fieldHeading == "landlordDetails.personalDetails.telephoneNumber" }
                .getConvertedFieldValue()
        assertEquals(phoneNumber, landlordPhoneNumber)
    }

    @Test
    fun `England or Wales landlord personal details shows the contact address over multiple lines`() {
        // Arrange
        val testLandlord =
            MockLandlordData.createIndividualLandlord(address = Address(AddressDataModel("1 Test Street, Testville, TE1 1ST")))

        // Act
        val viewModel = LandlordViewModel(testLandlord)

        // Assert
        val addressLines =
            viewModel.personalDetails
                .single { it.fieldHeading == "landlordDetails.personalDetails.homeAddress" }
                .fieldValue
        assertEquals(listOf("1 Test Street", "Testville", "TE1 1ST", "England"), addressLines)
    }

    @Test
    fun `The home address change link goes to the address in UK step of the update address journey`() {
        // Arrange
        val testLandlord = MockLandlordData.createIndividualLandlord()

        // Act
        val viewModel = LandlordViewModel(testLandlord)

        // Assert
        val addressRow = viewModel.personalDetails.single { it.fieldHeading == "landlordDetails.personalDetails.homeAddress" }
        assertEquals(
            "${UpdateLandlordAddressController.UPDATE_ADDRESS_ROUTE}/${AddressInUkStep.ROUTE_SEGMENT}",
            addressRow.actions.single().url,
        )
    }

    @Test
    fun `Non England or Wales resident landlord personal details shows the correct country of residency`() {
        // Arrange
        val countryOfResidence = "Barbados"
        val testLandlord =
            MockLandlordData.createIndividualLandlord(
                countryOfResidence = countryOfResidence,
            )

        // Act
        val viewModel = LandlordViewModel(testLandlord)

        // Assert
        val country =
            viewModel.personalDetails
                .single { it.fieldHeading == "landlordDetails.personalDetails.country" }
                .getConvertedFieldValue()

        assertEquals(country, countryOfResidence)
    }

    @Test
    fun `Non England or Wales landlord personal details shows the residency address`() {
        // Arrange
        val oneLineAddress = "A test address"
        val testLandlord =
            MockLandlordData.createIndividualLandlord(nonEnglandOrWalesAddress = oneLineAddress, countryOfResidence = "USA")

        // Act
        val viewModel = LandlordViewModel(testLandlord)

        // Assert
        val addressString =
            viewModel.personalDetails
                .single { it.fieldHeading == "landlordDetails.personalDetails.nonEnglandOrWalesAddress" }
                .getConvertedFieldValue()
        assertEquals(addressString, oneLineAddress)
    }

    @Test
    fun `Non England or Wales landlord personal details shows the England or Wales contact address over multiple lines`() {
        // Arrange
        val testLandlord =
            MockLandlordData.createIndividualLandlord(
                address = Address(AddressDataModel("1 Test Street, Testville, TE1 1ST")),
                nonEnglandOrWalesAddress = "1600 Pennsylvania Avenue, Washington DC, United States of America",
                countryOfResidence = "USA",
            )

        // Act
        val viewModel = LandlordViewModel(testLandlord)

        // Assert
        val addressLines =
            viewModel.personalDetails
                .single { it.fieldHeading == "landlordDetails.personalDetails.englandOrWalesAddress" }
                .fieldValue
        assertEquals(listOf("1 Test Street", "Testville", "TE1 1ST", "England"), addressLines)
    }

    @ParameterizedTest
    @ValueSource(booleans = [true, false])
    fun `LandlordViewModel populates change links in rows when landlord`(isVerified: Boolean) {
        // Arrange
        val testLandlord = MockLandlordData.createIndividualLandlord(isVerified = isVerified)
        val changeableByAllLandlordsPersonalDetailKeys =
            listOf(
                "landlordDetails.personalDetails.emailAddress",
                "landlordDetails.personalDetails.telephoneNumber",
                "landlordDetails.personalDetails.homeAddress",
            )
        val changeableByUnverifiedLandlordsPersonalDetailKeys =
            listOf(
                "landlordDetails.personalDetails.name",
                "landlordDetails.personalDetails.dateOfBirth",
            )

        // Act
        val viewModel = LandlordViewModel(testLandlord)

        // Assert
        for (i in viewModel.personalDetails.filter { detail -> detail.fieldHeading in changeableByAllLandlordsPersonalDetailKeys }) {
            assert(i.actions.isNotEmpty())
        }

        if (isVerified) {
            for (i in viewModel.personalDetails.filter { detail ->
                detail.fieldHeading !in changeableByAllLandlordsPersonalDetailKeys
            }) {
                assert(i.actions.isEmpty())
            }
        } else {
            for (i in viewModel.personalDetails.filter { detail ->
                detail.fieldHeading in changeableByUnverifiedLandlordsPersonalDetailKeys
            }) {
                assert(i.actions.isNotEmpty())
            }
            for (i in viewModel.personalDetails.filter { detail ->
                detail.fieldHeading !in changeableByAllLandlordsPersonalDetailKeys + changeableByUnverifiedLandlordsPersonalDetailKeys
            }) {
                assert(i.actions.isEmpty())
            }
        }
    }

    @Test
    fun `LandlordViewModel returns all rows without change links`() {
        // Arrange
        val testLandlord = MockLandlordData.createIndividualLandlord()

        // Act
        val viewModel = LandlordViewModel(testLandlord, withChangeLinks = false)

        // Assert
        viewModel.personalDetails.forEach { personalDetails -> assert(personalDetails.actions.isEmpty()) }
    }
}
