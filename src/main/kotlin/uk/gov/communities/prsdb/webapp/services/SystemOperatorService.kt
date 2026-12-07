package uk.gov.communities.prsdb.webapp.services

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.database.entity.SystemOperator
import uk.gov.communities.prsdb.webapp.database.repository.SystemOperatorRepository

@PrsdbWebService
class SystemOperatorService(
    private val systemOperatorRepository: SystemOperatorRepository,
) {
    fun findSystemOperator(userId: String): SystemOperator? = systemOperatorRepository.findByBaseUser_Id(userId)

    fun isSystemOperator(userId: String): Boolean = findSystemOperator(userId) != null
}
