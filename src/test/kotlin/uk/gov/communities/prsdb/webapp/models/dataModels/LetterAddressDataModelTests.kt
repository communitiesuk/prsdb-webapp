package uk.gov.communities.prsdb.webapp.models.dataModels

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class LetterAddressDataModelTests {
    @Test
    fun `address maps three lines to Notify personalisation without padding`() {
        // Arrange
        val address = LetterAddressDataModel(listOf("The Occupier", "10 High Street", "SW1A 1AA"))

        // Act
        val personalisation = address.toPersonalisation()

        // Assert
        assertEquals(
            mapOf(
                "address_line_1" to "The Occupier",
                "address_line_2" to "10 High Street",
                "address_line_3" to "SW1A 1AA",
            ),
            personalisation,
        )
    }

    @Test
    fun `address preserves all seven lines of an address`() {
        // Arrange
        val address =
            LetterAddressDataModel(
                listOf("Example Recipient", "Example Organisation", "Flat 2", "Example House", "10 High Street", "London", "SW1A 1AA"),
            )

        // Act
        val personalisation = address.toPersonalisation()

        // Assert
        assertEquals(
            mapOf(
                "address_line_1" to "Example Recipient",
                "address_line_2" to "Example Organisation",
                "address_line_3" to "Flat 2",
                "address_line_4" to "Example House",
                "address_line_5" to "10 High Street",
                "address_line_6" to "London",
                "address_line_7" to "SW1A 1AA",
            ),
            personalisation,
        )
    }

    @Test
    fun `address rejects more than seven lines`() {
        assertFailsWith<IllegalArgumentException> {
            LetterAddressDataModel((1..8).map { "Address line $it" })
        }
    }

    @Test
    fun `fromNameAndAddress condenses a long address while keeping the last line separate`() {
        // Arrange
        val address =
            AddressDataModel(
                singleLineAddress =
                    "Example Organisation, Flat 2, 12, Rose Court, High Street, Example Locality, London, SW1A 1AA",
                organisation = "Example Organisation",
                subBuilding = "Flat 2",
                buildingNumber = "12",
                buildingName = "Rose Court",
                streetName = "High Street",
                locality = "Example Locality",
                townName = "London",
                postcode = "SW1A 1AA",
            )

        // Act
        val letterAddress = LetterAddressDataModel.fromNameAndAddress("Daniel Roberts", address)

        // Assert
        assertEquals(
            LetterAddressDataModel(
                listOf(
                    "Daniel Roberts",
                    "Example Organisation",
                    "Flat 2",
                    "12",
                    "Rose Court",
                    "High Street, Example Locality, London",
                    "SW1A 1AA",
                ),
            ),
            letterAddress,
        )
    }

    @Test
    fun `fromNameAndAddress condenses a long international address while keeping the postcode and country separate`() {
        // Arrange
        val address =
            AddressDataModel(
                singleLineAddress =
                    "Example Organisation, Flat 2, 12 Rue Example, Le Marais, Paris, 75001",
                organisation = "Example Organisation",
                subBuilding = "Flat 2",
                buildingNumber = "12",
                streetName = "Rue Example",
                locality = "Le Marais",
                townName = "Paris",
                postcode = "75001",
                country = "France",
                isInternational = true,
            )

        // Act
        val letterAddress = LetterAddressDataModel.fromNameAndAddress("Daniel Roberts", address)

        // Assert
        assertEquals(
            LetterAddressDataModel(
                listOf(
                    "Daniel Roberts",
                    "Example Organisation",
                    "Flat 2",
                    "12 Rue Example",
                    "Le Marais, Paris",
                    "75001",
                    "France",
                ),
            ),
            letterAddress,
        )
    }

    @Test
    fun `fromNameAndAddress does not condense an international address that fits in seven lines`() {
        // Arrange
        val address =
            AddressDataModel(
                singleLineAddress = "Example Organisation, Flat 2, 12 Rue Example, Paris, 75001",
                organisation = "Example Organisation",
                subBuilding = "Flat 2",
                buildingNumber = "12",
                streetName = "Rue Example",
                townName = "Paris",
                postcode = "75001",
                country = "France",
                isInternational = true,
            )

        // Act
        val letterAddress = LetterAddressDataModel.fromNameAndAddress("Daniel Roberts", address)

        // Assert
        assertEquals(
            LetterAddressDataModel(
                listOf(
                    "Daniel Roberts",
                    "Example Organisation",
                    "Flat 2",
                    "12 Rue Example",
                    "Paris",
                    "75001",
                    "France",
                ),
            ),
            letterAddress,
        )
    }

    @Test
    fun `fromNameAndAddress condenses a long manually entered address while keeping the last line separate`() {
        // Arrange
        val address =
            AddressDataModel(
                singleLineAddress =
                    "Example Organisation, Flat 2, 12, Rose Court, High Street, Example Locality, London, SW1A 1AA",
            )

        // Act
        val letterAddress = LetterAddressDataModel.fromNameAndAddress("Daniel Roberts", address)

        // Assert
        assertEquals(
            LetterAddressDataModel(
                listOf(
                    "Daniel Roberts",
                    "Example Organisation",
                    "Flat 2",
                    "12",
                    "Rose Court",
                    "High Street, Example Locality, London",
                    "SW1A 1AA",
                ),
            ),
            letterAddress,
        )
    }
}
