package uk.gov.communities.prsdb.webapp.helpers

import uk.gov.communities.prsdb.webapp.constants.EIC_VALIDITY_YEARS
import uk.gov.communities.prsdb.webapp.constants.GAS_SAFETY_CERT_VALIDITY_MONTHS
import java.time.LocalDate

class CertificateExpiryHelper {
    companion object {
        // GAS_SAFETY_CERT_VALIDITY_MONTHS after the issue date. Valid up to and including the date
        fun getGasExpiryDate(issueDate: LocalDate): LocalDate = issueDate.plusMonths(GAS_SAFETY_CERT_VALIDITY_MONTHS.toLong())

        // Valid up to and including the expiry date
        fun isGasIssueDateExpired(
            issueDate: LocalDate,
            currentDate: LocalDate = LocalDate.now(DateTimeHelper.UK_ZONE),
        ): Boolean = currentDate > getGasExpiryDate(issueDate)

        // EIC_VALIDITY_YEARS after the issue date. Valid up to and including the date
        fun getEicExpiryDate(issueDate: LocalDate): LocalDate = issueDate.plusYears(EIC_VALIDITY_YEARS.toLong())

        fun isEicIssueDateExpired(
            issueDate: LocalDate,
            currentDate: LocalDate = LocalDate.now(DateTimeHelper.UK_ZONE),
        ): Boolean = isEicExpiryDateExpired(getEicExpiryDate(issueDate), currentDate)

        // Valid up to and including the expiry date
        fun isEicExpiryDateExpired(
            expiryDate: LocalDate,
            currentDate: LocalDate = LocalDate.now(DateTimeHelper.UK_ZONE),
        ): Boolean = currentDate > expiryDate

        // Valid up to and including the expiry date
        fun isEicrExpiryDateExpired(
            expiryDate: LocalDate,
            currentDate: LocalDate = LocalDate.now(DateTimeHelper.UK_ZONE),
        ): Boolean = currentDate > expiryDate

        // Valid up to and including the expiry date
        fun isEpcExpiryDateExpired(
            expiryDate: LocalDate,
            currentDate: LocalDate = LocalDate.now(DateTimeHelper.UK_ZONE),
        ): Boolean = currentDate > expiryDate
    }
}
