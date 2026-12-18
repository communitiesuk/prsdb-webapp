package uk.gov.communities.prsdb.webapp.models.viewModels.letterModels

import uk.gov.communities.prsdb.webapp.models.dataModels.FreeholderDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyUpdater

data class FreeholdersUpdatedLetter(
    val recipientName: String,
    val updater: PropertyUpdater,
    val propertyAddress: String,
    val prn: String,
    val freeholders: List<FreeholderDataModel>,
) : LetterTemplateModel {
    override val template = LetterTemplate.FREEHOLDERS_UPDATED_LETTER
    private val footerKey = "footer"

    override fun toHashMap(): HashMap<String, String> =
        hashMapOf(
            "heading" to headingText(),
            "recipient name" to recipientName,
            "updater" to updaterText(),
            "property address" to propertyAddress,
            "prn" to prn,
            "freeholders" to freeholders.joinToString("\n\n") { it.toLetterText() },
            footerKey to LETTER_FOOTER,
        )

    // The joint landlord heading in the design is worded differently, so the whole heading is a placeholder
    private fun headingText() =
        when (updater) {
            PropertyUpdater.YOU -> "You have updated the freeholder details for a property"
            PropertyUpdater.JOINT_LANDLORD -> "A joint landlord has updated the freeholder details"
            PropertyUpdater.LETTING_AGENT -> throw IllegalStateException("Letting agents cannot update freeholders")
        }

    private fun updaterText() =
        when (updater) {
            PropertyUpdater.YOU -> "You have"
            PropertyUpdater.JOINT_LANDLORD -> "A joint landlord has"
            PropertyUpdater.LETTING_AGENT -> throw IllegalStateException("Letting agents cannot update freeholders")
        }

    // Only postal addresses entered in this journey are available, as they aren't stored
    private fun FreeholderDataModel.toLetterText(): String =
        if (!detailsKnown) {
            "Unknown freeholder\n$UNKNOWN_FREEHOLDER_TEXT"
        } else {
            listOfNotNull(
                "Name: $name",
                address?.let { "Address: ${it.singleLineAddress}" },
                email?.let { "Email: $it" },
            ).joinToString("\n")
        }

    companion object {
        private const val UNKNOWN_FREEHOLDER_TEXT =
            "You told us there was another freeholder, but you cannot currently provide their details."
    }
}
