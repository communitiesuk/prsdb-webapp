package uk.gov.communities.prsdb.webapp.models.dataModels

import uk.gov.communities.prsdb.webapp.constants.enums.CertificateType
import java.time.LocalDate

data class ElectricalSafetyDetailsDataModel(
    val certType: CertificateType?,
    val eicrExpiryDate: LocalDate?,
    val eicIssueDate: LocalDate?,
    val uploadIds: List<Long>,
)
