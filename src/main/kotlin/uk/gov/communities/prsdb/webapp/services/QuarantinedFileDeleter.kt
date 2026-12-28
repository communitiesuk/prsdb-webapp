package uk.gov.communities.prsdb.webapp.services

interface QuarantinedFileDeleter {
    fun deleteFile(objectKey: String): Boolean
}
