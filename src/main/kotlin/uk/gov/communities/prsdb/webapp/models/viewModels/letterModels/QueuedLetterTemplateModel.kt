package uk.gov.communities.prsdb.webapp.models.viewModels.letterModels

class QueuedLetterTemplateModel(
    override val template: LetterTemplate,
    private val personalisation: Map<String, String>,
) : LetterTemplateModel {
    override fun toHashMap(): HashMap<String, String> = HashMap(personalisation)
}
