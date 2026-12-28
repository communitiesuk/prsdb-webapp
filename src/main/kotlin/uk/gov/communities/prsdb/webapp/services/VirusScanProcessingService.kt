package uk.gov.communities.prsdb.webapp.services

import jakarta.transaction.Transactional
import org.springframework.beans.factory.annotation.Value
import uk.gov.communities.prsdb.webapp.annotations.taskAnnotations.PrsdbScanProcessingService
import uk.gov.communities.prsdb.webapp.constants.enums.FileUploadStatus
import uk.gov.communities.prsdb.webapp.database.entity.VirusScanCallback
import uk.gov.communities.prsdb.webapp.database.entity.VirusScanCallback.Companion.extractFileUpload
import uk.gov.communities.prsdb.webapp.database.repository.FileUploadRepository
import uk.gov.communities.prsdb.webapp.database.repository.VirusScanCallbackRepository
import uk.gov.communities.prsdb.webapp.exceptions.PersistentScanResultProcessingException
import uk.gov.communities.prsdb.webapp.exceptions.PrsdbWebException
import uk.gov.communities.prsdb.webapp.exceptions.UploadNotCompletedException
import uk.gov.communities.prsdb.webapp.models.dataModels.ScanResult
import uk.gov.communities.prsdb.webapp.models.dataModels.UploadedFileLocator
import java.time.Duration
import java.time.Instant

@PrsdbScanProcessingService
class VirusScanProcessingService(
    private val dequarantiner: UploadDequarantiner,
    private val virusCallbackHandler: VirusNotificationEmailHandler,
    private val virusScanCallbackRepository: VirusScanCallbackRepository,
    private val fileUploadRepository: FileUploadRepository,
    private val quarantinedFileDeleter: QuarantinedFileDeleter,
    @Value("\${scan-result-queue.upload-completion-grace-period-seconds}") uploadCompletionGracePeriodSeconds: Long,
) {
    private val uploadCompletionGracePeriod = Duration.ofSeconds(uploadCompletionGracePeriodSeconds)

    @Transactional
    fun processScan(
        locator: UploadedFileLocator,
        scanResultStatus: ScanResult,
        queuedAt: Instant,
    ) {
        val callbackDetails = getCallbackDetails(locator)

        if (callbackDetails.isNotEmpty()) {
            processCertificateScanResult(callbackDetails, scanResultStatus)
        } else {
            processScanWithoutCallbacks(locator, queuedAt)
        }
    }

    private fun processCertificateScanResult(
        callbackDetails: List<VirusScanCallback>,
        scanResultStatus: ScanResult,
    ) {
        val fileUpload = callbackDetails.extractFileUpload()

        if (fileUpload.status == FileUploadStatus.DELETED) {
            dequarantiner.deleteQuarantinedFile(fileUpload)
            callbackDetails.forEach { virusScanCallbackRepository.delete(it) }
            return
        }

        when (scanResultStatus) {
            ScanResult.NoThreats -> {
                if (!dequarantiner.dequarantineFile(fileUpload)) {
                    throw PrsdbWebException("Failed to dequarantine file: ${fileUpload.objectKey}")
                }
            }

            ScanResult.Threats,
            ScanResult.Unsupported,
            ScanResult.Failed,
            -> {
                callbackDetails.forEach { callback ->
                    virusCallbackHandler.handleCallback(callback)
                }
                if (!dequarantiner.deleteQuarantinedFile(fileUpload)) {
                    throw PrsdbWebException("Failed to delete unsafe file: ${fileUpload.objectKey}")
                }
            }

            ScanResult.AccessDenied -> {
                throw PersistentScanResultProcessingException(
                    "GuardDuty does not have access to scan ${fileUpload.objectKey}",
                )
            }
        }
        callbackDetails.forEach { virusScanCallbackRepository.delete(it) }
    }

    private fun processScanWithoutCallbacks(
        locator: UploadedFileLocator,
        queuedAt: Instant,
    ) {
        val fileUpload = fileUploadRepository.findByObjectKeyAndVersionId(locator.objectKey, locator.versionId)

        when {
            fileUpload == null -> deleteIfNotCompletedInTime(locator, queuedAt)

            fileUpload.status != FileUploadStatus.QUARANTINED -> {
                println(
                    "File upload ${fileUpload.objectKey} is already ${fileUpload.status}, " +
                        "so its scan result has already been processed.",
                )
            }

            dequarantiner.deleteQuarantinedFile(fileUpload) -> {
                println("Deleted orphaned file: ${fileUpload.objectKey}")
            }

            else -> {
                throw PrsdbWebException("Failed to delete orphaned file: ${fileUpload.objectKey}")
            }
        }
    }

    // Presigned POST uploads are only saved when the browser returns from S3, which can be after the scan
    private fun deleteIfNotCompletedInTime(
        locator: UploadedFileLocator,
        queuedAt: Instant,
    ) {
        if (Instant.now().isBefore(queuedAt.plus(uploadCompletionGracePeriod))) {
            throw UploadNotCompletedException(
                "No file upload found yet for object key: ${locator.objectKey} and version ID: ${locator.versionId}",
            )
        }
        if (!quarantinedFileDeleter.deleteFile(locator.objectKey)) {
            throw PrsdbWebException("Failed to delete upload that wasn't completed: ${locator.objectKey}")
        }
        println("Deleted upload that wasn't completed: ${locator.objectKey}")
    }

    private fun getCallbackDetails(certificateFileLocator: UploadedFileLocator): List<VirusScanCallback> {
        val callbacks =
            virusScanCallbackRepository.findAllByFileUpload_ObjectKeyAndFileUpload_VersionId(
                objectKey = certificateFileLocator.objectKey,
                versionId = certificateFileLocator.versionId,
            )
        callbacks.forEach { callback ->
            val fileETag = callback.fileUpload.eTag
            if (fileETag != certificateFileLocator.eTag) {
                throw PersistentScanResultProcessingException(
                    "ETag mismatch for object key: ${certificateFileLocator.objectKey}. " +
                        "Expected: $fileETag, Received: ${certificateFileLocator.eTag}",
                )
            }
        }
        return callbacks
    }
}
