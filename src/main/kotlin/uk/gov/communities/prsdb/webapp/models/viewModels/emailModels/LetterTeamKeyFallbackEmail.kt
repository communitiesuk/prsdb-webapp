package uk.gov.communities.prsdb.webapp.models.viewModels.emailModels

import uk.gov.communities.prsdb.webapp.models.dataModels.LetterAddressDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplateModel

// Sent to the Notify fallback address in place of a letter that Notify rejected because it was sent with a team API key
data class LetterTeamKeyFallbackEmail(
    val letter: LetterTemplateModel,
    val letterIntendedAddress: LetterAddressDataModel,
) : EmailTemplateModel {
    override val template = EmailTemplate.LETTER_TEAM_KEY_FALLBACK_EMAIL

    override fun toHashMap(): HashMap<String, String> =
        hashMapOf(
            "letter template" to letter.template.name,
            "recipient address" to letterIntendedAddress.addressLines.joinToString("\n"),
            "personalisation" to
                letter
                    .toHashMap()
                    .toSortedMap()
                    .entries
                    .joinToString("\n") { (key, value) -> "$key: $value" },
        )
}
