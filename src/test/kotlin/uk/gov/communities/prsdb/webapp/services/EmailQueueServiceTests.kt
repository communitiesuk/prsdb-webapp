package uk.gov.communities.prsdb.webapp.services

import io.awspring.cloud.sqs.operations.SqsTemplate
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.kotlin.any
import org.mockito.kotlin.mock
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.exceptions.TransientEmailSentException
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.VirusScanUnsuccessfulEmail

class EmailQueueServiceTests {
    private val sqsTemplate: SqsTemplate = mock()
    private val emailQueueService = EmailQueueService(sqsTemplate, "test-email-queue")

    // This only tests the general email functionality, so any email will do. Replace it if VirusScanUnsuccessfulEmail is ever removed.
    private val email =
        VirusScanUnsuccessfulEmail(
            recipientName = "Jane Smith",
            certificateType = "Gas safety certificate",
            propertyAddress = "1 Example Street, Example Town, EX1 1EX",
            prn = "P-XXXX-YYYY",
            linkUrl = "https://example.com/property/1",
        )

    @Test
    fun `enqueue throws a TransientEmailSentException when sending fails`() {
        whenever(sqsTemplate.send(any<String>(), any<String>())).thenThrow(RuntimeException("SQS unavailable"))

        assertThrows<TransientEmailSentException> { emailQueueService.enqueue("recipient@example.com", email) }
    }
}
