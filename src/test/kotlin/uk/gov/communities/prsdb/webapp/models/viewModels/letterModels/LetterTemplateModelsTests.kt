package uk.gov.communities.prsdb.webapp.models.viewModels.letterModels

import org.junit.jupiter.api.Assertions
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.MethodSource
import uk.gov.communities.prsdb.webapp.models.dataModels.AddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.FreeholderDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdater
import uk.gov.communities.prsdb.webapp.services.NotifyLetterNotificationService
import uk.gov.communities.prsdb.webapp.testHelpers.NotifyTemplateMetadataFactory

class LetterTemplateModelsTests {
    companion object {
        @JvmStatic
        private fun templateList() =
            listOf(
                LetterTemplateTestData(
                    FreeholderAddedToPropertyLetter(
                        freeholderName = "Sarah Thompson",
                        propertyAddress = "12 Real Street\nBristol\nBS8 1AA",
                        landlords = listOf("Jamie Jameson (jamie@example.com)"),
                        freeholderAddress = "18 Market Street\nBristol\nBS1 4DJ",
                        privacyNoticeUrl = "example.test/landlord/privacy-notice",
                    ),
                    "/letters/FreeholderAddedToPropertyLetter.md",
                ),
                LetterTemplateTestData(
                    SuperiorLandlordAddedToPropertyLetter(
                        superiorLandlordName = "Daniel Roberts",
                        propertyAddress = "12 Real Street\nBristol\nBS8 1AA",
                        landlords = listOf("Jamie Jameson (jamie@example.com)"),
                        superiorLandlordAddress = "18 Market Street\nBristol\nBS1 4DJ",
                        privacyNoticeUrl = "example.test/landlord/privacy-notice",
                    ),
                    "/letters/SuperiorLandlordAddedToPropertyLetter.md",
                ),
                LetterTemplateTestData(
                    FreeholdersUpdatedLetter(
                        recipientName = "Kim Chi",
                        updater = PropertyUpdater.YOU,
                        propertyAddress = "12 Real Street\nBristol\nBS8 1AA",
                        prn = "P-XXXX-XXXX",
                        freeholders =
                            listOf(
                                FreeholderDataModel(
                                    detailsKnown = true,
                                    name = "Sarah Thompson",
                                    email = "sarah@example.com",
                                ),
                            ),
                    ),
                    "/letters/FreeholdersUpdatedLetter.md",
                ),
            )
    }

    data class LetterTemplateTestData(
        val model: LetterTemplateModel,
        val markdownLocation: String,
    ) {
        override fun toString(): String = model.javaClass.simpleName
    }

    @Test
    fun `Freeholder added to property letter formats landlords as bullets and preserves multiline addresses`() {
        val letter =
            FreeholderAddedToPropertyLetter(
                freeholderName = "Sarah Thompson",
                propertyAddress = "12 Real Street\nBristol\nBS8 1AA",
                landlords = listOf("Jamie Jameson (jamie@example.com)", "Tommy Cat (tommy@example.com)"),
                freeholderAddress = "18 Market Street\nBristol\nBS1 4DJ",
                privacyNoticeUrl = "example.test/landlord/privacy-notice",
            )

        val personalisation = letter.toHashMap()

        Assertions.assertEquals(
            "* Jamie Jameson (jamie@example.com)\n* Tommy Cat (tommy@example.com)",
            personalisation["landlords"],
        )
        Assertions.assertEquals("12 Real Street\nBristol\nBS8 1AA", personalisation["property address"])
        Assertions.assertEquals("18 Market Street\nBristol\nBS1 4DJ", personalisation["freeholder address"])
        Assertions.assertEquals("example.test/landlord/privacy-notice", personalisation["privacy notice"])
    }

    @Test
    fun `Freeholders updated letter shows each freeholder's name with their email or the address entered in this update`() {
        val letter =
            FreeholdersUpdatedLetter(
                recipientName = "Kim Chi",
                updater = PropertyUpdater.YOU,
                propertyAddress = "12 Real Street\nBristol\nBS8 1AA",
                prn = "P-XXXX-XXXX",
                freeholders =
                    listOf(
                        FreeholderDataModel(detailsKnown = true, name = "Sarah Thompson", email = "sarah@example.com"),
                        FreeholderDataModel(
                            detailsKnown = true,
                            name = "Daniel Roberts",
                            address = AddressDataModel(singleLineAddress = "18 Market Street, Bristol, BS1 4DJ"),
                        ),
                        FreeholderDataModel(detailsKnown = true, name = "Ann Saved"),
                        FreeholderDataModel(detailsKnown = false),
                    ),
            )

        val personalisation = letter.toHashMap()

        Assertions.assertEquals(
            "Name: Sarah Thompson\nEmail: sarah@example.com\n\n" +
                "Name: Daniel Roberts\nAddress: 18 Market Street, Bristol, BS1 4DJ\n\n" +
                "Name: Ann Saved\n\n" +
                "Unknown freeholder\nYou told us there was another freeholder, but you cannot currently provide their details.",
            personalisation["freeholders"],
        )
        Assertions.assertEquals("12 Real Street\nBristol\nBS8 1AA", personalisation["property address"])
        Assertions.assertEquals("P-XXXX-XXXX", personalisation["prn"])
        Assertions.assertEquals("Kim Chi", personalisation["recipient name"])
    }

    @ParameterizedTest
    @CsvSource(
        "YOU,You have,You have updated the freeholder details for a property",
        "JOINT_LANDLORD,A joint landlord has,A joint landlord has updated the freeholder details",
    )
    fun `Freeholders updated letter phrases the updater and heading for the letter`(
        updater: PropertyUpdater,
        expectedUpdater: String,
        expectedHeading: String,
    ) {
        val personalisation = FreeholdersUpdatedLetter("Kim Chi", updater, "12 Real Street", "P-XXXX-XXXX", emptyList()).toHashMap()

        Assertions.assertEquals(expectedUpdater, personalisation["updater"])
        Assertions.assertEquals(expectedHeading, personalisation["heading"])
    }

    @ParameterizedTest(name = "{0} keys match markdown")
    @MethodSource("templateList")
    fun `LetterTemplateModels hashmaps have keys that match the parameters in their markdown templates`(testData: LetterTemplateTestData) {
        // Arrange
        val letterTemplateMetadata = NotifyTemplateMetadataFactory(null, "/letters/letterTemplates.json")
        val storedBody = javaClass.getResource(testData.markdownLocation)?.readText() ?: ""
        val storedMetadata =
            letterTemplateMetadata.metadataList.single { metadata ->
                metadata.enumName == testData.model.template.name
            }

        val subjectParameters = storedMetadata.subject?.let(::extractParameters).orEmpty()
        val bodyParameters = extractParameters(storedBody)
        val parameters = (subjectParameters + bodyParameters).distinct()

        // Act
        val modelHashMap = testData.model.toHashMap()

        // Assert
        Assertions.assertEquals(parameters.toSet(), modelHashMap.keys)
    }

    @ParameterizedTest(name = "{0} keys are not reserved address keys")
    @MethodSource("templateList")
    fun `LetterTemplateModels hashmaps do not have keys that clash with the recipient address`(testData: LetterTemplateTestData) {
        // Act
        val modelHashMap = testData.model.toHashMap()

        // Assert
        val reservedKeys = modelHashMap.keys.filter { NotifyLetterNotificationService.isReservedAddressKey(it) }
        Assertions.assertTrue(reservedKeys.isEmpty(), "Reserved address keys found: $reservedKeys")
    }

    private fun extractParameters(body: String): List<String> {
        val parameterRegex = Regex("\\(\\((.*?)\\)\\)")
        return parameterRegex.findAll(body).map { result -> result.value.trim(')').trim('(') }.toList()
    }
}
