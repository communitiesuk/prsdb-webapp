package uk.gov.communities.prsdb.webapp.models.viewModels.emailModels

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class LandlordRegistrationConfirmationEmail(
    val landlordName: String,
    val lrn: String,
    val prsdURL: String,
    val scheduledDeactivationDate: LocalDate,
) : EmailTemplateModel {
    override val template = EmailTemplate.LANDLORD_REGISTRATION_CONFIRMATION_EMAIL

    override fun toHashMap(): HashMap<String, String> =
        hashMapOf(
            "PRSD URL" to prsdURL,
            "LRN" to lrn,
            "landlord name" to landlordName,
            "deactivation date" to scheduledDeactivationDate.format(DATE_FORMATTER),
            "footer" to GET_HELP_EMAIL_FOOTER,
        )

    companion object {
        private val DATE_FORMATTER = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK)
    }
}
