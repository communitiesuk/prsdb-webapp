package uk.gov.communities.prsdb.webapp.services

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.constants.EIC_VALIDITY_YEARS
import uk.gov.communities.prsdb.webapp.database.entity.PropertyCompliance
import java.time.LocalDate

@PrsdbWebService
class EicDateService {
    fun issueDateFrom(propertyCompliance: PropertyCompliance): LocalDate? = propertyCompliance.eicIssueDate

    fun expiryDateFrom(propertyCompliance: PropertyCompliance): LocalDate? =
        propertyCompliance.eicIssueDate?.plusYears(EIC_VALIDITY_YEARS.toLong())

    fun applyIssueDate(
        propertyCompliance: PropertyCompliance,
        issueDate: LocalDate?,
    ) {
        propertyCompliance.eicIssueDate = issueDate
    }

    fun applyExpiryDate(
        propertyCompliance: PropertyCompliance,
        expiryDate: LocalDate?,
    ) {
        propertyCompliance.eicIssueDate = expiryDate?.minusYears(EIC_VALIDITY_YEARS.toLong())
    }
}
