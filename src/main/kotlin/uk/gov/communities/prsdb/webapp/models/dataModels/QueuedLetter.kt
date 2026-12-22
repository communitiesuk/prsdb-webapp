package uk.gov.communities.prsdb.webapp.models.dataModels

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplate
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplateModel
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.QueuedLetterTemplateModel

@Serializable
@SerialName("letter")
data class QueuedLetter(
    val template: LetterTemplate,
    val addressLines: List<String>,
    val personalisation: Map<String, String>,
) : QueuedNotification {
    fun toLetterTemplateModel(): LetterTemplateModel = QueuedLetterTemplateModel(template, personalisation)

    fun toLetterAddressDataModel() = LetterAddressDataModel(addressLines)

    companion object {
        fun from(
            recipientAddress: LetterAddressDataModel,
            letter: LetterTemplateModel,
        ) = QueuedLetter(letter.template, recipientAddress.addressLines, letter.toHashMap())
    }
}
