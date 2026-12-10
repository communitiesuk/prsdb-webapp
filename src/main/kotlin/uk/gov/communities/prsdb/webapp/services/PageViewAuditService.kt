package uk.gov.communities.prsdb.webapp.services

import jakarta.transaction.Transactional
import org.springframework.security.core.context.SecurityContextHolder
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.constants.enums.PageViewRecordType
import uk.gov.communities.prsdb.webapp.constants.enums.PageViewerRole
import uk.gov.communities.prsdb.webapp.database.entity.PageViewAudit
import uk.gov.communities.prsdb.webapp.database.repository.PageViewAuditRepository

@PrsdbWebService
class PageViewAuditService(
    private val pageViewAuditRepository: PageViewAuditRepository,
    private val actingAsLandlordSessionService: ActingAsLandlordSessionService,
) {
    @Transactional
    fun recordLandlordView(
        recordType: PageViewRecordType,
        recordId: Long,
    ) {
        val actingSystemOperatorId = actingAsLandlordSessionService.getActingSystemOperatorId()
        if (actingSystemOperatorId != null) {
            saveUserView(recordType, recordId, PageViewerRole.SYSTEM_OPERATOR_ACTING_AS_LANDLORD, actingSystemOperatorId)
        } else {
            saveUserView(recordType, recordId, PageViewerRole.LANDLORD, currentUserId())
        }
    }

    @Transactional
    fun recordLocalCouncilUserView(
        recordType: PageViewRecordType,
        recordId: Long,
    ) {
        saveUserView(recordType, recordId, PageViewerRole.LOCAL_COUNCIL_USER, currentUserId())
    }

    @Transactional
    fun recordSystemOperatorView(
        recordType: PageViewRecordType,
        recordId: Long,
    ) {
        saveUserView(recordType, recordId, PageViewerRole.SYSTEM_OPERATOR, currentUserId())
    }

    @Transactional
    fun recordLettingAgentView(
        propertyOwnershipId: Long,
        lettingAgentAccessId: Long,
    ) {
        pageViewAuditRepository.save(
            PageViewAudit(
                recordType = PageViewRecordType.PROPERTY,
                recordId = propertyOwnershipId,
                viewerRole = PageViewerRole.LETTING_AGENT,
                lettingAgentAccessId = lettingAgentAccessId,
            ),
        )
    }

    private fun saveUserView(
        recordType: PageViewRecordType,
        recordId: Long,
        viewerRole: PageViewerRole,
        viewerSubjectIdentifier: String,
    ) {
        pageViewAuditRepository.save(
            PageViewAudit(
                recordType = recordType,
                recordId = recordId,
                viewerRole = viewerRole,
                viewerSubjectIdentifier = viewerSubjectIdentifier,
            ),
        )
    }

    private fun currentUserId(): String = SecurityContextHolder.getContext().authentication!!.name
}
