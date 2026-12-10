package uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.Mockito.lenient
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider
import org.springframework.core.ResolvableType
import org.springframework.core.type.filter.AssignableTypeFilter
import org.springframework.validation.BeanPropertyBindingResult
import uk.gov.communities.prsdb.webapp.constants.enums.CertificateType
import uk.gov.communities.prsdb.webapp.journeys.AbstractRequestableStepConfig
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.states.CertificateUpload
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.states.GasSafetyDetailState
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.GasSafetyUploadCertificateFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.UploadCertificateFormModel
import uk.gov.communities.prsdb.webapp.services.CollectionKeyParameterService
import uk.gov.communities.prsdb.webapp.services.FileUploadCookieService
import uk.gov.communities.prsdb.webapp.services.UploadedFileIdService
import uk.gov.communities.prsdb.webapp.services.VirusScanCallbackService
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.AlwaysTrueValidator

// The shared behaviour is tested through UploadGasCertStepConfig; the per-certificate tests cover what differs
@ExtendWith(MockitoExtension::class)
class AbstractUploadCertificateStepConfigTests {
    @Mock
    lateinit var mockState: GasSafetyDetailState

    @Mock
    lateinit var virusScanCallbackService: VirusScanCallbackService

    @Mock
    lateinit var fileUploadCookieService: FileUploadCookieService

    @Mock
    lateinit var memberIdService: CollectionKeyParameterService

    @Mock
    lateinit var uploadGasCertStep: UploadGasCertStep

    @Test
    fun `every step config for an upload certificate form model extends AbstractUploadCertificateStepConfig`() {
        val scanner = ClassPathScanningCandidateComponentProvider(false)
        scanner.addIncludeFilter(AssignableTypeFilter(AbstractRequestableStepConfig::class.java))

        val uploadCertificateStepConfigs =
            scanner
                .findCandidateComponents("uk.gov.communities.prsdb.webapp")
                .map { Class.forName(it.beanClassName) }
                .filter { UploadCertificateFormModel::class.java.isAssignableFrom(getFormModelClass(it)) }

        assertTrue(
            uploadCertificateStepConfigs.containsAll(
                listOf(UploadGasCertStepConfig::class.java, UploadEicStepConfig::class.java, UploadEicrStepConfig::class.java),
            ),
            "Expected to find the known upload certificate step configs, but found $uploadCertificateStepConfigs",
        )
        uploadCertificateStepConfigs.forEach { stepConfigClass ->
            assertTrue(
                AbstractUploadCertificateStepConfig::class.java.isAssignableFrom(stepConfigClass),
                "${stepConfigClass.simpleName} must extend AbstractUploadCertificateStepConfig " +
                    "so that it rejects submissions without an upload",
            )
        }
    }

    @Test
    fun `afterPrimaryValidation rejects the submission as an unsuccessful upload when no file was uploaded in this request`() {
        val stepConfig = setupStepConfig()
        val bindingResult = BeanPropertyBindingResult(GasSafetyUploadCertificateFormModel(), "formModel")

        stepConfig.afterPrimaryValidation(mockState, bindingResult)

        assertEquals(
            listOf("forms.uploadCertificate.error.unsuccessfulUpload"),
            bindingResult.getFieldErrors("certificate").map { it.defaultMessage },
        )
    }

    @Test
    fun `afterPrimaryValidation does not add an error when a file was uploaded in this request`() {
        val stepConfig = setupStepConfig(uploadedFileId = 42L)
        val bindingResult = BeanPropertyBindingResult(GasSafetyUploadCertificateFormModel(), "formModel")

        stepConfig.afterPrimaryValidation(mockState, bindingResult)

        assertFalse(bindingResult.hasErrors())
    }

    @Test
    fun `afterPrimaryValidation keeps only the existing error when the submitted metadata is already invalid`() {
        val stepConfig = setupStepConfig()
        val bindingResult = BeanPropertyBindingResult(GasSafetyUploadCertificateFormModel(), "formModel")
        bindingResult.rejectValue("certificate", "anyCode", "forms.uploadCertificate.error.tooBig")

        stepConfig.afterPrimaryValidation(mockState, bindingResult)

        assertEquals(
            listOf("forms.uploadCertificate.error.tooBig"),
            bindingResult.getFieldErrors("certificate").map { it.defaultMessage },
        )
    }

    @Test
    fun `afterStepDataIsAdded ignores a file upload id in stored step data when no file was uploaded in this request`() {
        val stepConfig = setupStepConfig()
        lenient()
            .`when`(mockState.getStepData(UploadGasCertStep.ROUTE_SEGMENT))
            .thenReturn(mapOf("name" to "cert.pdf", "fileUploadId" to 999L))

        stepConfig.afterStepDataIsAdded(mockState)

        verify(mockState, never()).gasUploadMap = any()
        verifyNoInteractions(virusScanCallbackService)
    }

    @Test
    fun `afterStepDataIsAdded uses the property ownership id when known`() {
        val stepConfig = setupStepConfig(uploadedFileId = 42L)
        whenever(mockState.getStepData(UploadGasCertStep.ROUTE_SEGMENT)).thenReturn(mapOf("name" to "cert.pdf"))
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
        val stepConfig = setupStepConfig(uploadedFileId = 55L)
        whenever(mockState.getStepData(UploadGasCertStep.ROUTE_SEGMENT)).thenReturn(mapOf("name" to "updated.pdf"))
        whenever(mockState.gasUploadMap).thenReturn(mapOf(3 to CertificateUpload(10L, "old.pdf")))
        whenever(memberIdService.getParameterOrNull()).thenReturn(3)
        whenever(mockState.journeyId).thenReturn("test-journey-id")
        whenever(mockState.uploadGasCertStep).thenReturn(uploadGasCertStep)
        whenever(mockState.propertyOwnershipId).thenReturn(null)

        stepConfig.afterStepDataIsAdded(mockState)

        val updatedMapCaptor = argumentCaptor<Map<Int, CertificateUpload>>()
        verify(mockState).gasUploadMap = updatedMapCaptor.capture()
        assertEquals(CertificateUpload(55L, "updated.pdf"), updatedMapCaptor.firstValue[3])
        verify(mockState).highestAssignedGasMemberId = 3
    }

    private fun getFormModelClass(stepConfigClass: Class<*>): Class<*> =
        ResolvableType
            .forClass(stepConfigClass)
            .`as`(AbstractRequestableStepConfig::class.java)
            .getGeneric(1)
            .resolve(Any::class.java)

    private fun setupStepConfig(uploadedFileId: Long? = null): UploadGasCertStepConfig {
        val stepConfig =
            UploadGasCertStepConfig(
                virusScanCallbackService,
                fileUploadCookieService,
                memberIdService,
                UploadedFileIdService().apply { recordUploadedFileId(uploadedFileId) },
            )
        stepConfig.urlPath = UploadGasCertStep.ROUTE_SEGMENT
        stepConfig.validator = AlwaysTrueValidator()
        return stepConfig
    }
}
