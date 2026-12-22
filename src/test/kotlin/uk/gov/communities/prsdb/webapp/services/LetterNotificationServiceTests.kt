package uk.gov.communities.prsdb.webapp.services

import org.junit.jupiter.api.Test
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import uk.gov.communities.prsdb.webapp.models.dataModels.LetterAddressDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplate
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplateModel

class LetterNotificationServiceTests {
    private val notificationQueueService: NotificationQueueService = mock()
    private val letterNotificationService = LetterNotificationService<TestLetter>(notificationQueueService)

    private val letter = TestLetter()

    private val address = LetterAddressDataModel(listOf("Jane Smith", "2 Other Street", "OT1 1OT"))

    @Test
    fun `sendLetter adds the letter to the notification queue`() {
        letterNotificationService.sendLetter(address, letter)

        verify(notificationQueueService).enqueueLetter(address, letter)
    }

    private class TestLetter : LetterTemplateModel {
        override val template = LetterTemplate.entries.first()

        override fun toHashMap() = hashMapOf("key" to "value")
    }
}
