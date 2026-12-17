package uk.gov.communities.prsdb.webapp.models.viewModels.letterModels

import org.springframework.context.MessageSource
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebComponent
import uk.gov.communities.prsdb.webapp.constants.ADS_USER_SENTINEL_EMAIL_ADDRESS
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryCardViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryListRowViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.UploadedFileUrl
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

// Renders summary rows and cards as plain text for Notify letters, which can't show summary lists
@PrsdbWebComponent
class SummaryLetterTextRenderer(
    private val messageSource: MessageSource,
) {
    fun renderRows(rows: List<SummaryListRowViewModel>): String =
        rows.filterNot { isUploadedFileRow(it) }.joinToString("\n") { renderRow(it) }

    fun renderCards(cards: List<SummaryCardViewModel>): String =
        cards.joinToString("\n\n") { card ->
            listOfNotNull(
                resolve(card.title, card.cardNumber),
                renderRows(card.summaryList).ifEmpty { null },
                card.bodyTextKey?.let { resolve(it) },
            ).joinToString("\n")
        }

    fun renderText(key: String): String = resolve(key)

    fun joinGroups(vararg groups: String): String = groups.filter { it.isNotBlank() }.joinToString("\n\n")

    private fun renderRow(row: SummaryListRowViewModel): String {
        val label = resolve(row.fieldHeading, row.optionalFieldHeadingParam)
        val values =
            when (val value = row.getConvertedFieldValue()) {
                null -> return label
                is List<*> -> value.ifEmpty { return label }
                else -> listOf(value)
            }
        // A question reads better followed directly by its answer
        val separator = if (label.endsWith("?")) " " else ": "
        return label + separator + values.joinToString("\n") { renderValue(it, row.optionalFieldValueParam) }
    }

    private fun renderValue(
        value: Any?,
        param: Any?,
    ): String =
        when (value) {
            null -> ""
            // The check your answers page shows the sentinel when an ADS user chooses to use their account email
            ADS_USER_SENTINEL_EMAIL_ADDRESS -> resolve("commonText.notProvided")
            is LocalDate -> value.format(DATE_FORMATTER)
            is String -> resolve(value, param)
            else -> value.toString()
        }

    private fun isUploadedFileRow(row: SummaryListRowViewModel): Boolean {
        val value = row.fieldValue
        return value is UploadedFileUrl || (value is List<*> && value.any { it is UploadedFileUrl })
    }

    // Text that isn't a message key, such as a name or an address line, is shown as it is
    private fun resolve(
        text: String,
        vararg args: Any?,
    ): String {
        val messageArgs = args.filterNotNull().toTypedArray().takeIf { it.isNotEmpty() }
        return messageSource.getMessage(text, messageArgs, null, Locale.getDefault())?.replace(HTML_TAG_REGEX, "") ?: text
    }

    companion object {
        private val DATE_FORMATTER = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK)
        private val HTML_TAG_REGEX = Regex("<[^>]*>")
    }
}
