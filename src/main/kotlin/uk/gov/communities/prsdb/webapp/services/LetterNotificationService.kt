package uk.gov.communities.prsdb.webapp.services

import org.springframework.stereotype.Service
import uk.gov.communities.prsdb.webapp.models.dataModels.LetterAddressDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplateModel

@Service
class LetterNotificationService<in LetterModel : LetterTemplateModel>(
    private val notificationQueueService: NotificationQueueService,
) {
    fun sendLetter(
        recipientAddress: LetterAddressDataModel,
        letter: LetterModel,
    ) {
        notificationQueueService.enqueueLetter(recipientAddress, letter)
    }
}
