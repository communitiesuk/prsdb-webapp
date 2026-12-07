package uk.gov.communities.prsdb.webapp.database.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import uk.gov.communities.prsdb.webapp.constants.enums.PageViewRecordType
import uk.gov.communities.prsdb.webapp.constants.enums.PageViewerRole

@Entity
class PageViewAudit() : AuditableEntity() {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    @Column(nullable = false)
    lateinit var recordType: PageViewRecordType
        private set

    @Column(nullable = false)
    var recordId: Long = 0
        private set

    @Column(nullable = false)
    lateinit var viewerRole: PageViewerRole
        private set

    var viewerSubjectIdentifier: String? = null
        private set

    var lettingAgentAccessId: Long? = null
        private set

    constructor(
        recordType: PageViewRecordType,
        recordId: Long,
        viewerRole: PageViewerRole,
        viewerSubjectIdentifier: String? = null,
        lettingAgentAccessId: Long? = null,
    ) : this() {
        this.recordType = recordType
        this.recordId = recordId
        this.viewerRole = viewerRole
        this.viewerSubjectIdentifier = viewerSubjectIdentifier
        this.lettingAgentAccessId = lettingAgentAccessId
    }
}
