package uk.gov.communities.prsdb.webapp.models.viewModels.letterModels

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.context.support.StaticMessageSource
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryListRowViewModel
import java.time.LocalDate
import java.util.Locale

class LetterFormatUtilsTests {
    private val messageSource =
        StaticMessageSource().apply {
            addMessage("heading.name", Locale.getDefault(), "Name")
            addMessage("heading.dateOfBirth", Locale.getDefault(), "Date of birth")
            addMessage("heading.address", Locale.getDefault(), "Home address")
            addMessage("heading.answer", Locale.getDefault(), "Answer")
            addMessage("commonText.yes", Locale.getDefault(), "Yes")
        }

    @Test
    fun `toLetterText puts single values on the same line as their heading`() {
        val rows = listOf(SummaryListRowViewModel("heading.name", "John Smith"))

        assertEquals("Name: John Smith", rows.toLetterText(messageSource))
    }

    @Test
    fun `toLetterText puts each list value on its own line after the heading`() {
        val rows =
            listOf(
                SummaryListRowViewModel("heading.name", "John Smith"),
                SummaryListRowViewModel("heading.address", listOf("1 Example Street", "Bristol", "BS1 1AA")),
            )

        assertEquals("Name: John Smith\nHome address:\n1 Example Street\nBristol\nBS1 1AA", rows.toLetterText(messageSource))
    }

    @Test
    fun `toLetterText formats dates as they appear on the check your answers page`() {
        val rows = listOf(SummaryListRowViewModel("heading.dateOfBirth", LocalDate.of(1972, 7, 18)))

        assertEquals("Date of birth: 18 July 1972", rows.toLetterText(messageSource))
    }

    @Test
    fun `toLetterText resolves values that are message keys`() {
        val rows = listOf(SummaryListRowViewModel("heading.answer", true))

        assertEquals("Answer: Yes", rows.toLetterText(messageSource))
    }

    @Test
    fun `toLetterText throws for unsupported values`() {
        // Arrange
        val rows = listOf(SummaryListRowViewModel("heading.answer", UnsupportedValue()))

        // Act, Assert
        assertThrows<IllegalArgumentException> { rows.toLetterText(messageSource) }
    }

    @Test
    fun `toLetterText throws for null values`() {
        // Arrange
        val rows = listOf(SummaryListRowViewModel("heading.answer", null))

        // Act, Assert
        assertThrows<IllegalArgumentException> { rows.toLetterText(messageSource) }
    }

    private class UnsupportedValue
}
