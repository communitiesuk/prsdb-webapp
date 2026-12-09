package uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import tools.jackson.databind.ObjectMapper
import uk.gov.communities.prsdb.webapp.models.dataModels.AddressDataModel

class GovUkPayPrefilledCardholderDetailsTests {
    @Test
    fun `from maps a looked-up UK address to street lines, city, postcode and GB`() {
        // Arrange
        val address =
            AddressDataModel(
                singleLineAddress = "Flat 1, 10 Downing Street, London, SW1A 2AA",
                subBuilding = "Flat 1",
                buildingNumber = "10",
                streetName = "Downing Street",
                townName = "London",
                postcode = "SW1A 2AA",
            )

        // Act
        val details = GovUkPayPrefilledCardholderDetails.from("Arthur Dent", address)

        // Assert
        assertEquals("Arthur Dent", details.cardholderName)
        assertEquals(GovUkPayBillingAddress("Flat 1", "10 Downing Street", "SW1A 2AA", "London", "GB"), details.billingAddress)
    }

    @Test
    fun `from maps a manual address using the single-line address parts`() {
        // Arrange
        val address =
            AddressDataModel.fromManualAddressData(
                addressLineOne = "1 Example Road",
                addressLineTwo = "Apartment 2",
                townOrCity = "Leeds",
                county = "West Yorkshire",
                postcode = "LS1 1AA",
            )

        // Act
        val billingAddress = GovUkPayPrefilledCardholderDetails.from("Arthur Dent", address).billingAddress

        // Assert
        assertEquals(GovUkPayBillingAddress("1 Example Road", "Apartment 2, West Yorkshire", "LS1 1AA", "Leeds", "GB"), billingAddress)
    }

    @Test
    fun `from uses the ISO code for an international address country and leaves the country out of the street lines`() {
        // Arrange
        val address =
            AddressDataModel(
                singleLineAddress = "1 Rue de Rivoli, Paris, 75001",
                townName = "Paris",
                postcode = "75001",
                country = "France",
                isInternational = true,
            )

        // Act
        val billingAddress = GovUkPayPrefilledCardholderDetails.from("Arthur Dent", address).billingAddress

        // Assert
        assertEquals(GovUkPayBillingAddress("1 Rue de Rivoli", null, "75001", "Paris", "FR"), billingAddress)
    }

    @Test
    fun `from omits the country for an international address whose country is not recognised`() {
        // Arrange
        val address =
            AddressDataModel(
                singleLineAddress = "1 Main Street, Springfield",
                townName = "Springfield",
                country = "Not A Country",
                isInternational = true,
            )

        // Act
        val billingAddress = GovUkPayPrefilledCardholderDetails.from("Arthur Dent", address).billingAddress

        // Assert
        assertEquals(GovUkPayBillingAddress("1 Main Street", null, null, "Springfield", null), billingAddress)
    }

    @Test
    fun `from omits the billing address when there is no address`() {
        // Act
        val details = GovUkPayPrefilledCardholderDetails.from("Organisation User", null)

        // Assert
        assertEquals("Organisation User", details.cardholderName)
        assertNull(details.billingAddress)
    }

    @Test
    fun `from truncates values to the GOV UK Pay limits`() {
        // Arrange
        val longTown = "a".repeat(300)
        val longStreet = "b".repeat(300)
        val address =
            AddressDataModel(
                singleLineAddress = "$longStreet, $longTown",
                townName = longTown,
                postcode = "P".repeat(30),
            )

        // Act
        val details = GovUkPayPrefilledCardholderDetails.from(longTown, address)

        // Assert
        assertEquals("a".repeat(255), details.cardholderName)
        assertEquals("b".repeat(255), details.billingAddress?.line1)
        assertEquals("a".repeat(255), details.billingAddress?.city)
        assertEquals("P".repeat(25), details.billingAddress?.postcode)
    }

    @Test
    fun `serialises to the GOV UK Pay field names without null fields`() {
        // Arrange
        val details =
            GovUkPayPrefilledCardholderDetails(
                cardholderName = "Arthur Dent",
                billingAddress = GovUkPayBillingAddress("1 Road", null, "AB1 2CD", "Town", "GB"),
            )
        val objectMapper = ObjectMapper()

        // Act
        val json = objectMapper.writeValueAsString(details)

        // Assert
        assertEquals(
            objectMapper.readTree(
                """
                {
                  "cardholder_name": "Arthur Dent",
                  "billing_address": {
                    "line1": "1 Road",
                    "postcode": "AB1 2CD",
                    "city": "Town",
                    "country": "GB"
                  }
                }
                """.trimIndent(),
            ),
            objectMapper.readTree(json),
        )
    }
}
