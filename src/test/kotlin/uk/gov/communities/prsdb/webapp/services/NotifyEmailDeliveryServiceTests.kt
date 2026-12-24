package uk.gov.communities.prsdb.webapp.services

import kotlinx.serialization.SerializationException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Named
import org.junit.jupiter.api.Named.named
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.MethodSource
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito
import org.mockito.Mockito.mock
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.constants.DO_NOT_SEND_NOTIFY_ID
import uk.gov.communities.prsdb.webapp.exceptions.EmailNotifyResponseException
import uk.gov.communities.prsdb.webapp.exceptions.NotificationSendFailureReason
import uk.gov.communities.prsdb.webapp.exceptions.NotifyAllowlistException
import uk.gov.communities.prsdb.webapp.exceptions.PersistentEmailSendException
import uk.gov.communities.prsdb.webapp.exceptions.TransientEmailSentException
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplate
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplateModel
import uk.gov.service.notify.NotificationClient
import uk.gov.service.notify.NotificationClientException

class NotifyEmailDeliveryServiceTests {
    private lateinit var notifyClient: NotificationClient
    private lateinit var notifyIdService: NotifyIdService
    private lateinit var emailDeliveryService: NotifyEmailDeliveryService

    @BeforeEach
    fun setup() {
        notifyClient = mock()
        notifyIdService = mock()
        whenever(notifyIdService.getNotifyIdValue(org.mockito.kotlin.any<EmailTemplate>())).thenReturn("template-id")

        emailDeliveryService = NotifyEmailDeliveryService(notifyClient, notifyIdService, false)
    }

    private class TestEmailTemplate(
        val hashMap: HashMap<String, String>,
        override val template: EmailTemplate,
    ) : EmailTemplateModel {
        override fun toHashMap(): HashMap<String, String> = hashMap

        constructor() : this(hashMapOf(), EmailTemplate.LOCAL_COUNCIL_INVITATION_EMAIL)
    }

    @Test
    fun `DeliverEmail rejects an unconfigured template without calling Notify`() {
        whenever(notifyIdService.getNotifyIdValue(EmailTemplate.LOCAL_COUNCIL_INVITATION_EMAIL)).thenReturn("")

        val exception =
            assertThrows<PersistentEmailSendException> { emailDeliveryService.deliverEmail("recipient@example.com", TestEmailTemplate()) }

        assertEquals(NotificationSendFailureReason.TECHNICAL, exception.reason)
        Mockito.verifyNoInteractions(notifyClient)
    }

    @Test
    fun `DeliverEmail skips a template configured not to be sent without calling Notify`() {
        whenever(notifyIdService.getNotifyIdValue(EmailTemplate.LOCAL_COUNCIL_INVITATION_EMAIL)).thenReturn(DO_NOT_SEND_NOTIFY_ID)

        emailDeliveryService.deliverEmail("recipient@example.com", TestEmailTemplate())

        Mockito.verifyNoInteractions(notifyClient)
    }

    @Test
    fun `DeliverEmail sends a matching email using the notification client`() {
        // Arrange
        val expectedHashmap = hashMapOf("test key 1" to "test value", "test key 2" to "test value")
        val expectedTemplateId = EmailTemplate.LOCAL_COUNCIL_INVITATION_EMAIL
        val email = TestEmailTemplate(expectedHashmap, expectedTemplateId)
        val recipientEmail = "an email address"
        val expectedNotifyIdValue = "some id value"

        whenever(notifyIdService.getNotifyIdValue(expectedTemplateId)).thenReturn(expectedNotifyIdValue)

        // Act
        emailDeliveryService.deliverEmail(recipientEmail, email)

        // Assert
        Mockito
            .verify(
                notifyClient,
                Mockito.times(1),
            ).sendEmail(expectedNotifyIdValue, recipientEmail, expectedHashmap, null)
    }

    @ParameterizedTest
    @MethodSource("getIndefiniteProblemExceptionMessages")
    fun `Throws CannotSendEmailsException when the service is unable to send emails`(errorMessage: String) {
        // Arrange
        var innerException = NotificationClientException(errorMessage)
        Mockito
            .doThrow(innerException)
            .whenever(notifyClient)
            .sendEmail(any(), any(), any(), any())

        var thrownException =
            assertThrows<PersistentEmailSendException> { emailDeliveryService.deliverEmail("", TestEmailTemplate()) }

        assertEquals(thrownException.cause, innerException)
    }

    @ParameterizedTest
    @MethodSource("getTemporaryProblemExceptionMessages")
    fun `Throws EmailWasNotSentException when the service failed to send that email`(error: String) {
        // Arrange
        var innerException = NotificationClientException(error)
        Mockito
            .doThrow(innerException)
            .whenever(notifyClient)
            .sendEmail(any(), any(), any(), any())

        var thrownException =
            assertThrows<TransientEmailSentException> { emailDeliveryService.deliverEmail("", TestEmailTemplate()) }

        assertEquals(thrownException.cause, innerException)
    }

    @ParameterizedTest
    @MethodSource("getAllowlistExceptionMessages")
    fun `Throws NotifyAllowlistException when sending to a non-allowlisted recipient using allowlisted Notify`(errorMessage: String) {
        val innerException = NotificationClientException(errorMessage)
        Mockito
            .doThrow(innerException)
            .whenever(notifyClient)
            .sendEmail(any(), any(), any(), any())

        val thrownException =
            assertThrows<NotifyAllowlistException> { emailDeliveryService.deliverEmail("", TestEmailTemplate()) }

        assertEquals(thrownException.cause, innerException)
    }

    @Test
    fun `Throws PersistentEmailSendException not NotifyAllowlistException for allowlist errors when using production Notify`() {
        val productionService = NotifyEmailDeliveryService(notifyClient, notifyIdService, true)
        val errorMessage =
            "Status code: 400 {" +
                "\"errors\":[{\"error\":\"BadRequestError\"," +
                "\"message\":\"Can\u2019t send to this recipient using a team-only API key\"}]," +
                "\"status_code\":400}"
        val innerException = NotificationClientException(errorMessage)
        Mockito
            .doThrow(innerException)
            .whenever(notifyClient)
            .sendEmail(any(), any(), any(), any())

        val thrownException =
            assertThrows<PersistentEmailSendException> { productionService.deliverEmail("", TestEmailTemplate()) }

        assertFalse(thrownException is NotifyAllowlistException)
        assertEquals(thrownException.cause, innerException)
    }

    @ParameterizedTest
    @MethodSource("getUnhandledErrorTypeExceptionMessages")
    fun `Throws SerializationException when Notify returns an error type that email sending does not handle`(errorMessage: String) {
        // Arrange
        Mockito
            .doThrow(NotificationClientException(errorMessage))
            .whenever(notifyClient)
            .sendEmail(any(), any(), any(), any())

        // Act & Assert
        assertThrows<SerializationException> { emailDeliveryService.deliverEmail("", TestEmailTemplate()) }
    }

    @Test
    fun `an empty Notify error list produces an uncertain email failure`() {
        val cause = NotificationClientException("""Status code: 400 {"errors":[],"status_code":400}""")
        Mockito.doThrow(cause).whenever(notifyClient).sendEmail(any(), any(), any(), any())

        val exception =
            assertThrows<TransientEmailSentException> { emailDeliveryService.deliverEmail("recipient@example.com", TestEmailTemplate()) }

        assertEquals(NotificationSendFailureReason.UNKNOWN, exception.reason)
        assertEquals(cause, exception.cause)
    }

    @ParameterizedTest
    @MethodSource("emailFailureReasons")
    fun `Notify errors carry a conservative submission outcome`(
        statusCode: Int,
        errors: String,
        expectedReason: NotificationSendFailureReason,
    ) {
        val innerException =
            NotificationClientException("Status code: $statusCode {\"errors\":[$errors],\"status_code\":$statusCode}")
        Mockito.doThrow(innerException).whenever(notifyClient).sendEmail(any(), any(), any(), any())

        val exception = assertThrows<Exception> { emailDeliveryService.deliverEmail("", TestEmailTemplate()) }
        val reason =
            when (exception) {
                is PersistentEmailSendException -> exception.reason
                is TransientEmailSentException -> exception.reason
                is EmailNotifyResponseException -> exception.reason
                else -> throw exception
            }
        assertEquals(expectedReason, reason)
        assertEquals(innerException, exception.cause)
    }

    companion object {
        @JvmStatic
        fun emailFailureReasons(): List<Arguments> =
            listOf(
                Arguments.of(403, """{"error":"AuthError","message":"bad credentials"}""", NotificationSendFailureReason.TECHNICAL),
                Arguments.of(400, """{"error":"BadRequestError","message":"bad request"}""", NotificationSendFailureReason.INVALID_REQUEST),
                Arguments.of(400, """{"error":"ValidationError","message":"bad email"}""", NotificationSendFailureReason.INVALID_REQUEST),
                Arguments.of(
                    429,
                    """{"error":"TooManyRequestsError","message":"daily limit"}""",
                    NotificationSendFailureReason.DAILY_LIMIT,
                ),
                Arguments.of(429, """{"error":"RateLimitError","message":"minute limit"}""", NotificationSendFailureReason.MINUTE_LIMIT),
                Arguments.of(500, """{"error":"Exception","message":"server error"}""", NotificationSendFailureReason.UNKNOWN),
                Arguments.of(500, """{"error":"BadRequestError","message":"server error"}""", NotificationSendFailureReason.UNKNOWN),
                Arguments.of(
                    400,
                    """{"error":"AuthError","message":"auth"},{"error":"ValidationError","message":"bad email"}""",
                    NotificationSendFailureReason.TECHNICAL,
                ),
                Arguments.of(
                    429,
                    """{"error":"RateLimitError","message":"rate"},{"error":"Exception","message":"server"}""",
                    NotificationSendFailureReason.UNKNOWN,
                ),
            )

        @JvmStatic
        fun getAllowlistExceptionMessages(): List<Named<String>> =
            listOf(
                named(
                    "Team-only API key (typographic apostrophe)",
                    "Status code: 400 {" +
                        "\"errors\":[{\"error\":\"BadRequestError\"," +
                        "\"message\":\"Can\u2019t send to this recipient using a team-only API key\"}]," +
                        "\"status_code\":400}",
                ),
                named(
                    "Trial mode (typographic apostrophe)",
                    "Status code: 400 {" +
                        "\"errors\":[{\"error\":\"BadRequestError\"," +
                        "\"message\":\"Can\u2019t send to this recipient when service is in trial mode - " +
                        "see https://www.notifications.service.gov.uk/trial-mode\"}]," +
                        "\"status_code\":400}",
                ),
                named(
                    "Straight apostrophe variant",
                    "Status code: 400 {" +
                        "\"errors\":[{\"error\":\"BadRequestError\"," +
                        "\"message\":\"Can't send to this recipient using a team-only API key\"}]," +
                        "\"status_code\":400}",
                ),
            )

        @JvmStatic
        fun getTemporaryProblemExceptionMessages(): List<Named<String>> =
            listOf(
                named(
                    "Rate Limit Error",
                    "Status code: 429 {" +
                        "\"errors\":[{\"error\":\"RateLimitError\",\"message\":\"Exceeded rate limit for key type\"}]," +
                        "\"status_code\":429}",
                ),
                named(
                    "Exception",
                    "Status code: 500 {" +
                        "\"errors\":[{\"error\":\"Exception\",\"message\":\"Internal server error\"}]," +
                        "\"status_code\":500}",
                ),
                named(
                    "Multiple transient errors",
                    "Status code: 500 {" +
                        "\"errors\":[" +
                        "{\"error\":\"Exception\",\"message\":\"Internal server error\"}," +
                        "{\"error\":\"RateLimitError\",\"message\":\"Exceeded rate limit for key type\"}]," +
                        "\"status_code\":500}",
                ),
            )

        @JvmStatic
        fun getIndefiniteProblemExceptionMessages(): List<Named<String>> =
            listOf(
                named(
                    "Auth Error",
                    "Status code: 403 {" +
                        "\"errors\":[{\"error\":\"AuthError\",\"message\":\"Invalid token: service not found\"}]," +
                        "\"status_code\":403}",
                ),
                named(
                    "Bad Request Error",
                    "Status code: 400 {" +
                        "\"errors\":[{\"error\":\"BadRequestError\",\"message\":\"Missing personalisation: name\"}]," +
                        "\"status_code\":400}",
                ),
                named(
                    "Too Many Requests Error",
                    "Status code: 429 {" +
                        "\"errors\":[{\"error\":\"TooManyRequestsError\",\"message\":\"Exceeded send limits for today\"}]," +
                        "\"status_code\":429}",
                ),
                named(
                    "Multiple permanent errors",
                    "Status code: 429 {" +
                        "\"errors\":[" +
                        "{\"error\":\"TooManyRequestsError\",\"message\":\"Exceeded send limits for today\"}," +
                        "{\"error\":\"AuthError\",\"message\":\"Invalid token: service not found\"}]," +
                        "\"status_code\":429}",
                ),
                named(
                    "Transient and permanent errors",
                    "Status code: 429 {" +
                        "\"errors\":[" +
                        "{\"error\":\"TooManyRequestsError\",\"message\":\"Exceeded send limits for today\"}," +
                        "{\"error\":\"Exception\",\"message\":\"Internal server error\"}]," +
                        "\"status_code\":429}",
                ),
            )

        @JvmStatic
        fun getUnhandledErrorTypeExceptionMessages(): List<Named<String>> =
            listOf(
                named(
                    "Validation Error",
                    "Status code: 400 {" +
                        "\"errors\":[{\"error\":\"ValidationError\",\"message\":\"email_address Not a valid email address\"}]," +
                        "\"status_code\":400}",
                ),
                named(
                    "Unrecognised error type",
                    "Status code: 400 {" +
                        "\"errors\":[{\"error\":\"UnrecognisedError\",\"message\":\"Something new\"}]," +
                        "\"status_code\":400}",
                ),
                named(
                    "Missing error type",
                    "Status code: 400 {" +
                        "\"errors\":[{\"message\":\"Something new\"}]," +
                        "\"status_code\":400}",
                ),
            )
    }
}
