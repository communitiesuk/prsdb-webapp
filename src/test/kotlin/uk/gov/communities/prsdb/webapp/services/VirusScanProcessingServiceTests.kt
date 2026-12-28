package uk.gov.communities.prsdb.webapp.services

import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.constants.enums.FileUploadStatus
import uk.gov.communities.prsdb.webapp.database.entity.FileUpload
import uk.gov.communities.prsdb.webapp.database.entity.VirusScanCallback
import uk.gov.communities.prsdb.webapp.database.repository.FileUploadRepository
import uk.gov.communities.prsdb.webapp.database.repository.VirusScanCallbackRepository
import uk.gov.communities.prsdb.webapp.exceptions.PersistentScanResultProcessingException
import uk.gov.communities.prsdb.webapp.exceptions.PrsdbWebException
import uk.gov.communities.prsdb.webapp.exceptions.UploadNotCompletedException
import uk.gov.communities.prsdb.webapp.models.dataModels.ScanResult
import uk.gov.communities.prsdb.webapp.models.dataModels.UploadedFileLocator
import java.time.Duration
import java.time.Instant

@ExtendWith(MockitoExtension::class)
class VirusScanProcessingServiceTests {
    @Mock
    private lateinit var dequarantiner: UploadDequarantiner

    @Mock
    private lateinit var virusScanCallbackRepository: VirusScanCallbackRepository

    @Mock
    private lateinit var fileUploadRepository: FileUploadRepository

    @Mock
    private lateinit var virusNotificationEmailHandler: VirusNotificationEmailHandler

    @Mock
    private lateinit var quarantinedFileDeleter: QuarantinedFileDeleter

    private lateinit var virusScanProcessingService: VirusScanProcessingService

    @BeforeEach
    fun setUp() {
        virusScanProcessingService =
            VirusScanProcessingService(
                dequarantiner,
                virusNotificationEmailHandler,
                virusScanCallbackRepository,
                fileUploadRepository,
                quarantinedFileDeleter,
                UPLOAD_COMPLETION_GRACE_PERIOD.seconds,
            )
    }

    @Test
    fun `when no threats are found, processScan calls the dequarantiner`() {
        // Arrange
        val fileUpload =
            FileUpload(
                FileUploadStatus.QUARANTINED,
                "s3Key",
                "txt",
                "eTag",
                "versionId",
            )
        val locator = UploadedFileLocator(fileUpload.objectKey, fileUpload.eTag, fileUpload.versionId)
        val scanResultStatus = ScanResult.NoThreats

        whenever(dequarantiner.dequarantineFile(any())).thenReturn(true)
        whenever(virusScanCallbackRepository.findAllByFileUpload_ObjectKeyAndFileUpload_VersionId(any(), any()))
            .thenReturn(listOf(VirusScanCallback(fileUpload, "")))

        // Act
        virusScanProcessingService.processScan(locator, scanResultStatus, Instant.now())

        // Assert
        verify(dequarantiner).dequarantineFile(fileUpload)
    }

    @Test
    fun `if the dequarantiner fails the processScan throws an exception`() {
        // Arrange
        val fileUpload =
            FileUpload(
                FileUploadStatus.QUARANTINED,
                "s3Key",
                "txt",
                "eTag",
                "versionId",
            )
        val locator = UploadedFileLocator(fileUpload.objectKey, fileUpload.eTag, fileUpload.versionId)
        val scanResultStatus = ScanResult.NoThreats

        whenever(dequarantiner.dequarantineFile(any())).thenReturn(false)
        whenever(virusScanCallbackRepository.findAllByFileUpload_ObjectKeyAndFileUpload_VersionId(any(), any()))
            .thenReturn(listOf(VirusScanCallback(fileUpload, "")))

        // Act & Assert
        assertThrows<PrsdbWebException> { virusScanProcessingService.processScan(locator, scanResultStatus, Instant.now()) }
    }

    @EnumSource(ScanResult::class)
    @ParameterizedTest
    fun `processScan deletes the file for each scan result other than NoThreats`(scanResultStatus: ScanResult) {
        // Ignore NoThreats and AccessDenied cases since they are tested separately
        if (scanResultStatus == ScanResult.NoThreats || scanResultStatus == ScanResult.AccessDenied) {
            return
        }
        // Arrange
        val fileUpload =
            FileUpload(
                FileUploadStatus.QUARANTINED,
                "s3Key",
                "txt",
                "eTag",
                "versionId",
            )
        val locator = UploadedFileLocator(fileUpload.objectKey, fileUpload.eTag, fileUpload.versionId)
        whenever(virusScanCallbackRepository.findAllByFileUpload_ObjectKeyAndFileUpload_VersionId(any(), any()))
            .thenReturn(listOf(VirusScanCallback(fileUpload, "")))

        whenever(dequarantiner.deleteQuarantinedFile(any())).thenReturn(true)

        // Act
        virusScanProcessingService.processScan(locator, scanResultStatus, Instant.now())

        // Assert
        verify(dequarantiner).deleteQuarantinedFile(fileUpload)
    }

    @Test
    fun `processScan throws an exception for AccessDenied scan result`() {
        // Arrange
        val fileUpload =
            FileUpload(
                FileUploadStatus.QUARANTINED,
                "s3Key",
                "txt",
                "eTag",
                "versionId",
            )
        val locator = UploadedFileLocator(fileUpload.objectKey, fileUpload.eTag, fileUpload.versionId)
        whenever(virusScanCallbackRepository.findAllByFileUpload_ObjectKeyAndFileUpload_VersionId(any(), any()))
            .thenReturn(listOf(VirusScanCallback(fileUpload, "")))

        // Act & Assert
        assertThrows<PersistentScanResultProcessingException> {
            virusScanProcessingService.processScan(locator, ScanResult.AccessDenied, Instant.now())
        }
    }

    @Test
    fun `processScan throws an exception when the scanned eTag does not match the file upload`() {
        // Arrange
        val fileUpload = FileUpload(FileUploadStatus.QUARANTINED, "s3Key", "txt", "eTag", "versionId")
        val locator = UploadedFileLocator(fileUpload.objectKey, "other-e-tag", fileUpload.versionId)
        whenever(virusScanCallbackRepository.findAllByFileUpload_ObjectKeyAndFileUpload_VersionId(any(), any()))
            .thenReturn(listOf(VirusScanCallback(fileUpload, "")))

        // Act & Assert
        assertThrows<PersistentScanResultProcessingException> {
            virusScanProcessingService.processScan(locator, ScanResult.NoThreats, Instant.now())
        }
        verify(dequarantiner, never()).dequarantineFile(any())
    }

    @Test
    fun `processScan cleans up quarantine file and callbacks for already deleted file`() {
        // Arrange
        val fileUpload =
            FileUpload(
                FileUploadStatus.DELETED,
                "s3Key",
                "txt",
                "eTag",
                "versionId",
            )
        val locator = UploadedFileLocator(fileUpload.objectKey, fileUpload.eTag, fileUpload.versionId)
        val callback = VirusScanCallback(fileUpload, "")

        whenever(virusScanCallbackRepository.findAllByFileUpload_ObjectKeyAndFileUpload_VersionId(any(), any()))
            .thenReturn(listOf(callback))
        whenever(dequarantiner.deleteQuarantinedFile(any())).thenReturn(true)

        // Act
        virusScanProcessingService.processScan(locator, ScanResult.NoThreats, Instant.now())

        // Assert
        verify(dequarantiner).deleteQuarantinedFile(fileUpload)
        verify(dequarantiner, never()).dequarantineFile(any())
        verify(virusScanCallbackRepository).delete(callback)
    }

    @Test
    fun `processScan deletes an orphaned quarantined file without throwing`() {
        // Arrange
        val fileUpload = FileUpload(FileUploadStatus.QUARANTINED, "s3Key", "txt", "eTag", "versionId")
        val locator = UploadedFileLocator(fileUpload.objectKey, fileUpload.eTag, fileUpload.versionId)
        whenever(fileUploadRepository.findByObjectKeyAndVersionId(locator.objectKey, locator.versionId)).thenReturn(fileUpload)
        whenever(dequarantiner.deleteQuarantinedFile(fileUpload)).thenReturn(true)

        // Act & Assert
        assertDoesNotThrow { virusScanProcessingService.processScan(locator, ScanResult.NoThreats, Instant.now()) }
        verify(dequarantiner).deleteQuarantinedFile(fileUpload)
    }

    @Test
    fun `processScan throws when an orphaned quarantined file cannot be deleted`() {
        // Arrange
        val fileUpload = FileUpload(FileUploadStatus.QUARANTINED, "s3Key", "txt", "eTag", "versionId")
        val locator = UploadedFileLocator(fileUpload.objectKey, fileUpload.eTag, fileUpload.versionId)
        whenever(fileUploadRepository.findByObjectKeyAndVersionId(locator.objectKey, locator.versionId)).thenReturn(fileUpload)
        whenever(dequarantiner.deleteQuarantinedFile(fileUpload)).thenReturn(false)

        // Act & Assert
        assertThrows<PrsdbWebException> { virusScanProcessingService.processScan(locator, ScanResult.NoThreats, Instant.now()) }
    }

    @ParameterizedTest
    @EnumSource(value = FileUploadStatus::class, names = ["QUARANTINED"], mode = EnumSource.Mode.EXCLUDE)
    fun `processScan ignores a repeated scan result for a file upload that is no longer quarantined`(status: FileUploadStatus) {
        // Arrange
        val fileUpload = FileUpload(status, "s3Key", "txt", "eTag", "versionId")
        val locator = UploadedFileLocator(fileUpload.objectKey, fileUpload.eTag, fileUpload.versionId)
        whenever(fileUploadRepository.findByObjectKeyAndVersionId(locator.objectKey, locator.versionId)).thenReturn(fileUpload)

        // Act & Assert
        assertDoesNotThrow { virusScanProcessingService.processScan(locator, ScanResult.NoThreats, Instant.now()) }
        verify(dequarantiner, never()).deleteQuarantinedFile(any())
    }

    @Test
    fun `processScan retries a scan result with no file upload while the upload could still be completed`() {
        // Arrange
        val locator = UploadedFileLocator("s3Key", "eTag", "versionId")

        // Act & Assert
        assertThrows<UploadNotCompletedException> {
            virusScanProcessingService.processScan(
                locator,
                ScanResult.NoThreats,
                Instant.now().minus(UPLOAD_COMPLETION_GRACE_PERIOD).plus(Duration.ofMinutes(1)),
            )
        }
        verify(quarantinedFileDeleter, never()).deleteFile(any())
    }

    @Test
    fun `processScan deletes an upload that wasn't completed in time`() {
        // Arrange
        val locator = UploadedFileLocator("s3Key", "eTag", "versionId")
        whenever(quarantinedFileDeleter.deleteFile("s3Key")).thenReturn(true)

        // Act & Assert
        assertDoesNotThrow {
            virusScanProcessingService.processScan(
                locator,
                ScanResult.Threats,
                Instant.now().minus(UPLOAD_COMPLETION_GRACE_PERIOD).minus(Duration.ofMinutes(1)),
            )
        }
        verify(quarantinedFileDeleter).deleteFile("s3Key")
    }

    @Test
    fun `processScan throws when an upload that wasn't completed in time can't be deleted`() {
        // Arrange
        val locator = UploadedFileLocator("s3Key", "eTag", "versionId")
        whenever(quarantinedFileDeleter.deleteFile("s3Key")).thenReturn(false)

        // Act & Assert
        assertThrows<PrsdbWebException> {
            virusScanProcessingService.processScan(
                locator,
                ScanResult.NoThreats,
                Instant.now().minus(UPLOAD_COMPLETION_GRACE_PERIOD).minus(Duration.ofMinutes(1)),
            )
        }
    }

    companion object {
        private val UPLOAD_COMPLETION_GRACE_PERIOD = Duration.ofMinutes(15)
    }
}
