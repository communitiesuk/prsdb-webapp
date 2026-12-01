package uk.gov.communities.prsdb.webapp.services

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.database.repository.SystemOperatorRepository

@PrsdbWebService
class SystemOperatorService(
    private val systemOperatorRepository: SystemOperatorRepository,
) {
    fun isSystemOperator(userId: String): Boolean = systemOperatorRepository.findByBaseUser_Id(userId) != null
}
