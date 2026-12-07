package uk.gov.communities.prsdb.webapp.testHelpers.mockObjects

import uk.gov.communities.prsdb.webapp.constants.enums.SystemOperatorRole
import uk.gov.communities.prsdb.webapp.database.entity.PrsdbUser
import uk.gov.communities.prsdb.webapp.database.entity.SystemOperator

class MockSystemOperatorData {
    companion object {
        const val DEFAULT_SYSTEM_OPERATOR_ID = 123.toLong()

        fun createSystemOperator(
            baseUser: PrsdbUser = MockPrsdbUserData.createPrsdbUser(),
            id: Long = DEFAULT_SYSTEM_OPERATOR_ID,
            role: SystemOperatorRole = SystemOperatorRole.STANDARD,
        ): SystemOperator = SystemOperator(id, baseUser, role)
    }
}
