package uk.gov.communities.prsdb.webapp.models.dataModels

import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.VirusScanUnsuccessfulEmail

class QueuedEmailTests {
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
    fun `from captures the recipient, template and personalisation of an email`() {
        val queuedEmail = QueuedEmail.from("recipient@example.com", email)

        assertEquals(QueuedEmail(email.template, "recipient@example.com", email.toHashMap()), queuedEmail)
    }

    @Test
    fun `a queued email survives a JSON round trip`() {
        val queuedEmail = QueuedEmail.from("recipient@example.com", email)

        val decoded = Json.decodeFromString<QueuedEmail>(Json.encodeToString(queuedEmail))

        assertEquals(queuedEmail, decoded)
    }

    @Test
    fun `toEmailTemplateModel recreates an email with the same template and personalisation`() {
        val recreated = QueuedEmail.from("recipient@example.com", email).toEmailTemplateModel()

        assertEquals(email.template, recreated.template)
        assertEquals(email.toHashMap(), recreated.toHashMap())
    }
}
