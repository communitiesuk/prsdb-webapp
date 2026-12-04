package uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.Mock
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import uk.gov.communities.prsdb.webapp.constants.enums.CertificateType
import uk.gov.communities.prsdb.webapp.constants.enums.FileUploadStatus
import uk.gov.communities.prsdb.webapp.database.entity.FileUpload
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.states.CertificateUpload
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.states.GasSafetyDetailState
import uk.gov.communities.prsdb.webapp.journeys.shared.Complete
import uk.gov.communities.prsdb.webapp.services.CollectionKeyParameterService
import uk.gov.communities.prsdb.webapp.services.FileUploadCookieService
import uk.gov.communities.prsdb.webapp.services.UploadService
import uk.gov.communities.prsdb.webapp.services.VirusScanCallbackService
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.AlwaysTrueValidator

@ExtendWith(MockitoExtension::class)
class UploadGasCertStepConfigTests {
    @Mock
    lateinit var mockState: GasSafetyDetailState

    @Mock
    lateinit var virusScanCallbackService: VirusScanCallbackService

    @Mock
    lateinit var fileUploadCookieService: FileUploadCookieService

    @Mock
    lateinit var memberIdService: CollectionKeyParameterService

    @Mock
    lateinit var uploadService: UploadService

    @Mock
    lateinit var uploadGasCertStep: UploadGasCertStep

    @Test
    fun `getStepSpecificContent returns the gas safety heading`() {
        val stepConfig = setupStepConfig()

        val content = stepConfig.getStepSpecificContent(mockState)

        assertEquals("forms.uploadCertificate.gasSafety.fieldSetHeading", content["fieldSetHeading"])
        verify(fileUploadCookieService).addFileUploadCookieToResponse()
    }

    @Test
    fun `mode returns COMPLETE when gasUploadMap is non-empty`() {
        val stepConfig = setupStepConfig()
        whenever(mockState.gasUploadMap).thenReturn(mapOf(1 to CertificateUpload(1L, "cert.pdf")))

        assertEquals(Complete.COMPLETE, stepConfig.mode(mockState))
    }

    @Test
    fun `mode returns null when gasUploadMap is empty`() {
        val stepConfig = setupStepConfig()
        whenever(mockState.gasUploadMap).thenReturn(mapOf())

        assertNull(stepConfig.mode(mockState))
    }

    @Test
    fun `afterStepDataIsAdded uses the landlord id when property ownership id is not known`() {
        val stepConfig = setupStepConfig()
        whenever(mockState.getStepData(UploadGasCertStep.ROUTE_SEGMENT)).thenReturn(
            mapOf("name" to "cert.pdf", "fileUploadId" to "42"),
        )
        stubFileUploadObjectKey(42L, "certificateUpload.test-journey-id.${UploadGasCertStep.ROUTE_SEGMENT}.abcde")
        whenever(mockState.gasUploadMap).thenReturn(mapOf())
        whenever(mockState.getNextGasUploadMemberId()).thenReturn(1)
        whenever(memberIdService.getParameterOrNull()).thenReturn(null)
        stubStateForAfterStepDataIsAdded()

        stepConfig.afterStepDataIsAdded(mockState)

        verify(virusScanCallbackService).saveVirusScanFailureEmail(
            journeyId = "test-journey-id",
            fileUploadId = 42L,
            certificateType = CertificateType.GasSafetyCert,
            propertyOwnershipId = null,
        )

        val updatedMapCaptor = argumentCaptor<Map<Int, CertificateUpload>>()
        verify(mockState).gasUploadMap = updatedMapCaptor.capture()
        assertEquals(CertificateUpload(42L, "cert.pdf"), updatedMapCaptor.firstValue[1])
        verify(mockState).highestAssignedGasMemberId = 1
        verify(uploadGasCertStep).clearFormData()
    }

    @Test
    fun `afterStepDataIsAdded uses the property ownership id when known`() {
        val stepConfig = setupStepConfig()
        whenever(mockState.getStepData(UploadGasCertStep.ROUTE_SEGMENT)).thenReturn(
            mapOf("name" to "cert.pdf", "fileUploadId" to "42"),
        )
        stubFileUploadObjectKey(42L, "certificateUpload.test-journey-id.${UploadGasCertStep.ROUTE_SEGMENT}.abcde")
        whenever(mockState.gasUploadMap).thenReturn(mapOf())
        whenever(mockState.getNextGasUploadMemberId()).thenReturn(1)
        whenever(memberIdService.getParameterOrNull()).thenReturn(null)
        whenever(mockState.journeyId).thenReturn("test-journey-id")
        whenever(mockState.uploadGasCertStep).thenReturn(uploadGasCertStep)
        whenever(mockState.propertyOwnershipId).thenReturn(99L)
        stepConfig.afterStepDataIsAdded(mockState)

        verify(virusScanCallbackService).saveVirusScanFailureEmail(
            journeyId = "test-journey-id",
            fileUploadId = 42L,
            certificateType = CertificateType.GasSafetyCert,
            propertyOwnershipId = 99L,
        )
    }

    @Test
    fun `afterStepDataIsAdded updates existing entry when memberIdService returns a key`() {
        val stepConfig = setupStepConfig()
        whenever(mockState.getStepData(UploadGasCertStep.ROUTE_SEGMENT)).thenReturn(
            mapOf("name" to "updated.pdf", "fileUploadId" to "55"),
        )
        stubFileUploadObjectKey(55L, "certificateUpload.test-journey-id.${UploadGasCertStep.ROUTE_SEGMENT}.3")
        whenever(mockState.gasUploadMap).thenReturn(mapOf(3 to CertificateUpload(10L, "old.pdf")))
        whenever(memberIdService.getParameterOrNull()).thenReturn(3)
        stubStateForAfterStepDataIsAdded()

        stepConfig.afterStepDataIsAdded(mockState)

        val updatedMapCaptor = argumentCaptor<Map<Int, CertificateUpload>>()
        verify(mockState).gasUploadMap = updatedMapCaptor.capture()
        assertEquals(CertificateUpload(55L, "updated.pdf"), updatedMapCaptor.firstValue[3])
        verify(mockState).highestAssignedGasMemberId = 3
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(
        strings = [
            "certificateUpload.other-journey-id.gas-safety-certificate-file-upload.1",
            "certificateUpload.test-journey-id.eicr-file-upload.1",
        ],
    )
    fun `afterStepDataIsAdded rejects a file upload that was not uploaded by this journey step`(objectKey: String) {
        val stepConfig = setupStepConfig()
        whenever(mockState.getStepData(UploadGasCertStep.ROUTE_SEGMENT)).thenReturn(
            mapOf("name" to "cert.pdf", "fileUploadId" to "42"),
        )
        whenever(mockState.journeyId).thenReturn("test-journey-id")
        whenever(mockState.uploadGasCertStep).thenReturn(uploadGasCertStep)
        stubFileUploadObjectKey(42L, objectKey)

        val exception = assertThrows<ResponseStatusException> { stepConfig.afterStepDataIsAdded(mockState) }

        assertEquals(HttpStatus.BAD_REQUEST, exception.statusCode)
        verify(uploadGasCertStep).clearFormData()
        verifyNoInteractions(virusScanCallbackService)
        verify(mockState, never()).gasUploadMap = any()
    }

    private fun stubFileUploadObjectKey(
        fileUploadId: Long,
        objectKey: String,
    ) {
        whenever(uploadService.getFileUploadById(fileUploadId))
            .thenReturn(FileUpload(FileUploadStatus.QUARANTINED, objectKey, "pdf", "etag", "versionId"))
    }

    private fun stubStateForAfterStepDataIsAdded() {
        whenever(mockState.journeyId).thenReturn("test-journey-id")
        whenever(mockState.uploadGasCertStep).thenReturn(uploadGasCertStep)
        whenever(mockState.propertyOwnershipId).thenReturn(null)
    }

    private fun setupStepConfig(): UploadGasCertStepConfig {
        val stepConfig =
            UploadGasCertStepConfig(
                virusScanCallbackService,
                fileUploadCookieService,
                memberIdService,
                uploadService,
            )
        stepConfig.urlPath = UploadGasCertStep.ROUTE_SEGMENT
        stepConfig.validator = AlwaysTrueValidator()
        return stepConfig
    }
}
