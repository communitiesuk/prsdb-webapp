package uk.gov.communities.prsdb.webapp.services

import io.awspring.cloud.sqs.operations.SqsTemplate
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.TestPropertySource
import org.springframework.test.context.bean.override.mockito.MockitoBean
import software.amazon.awssdk.services.s3.S3Client
import software.amazon.awssdk.services.sqs.SqsAsyncClient
import software.amazon.awssdk.transfer.s3.S3TransferManager
import uk.gov.communities.prsdb.webapp.TestcontainersConfiguration
import uk.gov.communities.prsdb.webapp.clients.OsDownloadsClient
import uk.gov.communities.prsdb.webapp.exceptions.TransientEmailSentException
import uk.gov.communities.prsdb.webapp.models.dataModels.LetterAddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.QueuedEmail
import uk.gov.communities.prsdb.webapp.models.dataModels.QueuedLetter
import uk.gov.communities.prsdb.webapp.models.dataModels.QueuedNotification
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplate
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplateModel
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplate
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplateModel

// A dedicated queue keeps this test independent of notification queue listeners running in other cached test contexts
@Import(TestcontainersConfiguration::class)
@SpringBootTest
@ActiveProfiles("web-server-deactivated", "local")
@TestPropertySource(
    properties = ["EMAILNOTIFICATIONS_APIKEY", "OS_API_KEY", "notification-queue.name=$NOTIFICATION_QUEUE_SERVICE_SQS_TESTS_QUEUE"],
)
class NotificationQueueServiceSqsTests {
    @MockitoBean
    lateinit var s3: S3TransferManager

    @MockitoBean
    lateinit var s3client: S3Client

    @MockitoBean
    lateinit var osDownloadsClient: OsDownloadsClient

    @Autowired
    lateinit var notificationQueueService: NotificationQueueService

    @Autowired
    lateinit var sqsTemplate: SqsTemplate

    @Autowired
    lateinit var sqsAsyncClient: SqsAsyncClient

    private val email = TestEmail()

    private val letter = TestLetter()

    private val address = LetterAddressDataModel(listOf("Jane Smith", "2 Other Street", "OT1 1OT"))

    @BeforeEach
    fun createQueue() {
        sqsAsyncClient.createQueue { it.queueName(NOTIFICATION_QUEUE_SERVICE_SQS_TESTS_QUEUE) }.join()
    }

    @Test
    fun `enqueueEmail puts the serialised email on the queue`() {
        notificationQueueService.enqueueEmail("recipient@example.com", email)

        val message = sqsTemplate.receive(NOTIFICATION_QUEUE_SERVICE_SQS_TESTS_QUEUE, String::class.java)
        assertEquals(
            QueuedEmail.from("recipient@example.com", email),
            Json.decodeFromString<QueuedNotification>(message.get().payload),
        )
    }

    @Test
    fun `enqueueLetter puts the serialised letter on the queue`() {
        notificationQueueService.enqueueLetter(address, letter)

        val message = sqsTemplate.receive(NOTIFICATION_QUEUE_SERVICE_SQS_TESTS_QUEUE, String::class.java)
        assertEquals(
            QueuedLetter.from(address, letter),
            Json.decodeFromString<QueuedNotification>(message.get().payload),
        )
    }

    @Test
    fun `enqueueEmail fails without creating the queue when the queue does not exist`() {
        val missingQueueService = NotificationQueueService(sqsTemplate, MISSING_QUEUE)

        assertThrows<TransientEmailSentException> { missingQueueService.enqueueEmail("recipient@example.com", email) }

        assertTrue(
            sqsAsyncClient
                .listQueues { it.queueNamePrefix(MISSING_QUEUE) }
                .join()
                .queueUrls()
                .isEmpty(),
        )
    }

    private class TestEmail : EmailTemplateModel {
        override val template = EmailTemplate.entries.first()

        override fun toHashMap() = hashMapOf("emailKey" to "emailValue")
    }

    private class TestLetter : LetterTemplateModel {
        override val template = LetterTemplate.entries.first()

        override fun toHashMap() = hashMapOf("letterKey" to "letterValue")
    }
}

private const val NOTIFICATION_QUEUE_SERVICE_SQS_TESTS_QUEUE = "notification-queue-service-sqs-tests"
private const val MISSING_QUEUE = "notification-queue-service-sqs-tests-missing-queue"
