package uk.gov.communities.prsdb.webapp.models.dataModels

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplate
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplate

class QueuedNotificationTests {
    private val queuedEmail = QueuedEmail(TEST_EMAIL_TEMPLATE, "a@example.com", mapOf("k" to "v"))

    private val queuedLetter = QueuedLetter(TEST_LETTER_TEMPLATE, listOf("A1 1AA"), mapOf("k" to "v"))

    @Test
    fun `toJson encodes a queued email with an email type discriminator`() {
        assertEquals(
            """{"type":"email","template":"${TEST_EMAIL_TEMPLATE.name}","recipientAddress":"a@example.com","personalisation":{"k":"v"}}""",
            queuedEmail.toJson(),
        )
    }

    @Test
    fun `toJson encodes a queued letter with a letter type discriminator`() {
        assertEquals(
            """{"type":"letter","template":"${TEST_LETTER_TEMPLATE.name}","addressLines":["A1 1AA"],"personalisation":{"k":"v"}}""",
            queuedLetter.toJson(),
        )
    }

    @Test
    fun `a queued email decodes as a QueuedEmail`() {
        assertEquals(queuedEmail, Json.decodeFromString<QueuedNotification>(queuedEmail.toJson()))
    }

    @Test
    fun `a queued letter decodes as a QueuedLetter`() {
        assertEquals(queuedLetter, Json.decodeFromString<QueuedNotification>(queuedLetter.toJson()))
    }

    @Test
    fun `a payload without a type discriminator throws a SerializationException`() {
        assertThrows<SerializationException> {
            Json.decodeFromString<QueuedNotification>(
                """{"template":"${TEST_EMAIL_TEMPLATE.name}","recipientAddress":"a@example.com","personalisation":{"k":"v"}}""",
            )
        }
    }

    @Test
    fun `an unrecognised type throws a SerializationException`() {
        assertThrows<SerializationException> { Json.decodeFromString<QueuedNotification>("""{"type":"carrier-pigeon"}""") }
    }

    @Test
    fun `a payload that is not a JSON object throws a SerializationException`() {
        assertThrows<SerializationException> { Json.decodeFromString<QueuedNotification>("[]") }
    }
}

// Any template will do, as these tests only cover serialisation
private val TEST_EMAIL_TEMPLATE = EmailTemplate.entries.first()
private val TEST_LETTER_TEMPLATE = LetterTemplate.entries.first()
