package uk.gov.communities.prsdb.webapp.database.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import org.hibernate.envers.Audited
import uk.gov.communities.prsdb.webapp.constants.enums.FileUploadStatus

@Entity
@Table(uniqueConstraints = [UniqueConstraint(name = "uc_fileupload_s3_object", columnNames = ["objectKey", "eTag", "versionId"])])
@Audited
class FileUpload() : ModifiableAuditableEntity() {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    @Column(nullable = false)
    lateinit var status: FileUploadStatus

    @Column(nullable = false, length = 1024)
    lateinit var objectKey: String
        private set

    @Column(nullable = false)
    lateinit var eTag: String

    var versionId: String? = null

    @Column(nullable = false)
    lateinit var extension: String
        private set

    var fileName: String? = null

    constructor(
        status: FileUploadStatus,
        objectKey: String,
        extension: String,
        eTag: String,
        versionId: String?,
        fileName: String? = null,
    ) : this() {
        this.status = status
        this.objectKey = objectKey
        this.eTag = eTag
        this.versionId = versionId
        this.extension = extension
        this.fileName = fileName
    }
}
