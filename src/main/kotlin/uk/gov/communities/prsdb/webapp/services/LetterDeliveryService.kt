package uk.gov.communities.prsdb.webapp.services

import uk.gov.communities.prsdb.webapp.models.dataModels.LetterAddressDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplateModel

interface LetterDeliveryService {
    /**
     * Submits a letter; successful return does not confirm postal delivery.
     */
    fun deliverLetter(
        recipientAddress: LetterAddressDataModel,
        letter: LetterTemplateModel,
    )
}
