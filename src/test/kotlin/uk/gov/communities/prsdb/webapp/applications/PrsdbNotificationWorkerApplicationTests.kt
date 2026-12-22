package uk.gov.communities.prsdb.webapp.applications

import io.awspring.cloud.sqs.operations.SqsTemplate
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Test
import org.mockito.Mockito.timeout
import org.mockito.kotlin.argThat
import org.mockito.kotlin.eq
import org.mockito.kotlin.verify
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.ApplicationContext
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.TestPropertySource
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean
import software.amazon.awssdk.services.sqs.SqsAsyncClient
import software.amazon.awssdk.services.sqs.model.CreateQueueResponse
import uk.gov.communities.prsdb.webapp.TestcontainersConfiguration
import uk.gov.communities.prsdb.webapp.local.services.NotificationDeliveryStubService
import uk.gov.communities.prsdb.webapp.models.dataModels.LetterAddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.QueuedEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplate
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplateModel
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplate
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplateModel
import uk.gov.communities.prsdb.webapp.services.EmailNotificationService
import uk.gov.communities.prsdb.webapp.services.LetterNotificationService

// Dedicated queues keep this test independent of notifications other tests leave on the shared queue
@Import(TestcontainersConfiguration::class, PrsdbNotificationWorkerApplicationTests.NotificationWorkerTestsQueueConfiguration::class)
@SpringBootTest
@ActiveProfiles("web-server-deactivated", "notification-worker", "local")
@TestPropertySource(
    properties = [
        "EMAILNOTIFICATIONS_APIKEY",
        "notification-queue.name=$NOTIFICATION_WORKER_TESTS_QUEUE",
        "notification-queue.listener.auto-startup=true",
        "legacy-email-queue.name=$LEGACY_EMAIL_QUEUE_WORKER_TESTS_QUEUE",
    ],
)
class PrsdbNotificationWorkerApplicationTests {
    @MockitoSpyBean
    lateinit var notificationDeliveryStubService: NotificationDeliveryStubService

    @Autowired
    private lateinit var emailNotificationService: EmailNotificationService<TestEmail>

    @Autowired
    private lateinit var letterNotificationService: LetterNotificationService<TestLetter>

    @Autowired
    lateinit var context: ApplicationContext

    @Autowired
    lateinit var sqsTemplate: SqsTemplate

    @Test
    fun `a sent email is delivered by the notification queue listener`() {
        val email = TestEmail()

        emailNotificationService.sendEmail("round-trip@example.com", email)

        verify(notificationDeliveryStubService, timeout(10_000)).deliverEmail(
            eq("round-trip@example.com"),
            argThat { template == email.template && toHashMap() == email.toHashMap() },
        )
    }

    @Test
    fun `a sent letter is delivered by the notification queue listener`() {
        val letter = TestLetter()
        val address = LetterAddressDataModel(listOf("Jane Smith", "2 Other Street", "OT1 1OT"))

        letterNotificationService.sendLetter(address, letter)

        verify(notificationDeliveryStubService, timeout(10_000)).deliverLetter(
            eq(address),
            argThat { template == letter.template && toHashMap() == letter.toHashMap() },
        )
    }

    // TODO: PDJB-2551: Remove this test
    @Test
    fun `an email left on the legacy email queue is delivered by the legacy email queue listener`() {
        val email = TestEmail()

        // Emails on the legacy queue were sent without a type discriminator
        sqsTemplate.send(LEGACY_EMAIL_QUEUE_WORKER_TESTS_QUEUE, Json.encodeToString(QueuedEmail.from("legacy@example.com", email)))

        verify(notificationDeliveryStubService, timeout(10_000)).deliverEmail(
            eq("legacy@example.com"),
            argThat { template == email.template && toHashMap() == email.toHashMap() },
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

    // The listeners fail to start if their queues don't exist, so the queues are created while the context loads
    class NotificationWorkerTestsQueueConfiguration {
        @Bean
        fun notificationWorkerTestsQueue(sqsAsyncClient: SqsAsyncClient): CreateQueueResponse =
            sqsAsyncClient.createQueue { it.queueName(NOTIFICATION_WORKER_TESTS_QUEUE) }.join()

        @Bean
        fun legacyEmailQueueWorkerTestsQueue(sqsAsyncClient: SqsAsyncClient): CreateQueueResponse =
            sqsAsyncClient.createQueue { it.queueName(LEGACY_EMAIL_QUEUE_WORKER_TESTS_QUEUE) }.join()
    }
}

private const val NOTIFICATION_WORKER_TESTS_QUEUE = "notification-worker-tests"
private const val LEGACY_EMAIL_QUEUE_WORKER_TESTS_QUEUE = "legacy-email-queue-worker-tests"
