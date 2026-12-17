package uk.gov.communities.prsdb.webapp.models.viewModels.letterModels

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.context.support.StaticMessageSource
import uk.gov.communities.prsdb.webapp.constants.ADS_USER_SENTINEL_EMAIL_ADDRESS
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryCardViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryListRowViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.UploadedFileUrl
import java.util.Locale

class SummaryLetterTextRendererTests {
    private val messageSource = StaticMessageSource()
    private val renderer = SummaryLetterTextRenderer(messageSource)

    private fun addMessage(
        code: String,
        message: String,
    ) = messageSource.addMessage(code, Locale.getDefault(), message)

    @Test
    fun `renderRows separates a label from a literal value with a colon`() {
        addMessage("label.name", "Name")

        val text = renderer.renderRows(listOf(SummaryListRowViewModel("label.name", "Arthur Dent")))

        assertEquals("Name: Arthur Dent", text)
    }

    @Test
    fun `renderRows follows a question label with its resolved answer without a colon`() {
        addMessage("label.occupied", "Is the property occupied?")
        addMessage("commonText.yes", "Yes")

        val text = renderer.renderRows(listOf(SummaryListRowViewModel("label.occupied", true)))

        assertEquals("Is the property occupied? Yes", text)
    }

    @Test
    fun `renderRows puts each further list item on its own line and each row on a new line`() {
        addMessage("label.address", "Address")
        addMessage("label.bedrooms", "Number of bedrooms")
        val rows =
            listOf(
                SummaryListRowViewModel("label.address", listOf("1 Example Road", "Townville", "AB1 2CD")),
                SummaryListRowViewModel("label.bedrooms", 3),
            )

        val text = renderer.renderRows(rows)

        assertEquals("Address: 1 Example Road\nTownville\nAB1 2CD\nNumber of bedrooms: 3", text)
    }

    @Test
    fun `renderRows formats dates`() {
        addMessage("label.issueDate", "Issue date")

        val text = renderer.renderRows(listOf(SummaryListRowViewModel("label.issueDate", kotlinx.datetime.LocalDate(2025, 3, 1))))

        assertEquals("Issue date: 1 March 2025", text)
    }

    @Test
    fun `renderRows resolves heading and value params`() {
        addMessage("label.freeholder", "Freeholder {0}")
        addMessage("value.households", "{0} households")
        val row =
            SummaryListRowViewModel(
                "label.freeholder",
                "value.households",
                optionalFieldHeadingParam = 2,
                optionalFieldValueParam = 3,
            )

        val text = renderer.renderRows(listOf(row))

        assertEquals("Freeholder 2: 3 households", text)
    }

    @Test
    fun `renderRows shows only the label when there is no value`() {
        addMessage("label.licence", "Licence")

        val text = renderer.renderRows(listOf(SummaryListRowViewModel("label.licence", null)))

        assertEquals("Licence", text)
    }

    @Test
    fun `renderRows leaves out rows whose value is an uploaded file`() {
        addMessage("label.type", "Certificate type")
        val rows =
            listOf(
                SummaryListRowViewModel("label.type", "Gas safety certificate"),
                SummaryListRowViewModel("label.file", UploadedFileUrl("file.key", "gas.pdf")),
                SummaryListRowViewModel("label.files", listOf(UploadedFileUrl("file.key", "gas.pdf"))),
            )

        val text = renderer.renderRows(rows)

        assertEquals("Certificate type: Gas safety certificate", text)
    }

    @Test
    fun `renderRows shows the ADS sentinel email address as not provided`() {
        addMessage("label.email", "Email address")
        addMessage("commonText.notProvided", "Not provided")

        val text = renderer.renderRows(listOf(SummaryListRowViewModel("label.email", ADS_USER_SENTINEL_EMAIL_ADDRESS)))

        assertEquals("Email address: Not provided", text)
    }

    @Test
    fun `renderCards shows each card's title, rows and body text, with a blank line between cards`() {
        addMessage("card.title", "Freeholder {0}")
        addMessage("label.name", "Name")
        addMessage("card.body", "We'll <strong>write</strong> to them")
        val cards =
            listOf(
                SummaryCardViewModel(
                    title = "card.title",
                    summaryList = listOf(SummaryListRowViewModel("label.name", "Daniel Roberts")),
                    cardNumber = "1",
                    bodyTextKey = "card.body",
                ),
                SummaryCardViewModel(title = "Sarah Thompson", summaryList = emptyList(), cardNumber = "2"),
            )

        val text = renderer.renderCards(cards)

        assertEquals("Freeholder 1\nName: Daniel Roberts\nWe'll write to them\n\nSarah Thompson", text)
    }

    @Test
    fun `renderText resolves a message and strips its HTML`() {
        addMessage("body.text", "You <strong>must</strong> provide this")

        assertEquals("You must provide this", renderer.renderText("body.text"))
    }

    @Test
    fun `joinGroups separates non-blank groups with a blank line`() {
        assertEquals("First\n\nSecond", renderer.joinGroups("First", "", "Second"))
    }
}
