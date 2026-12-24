package uk.gov.communities.prsdb.webapp.models.viewModels.letterModels

import org.springframework.context.MessageSource
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryListRowViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

const val LETTER_CONTACT_DETAILS =
    "Phone: 0303 444 7000\n" +
        "Monday to Friday, 9am to 6pm (except public holidays)\n\n" +
        "Email: registerrentalproperty@communities.gov.uk"

const val LETTER_FOOTER =
    "Thank you,\n" +
        "Ministry of Housing, Communities and Local Government"

// Renders rows as plain text for a Notify letter, matching how fragments/summaryRow.html displays them
fun List<SummaryListRowViewModel>.toLetterText(messageSource: MessageSource): String =
    joinToString("\n") { row ->
        val heading =
            messageSource.getMessage(row.fieldHeading, row.optionalFieldHeadingParam?.let { arrayOf(it) }, Locale.getDefault())
        when (val value = row.getConvertedFieldValue()) {
            is List<*> -> (listOf("$heading:") + value.map { it.convertFieldValueToLetterValue(messageSource) }).joinToString("\n")
            else -> "$heading: ${value.convertFieldValueToLetterValue(messageSource)}"
        }
    }

private val DATE_FORMATTER = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK)

private fun Any?.convertFieldValueToLetterValue(messageSource: MessageSource): String =
    when (this) {
        is String -> messageSource.getMessage(this, null, null, Locale.getDefault()) ?: this
        is LocalDate -> format(DATE_FORMATTER)
        else -> throw IllegalArgumentException("Unsupported summary row value for a letter: ${this?.let { it::class.qualifiedName }}")
    }
