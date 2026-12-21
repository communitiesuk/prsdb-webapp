package uk.gov.communities.prsdb.webapp.local.api.controllers

import jakarta.servlet.http.HttpServletRequest
import org.apache.commons.fileupload2.jakarta.servlet6.JakartaServletFileUpload
import org.springframework.context.annotation.Profile
import org.springframework.http.HttpHeaders
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.util.UriComponentsBuilder
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbRestController
import uk.gov.communities.prsdb.webapp.local.services.LocalFileUploader
import uk.gov.communities.prsdb.webapp.local.services.LocalVirusScanSimulator
import uk.gov.communities.prsdb.webapp.services.S3PostPolicySigner
import uk.gov.communities.prsdb.webapp.services.UploadedObjectKeyParameterService
import java.io.File

// Stands in for browser uploads to the S3 quarantine bucket. Unlike S3, it doesn't check the signed upload policy.
@Profile("local")
@PrsdbRestController
@RequestMapping("/local/s3")
class MockS3Controller(
    private val localFileUploader: LocalFileUploader,
    private val localVirusScanSimulator: LocalVirusScanSimulator,
) {
    @PostMapping("/{bucket}")
    fun postObject(request: HttpServletRequest): ResponseEntity<Unit> {
        val fields = mutableMapOf<String, String>()
        val upload = JakartaServletFileUpload()
        val items = upload.getItemIterator(request)
        while (items.hasNext()) {
            val item = items.next()
            if (item.isFormField) {
                fields[item.fieldName] = item.inputStream.use { String(it.readAllBytes()) }
                continue
            }

            // FileItemInput.getName() rejects names that aren't valid paths on this OS, but S3 accepts them
            val fileName = upload.getFileName(item.headers).orEmpty()
            val key = fields.getValue(S3PostPolicySigner.KEY_FIELD).replace(S3PostPolicySigner.FILENAME_VARIABLE, toLocalFileName(fileName))
            if (!isInUploadDirectory(key)) return ResponseEntity.badRequest().build()
            if (fileName.isNotEmpty()) {
                val file = File(UPLOAD_DIRECTORY, key)
                file.parentFile.mkdirs()
                item.inputStream.use { input -> file.outputStream().use { input.copyTo(it) } }
                // The scan result has to describe the same version of the file that the webapp will find
                localFileUploader.getUploadedFileOrNull(key)?.let { localVirusScanSimulator.simulateScan(it, fileName) }
            }

            val location =
                UriComponentsBuilder
                    .fromUriString(fields.getValue(S3PostPolicySigner.SUCCESS_ACTION_REDIRECT_FIELD))
                    .queryParam(UploadedObjectKeyParameterService.PARAMETER_NAME, key)
                    .encode()
                    .build()
                    .toUriString()
            return ResponseEntity.status(HttpStatus.SEE_OTHER).header(HttpHeaders.LOCATION, location).build()
        }
        return ResponseEntity.badRequest().build()
    }

    // Keys become local file paths and download URLs, so characters that are unsafe in either are replaced
    private fun toLocalFileName(fileName: String) = fileName.replace(Regex("""[\\/:*?"<>|&,#%]"""), "_")

    // Other sites can post to this endpoint, so it mustn't write outside the local upload directory
    private fun isInUploadDirectory(key: String) =
        File(UPLOAD_DIRECTORY, key).canonicalPath.startsWith(File(UPLOAD_DIRECTORY).canonicalPath + File.separator)

    companion object {
        private const val UPLOAD_DIRECTORY = ".local-uploads"
    }
}
