package uk.gov.communities.prsdb.webapp.models.viewModels.emailModels

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

data class OrganisationalLandlordRegistrationConfirmationEmail(
    val registrantName: String,
    val organisationName: String,
    val lrn: String,
    val prsdURL: String,
    val scheduledDeactivationDate: LocalDate,
) : EmailTemplateModel {
    private val registrantNameKey = "registrant name"
    private val organisationNameKey = "organisation name"
    private val lrnKey = "LRN"
    private val prsdURLKey = "PRSD URL"
    private val scheduledDeactivationDateKey = "deactivation date"
    private val footerKey = "footer"

    override val template = EmailTemplate.ORGANISATIONAL_LANDLORD_REGISTRATION_CONFIRMATION_EMAIL

    override fun toHashMap(): HashMap<String, String> =
        hashMapOf(
            registrantNameKey to registrantName,
            organisationNameKey to organisationName,
            lrnKey to lrn,
            prsdURLKey to prsdURL,
            scheduledDeactivationDateKey to scheduledDeactivationDate.format(DATE_FORMATTER),
            footerKey to GET_HELP_EMAIL_FOOTER,
        )

    companion object {
        private val DATE_FORMATTER = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK)
    }
}
