package uk.gov.communities.prsdb.webapp.local.services

import kotlinx.datetime.Clock
import org.springframework.context.annotation.Primary
import org.springframework.context.annotation.Profile
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.database.repository.FileUploadRepository
import uk.gov.communities.prsdb.webapp.models.dataModels.UploadedFileLocator
import uk.gov.communities.prsdb.webapp.services.FileUploader
import java.io.File
import java.io.InputStream
import java.time.Instant

@PrsdbWebService
@Primary
@Profile("local")
class LocalFileUploader(
    private val uploadRepository: FileUploadRepository,
    private val localVirusScanSimulator: LocalVirusScanSimulator,
) : FileUploader {
    private val forbiddenFilenameCharacters = listOf(':', '<', '>', '"', '?', '*', '&', '\\', ',')

    // TODO PDJB-2537: Remove this, and the helpers and scan simulator it uses, when the PRESIGNED_POST_UPLOADS flag is removed
    override fun uploadFile(
        objectKey: String,
        inputStream: InputStream,
        fileName: String?,
    ): UploadedFileLocator? {
        val cleanObjectKey =
            objectKey
                .map { char -> if (char in forbiddenFilenameCharacters) "" else char }
                .joinToString("")

        makeAllDirectories(cleanObjectKey)

        val destinationRoute = ".local-uploads/$cleanObjectKey"
        val destinationFile = File(destinationRoute)
        destinationFile.outputStream().use { outputStream ->
            inputStream.use { inputStream ->
                inputStream.copyTo(outputStream)
            }
        }

        val locator =
            UploadedFileLocator(
                objectKey = objectKey,
                eTag = objectKey,
                versionId = Clock.System.now().toString(),
            )
        localVirusScanSimulator.simulateScan(locator, fileName)
        return locator
    }

    // Object keys can be longer than the e_tag and version_id columns, so the file's last modified time stands in for both
    override fun getUploadedFileOrNull(objectKey: String): UploadedFileLocator? {
        val file = File(".local-uploads/$objectKey")
        if (!file.isFile) return null

        val version = Instant.ofEpochMilli(file.lastModified()).toString()
        return UploadedFileLocator(objectKey = objectKey, eTag = version, versionId = version)
    }

    private fun makeAllDirectories(cleanObjectKey: String) {
        val directories = cleanObjectKey.split('/').dropLast(1)
        File(".local-uploads").mkdir()
        directories.fold(".local-uploads") { a, b ->
            File("$a/$b").mkdir()
            "$a/$b"
        }
    }
}
