package uk.gov.communities.prsdb.webapp.journeys.propertyRegistration

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebComponent
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.SummaryLetterTextRenderer
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryCardViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryListRowViewModel

// Renders the check your answers content as letter text, following the sections, order and conditions of
// propertyRegistrationCheckAnswersForm.html
@PrsdbWebComponent
class PropertyRegistrationCyaLetterTextHelper(
    private val renderer: SummaryLetterTextRenderer,
) {
    fun getLetterText(state: PropertyRegistrationJourneyState): String {
        val content = state.cyaStep.stepConfig.getStepSpecificContent(state)
        return renderer.joinGroups(
            section("forms.checkPropertyAnswers.propertyDetails.heading", renderer.renderRows(content.rows("propertyDetails"))),
            getPeopleResponsibleSection(content),
            getCorrespondenceSection(content),
            getOccupancySection(content),
            getLettingAgentDelegationSection(content),
            getUnoccupiedDelegationSection(content),
            getRentedOutSections(content),
        )
    }

    private fun getPeopleResponsibleSection(content: Map<String, Any?>): String {
        val freeholdersGroup =
            if (content["freeholdersCards"] != null) {
                group(content.requiredText("freeholdersHeadingKey"), renderer.renderCards(content.cards("freeholdersCards")))
            } else {
                ""
            }
        val superiorLandlordsGroup =
            if (content["superiorLandlordsRows"] != null || content["superiorLandlordsCards"] != null) {
                group(
                    "forms.checkPropertyAnswers.peopleResponsibleForThisProperty.otherPeopleInOwnershipChain.heading",
                    renderer.renderRows(content.rows("superiorLandlordsRows")),
                    renderer.renderCards(content.cards("superiorLandlordsCards")),
                )
            } else {
                ""
            }
        val propertyManagerGroup =
            if (content["propertyManagerRows"] != null || content["propertyManagerCards"] != null) {
                group(
                    "forms.checkPropertyAnswers.peopleResponsibleForThisProperty.propertyManager.heading",
                    renderer.renderRows(content.rows("propertyManagerRows")),
                    renderer.renderCards(content.cards("propertyManagerCards")),
                )
            } else {
                ""
            }
        return section(
            content.requiredText("peopleResponsibleForThisPropertyHeadingKey"),
            group("forms.checkPropertyAnswers.jointLandlordsDetails.heading", renderer.renderRows(content.rows("jointLandlordsRows"))),
            group("propertyDetails.peopleResponsible.ownership.heading", renderer.renderRows(content.rows("ownershipRows"))),
            freeholdersGroup,
            superiorLandlordsGroup,
            propertyManagerGroup,
        )
    }

    private fun getCorrespondenceSection(content: Map<String, Any?>): String {
        val rows = content.rows("correspondenceRows")
        if (rows.isEmpty()) return ""
        return section("registerProperty.taskList.aboutYourProperty.correspondence", renderer.renderRows(rows))
    }

    private fun getOccupancySection(content: Map<String, Any?>): String {
        val rows = content.rows("occupancyDetails")
        if (rows.isEmpty()) return ""
        return section("forms.checkPropertyAnswers.occupancy.heading", renderer.renderRows(rows))
    }

    private fun getLettingAgentDelegationSection(content: Map<String, Any?>): String {
        val rows = content.rows("lettingAgentDelegation")
        if (rows.isEmpty()) return ""
        // TODO PDJB-2507: Check whether this body text needs rewording for a letter sent after payment
        val bodyText =
            if (content["lettingAgentDelegationBodyText"] == true) {
                renderer.renderText("forms.checkPropertyAnswers.lettingAgentDelegation.bodyText")
            } else {
                ""
            }
        return section(LETTING_AGENT_DELEGATION_HEADING_KEY, bodyText, renderer.renderRows(rows))
    }

    private fun getUnoccupiedDelegationSection(content: Map<String, Any?>): String {
        if (content["showLettingAgentDelegationUnoccupiedPanel"] != true) return ""
        return section(
            LETTING_AGENT_DELEGATION_HEADING_KEY,
            renderer.renderText("forms.checkPropertyAnswers.lettingAgentDelegation.unoccupiedBodyText"),
        )
    }

    private fun getRentedOutSections(content: Map<String, Any?>): String {
        if (content["hideDelegatedSections"] == true) return ""
        return renderer.joinGroups(
            section(content.requiredText("rentedOutLicensingHeadingKey"), renderer.renderRows(content.rows("rentedOutLicensingRows"))),
            getGasSafetySection(content),
            getElectricalSafetySection(content),
            getEpcSection(content),
            getTenancySection(content),
        )
    }

    private fun getGasSafetySection(content: Map<String, Any?>): String {
        val certRows = content.rows("gasCertRows")
        val certGroup = if (certRows.isNotEmpty()) group("checkGasSafety.certSubHeading", renderer.renderRows(certRows)) else ""
        return section(
            content.requiredText("rentedOutGasHeadingKey"),
            renderer.renderRows(content.rows("gasSupplyRows")),
            certGroup,
            textOrEmpty(content.text("gasInsetTextKey")),
        )
    }

    private fun getElectricalSafetySection(content: Map<String, Any?>): String =
        section(
            content.requiredText("rentedOutElectricalHeadingKey"),
            renderer.renderRows(content.rows("electricalRows")),
            textOrEmpty(content.text("electricalInsetTextKey")),
        )

    private fun getEpcSection(content: Map<String, Any?>): String {
        val epcCard =
            content.text("epcCardTitle")?.let { title ->
                renderer.renderCards(listOf(SummaryCardViewModel(title = title, summaryList = content.rows("epcCardRows"))))
            }
        return section(
            content.requiredText("rentedOutEpcHeadingKey"),
            epcCard.orEmpty(),
            textOrEmpty(content.text("epcExpiredTextKey")),
            renderer.renderRows(content.rows("tenancyCheckRows")),
            textOrEmpty(content.text("lowRatingTextKey")),
            renderer.renderRows(content.rows("exemptionReasonRows")),
            renderer.renderRows(content.rows("nonEpcRows")),
            textOrEmpty(content.text("epcInsetTextKey")),
        )
    }

    private fun getTenancySection(content: Map<String, Any?>): String {
        val rows = content.rows("rentedOutTenancyRows")
        val unoccupiedTextKey = content.text("tenancyUnoccupiedBodyTextKey")
        if (rows.isEmpty() && unoccupiedTextKey == null) return ""
        return section(
            content.requiredText("rentedOutTenancyHeadingKey"),
            renderer.renderRows(rows),
            textOrEmpty(unoccupiedTextKey),
        )
    }

    private fun section(
        headingKey: String,
        vararg groups: String,
    ): String = renderer.joinGroups("# ${renderer.renderText(headingKey)}", *groups)

    private fun group(
        subheadingKey: String,
        vararg parts: String,
    ): String = (listOf(renderer.renderText(subheadingKey)) + parts).filter { it.isNotBlank() }.joinToString("\n")

    private fun textOrEmpty(key: String?): String = key?.let { renderer.renderText(it) }.orEmpty()

    private fun Map<String, Any?>.rows(key: String): List<SummaryListRowViewModel> =
        (this[key] as? List<*>)?.filterIsInstance<SummaryListRowViewModel>().orEmpty()

    private fun Map<String, Any?>.cards(key: String): List<SummaryCardViewModel> =
        (this[key] as? List<*>)?.filterIsInstance<SummaryCardViewModel>().orEmpty()

    private fun Map<String, Any?>.text(key: String): String? = this[key] as? String

    private fun Map<String, Any?>.requiredText(key: String): String =
        checkNotNull(text(key)) { "Missing $key in the check your answers content" }

    companion object {
        private const val LETTING_AGENT_DELEGATION_HEADING_KEY = "forms.checkPropertyAnswers.lettingAgentDelegation.subheading"
    }
}
