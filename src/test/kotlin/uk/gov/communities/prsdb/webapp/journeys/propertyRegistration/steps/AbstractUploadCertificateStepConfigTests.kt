package uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.Mockito.lenient
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider
import org.springframework.core.ResolvableType
import org.springframework.core.type.filter.AssignableTypeFilter
import org.springframework.validation.BeanPropertyBindingResult
import org.springframework.validation.BindingResult
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.PRESIGNED_POST_UPLOADS
import uk.gov.communities.prsdb.webapp.constants.enums.CertificateType
import uk.gov.communities.prsdb.webapp.helpers.CertificateUploadHelper
import uk.gov.communities.prsdb.webapp.journeys.AbstractRequestableStepConfig
import uk.gov.communities.prsdb.webapp.journeys.Destination
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.states.CertificateUpload
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.states.GasSafetyDetailState
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.GasSafetyUploadCertificateFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.UploadCertificateFormModel
import uk.gov.communities.prsdb.webapp.models.viewModels.UploadFormViewModel
import uk.gov.communities.prsdb.webapp.services.CollectionKeyParameterService
import uk.gov.communities.prsdb.webapp.services.FileUploadCookieService
import uk.gov.communities.prsdb.webapp.services.UploadedFileIdService
import uk.gov.communities.prsdb.webapp.services.UploadedObjectKeyParameterService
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
    lateinit var uploadedObjectKeyParameterService: UploadedObjectKeyParameterService

    @Mock
    lateinit var certificateUploadHelper: CertificateUploadHelper

    @Mock
    lateinit var featureFlagManager: FeatureFlagManager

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

    @Test
    fun `with presigned POST uploads enabled, the step adds the upload form`() {
        // Arrange
        val stepConfig = setupStepConfig()
        val form: UploadFormViewModel = mock()
        // TODO PDJB-2537: Remove the checkFeature(PRESIGNED_POST_UPLOADS) stub when the flag is removed
        whenever(featureFlagManager.checkFeature(PRESIGNED_POST_UPLOADS)).thenReturn(true)
        whenever(certificateUploadHelper.createUploadForm(UploadGasCertStep.ROUTE_SEGMENT)).thenReturn(form)

        // Act
        val content = stepConfig.getStepSpecificContent(mockState)

        // Assert
        assertEquals(
            mapOf(
                "fieldSetHeading" to "forms.uploadCertificate.gasSafety.fieldSetHeading",
                "fieldSetHint" to null,
                "uploadForm" to form,
            ),
            content,
        )
        verifyNoInteractions(fileUploadCookieService)
    }

    // TODO PDJB-2537: Remove this test when the PRESIGNED_POST_UPLOADS flag is removed
    @Test
    fun `with presigned POST uploads disabled, the step issues the multipart upload cookie`() {
        // Arrange
        val stepConfig = setupStepConfig()
        whenever(featureFlagManager.checkFeature(PRESIGNED_POST_UPLOADS)).thenReturn(false)

        // Act
        val content = stepConfig.getStepSpecificContent(mockState)

        // Assert
        assertEquals(
            mapOf(
                "fieldSetHeading" to "forms.uploadCertificate.gasSafety.fieldSetHeading",
                "fieldSetHint" to null,
            ),
            content,
        )
        verify(fileUploadCookieService).addFileUploadCookieToResponse()
        verifyNoInteractions(certificateUploadHelper)
    }

    @Test
    fun `reaching the step with a valid upload submits it and goes to the next destination`() {
        // Arrange
        val stepConfig = setupStepConfig()
        val formData = mapOf("name" to "cert.pdf")
        val bindingResult = BeanPropertyBindingResult(GasSafetyUploadCertificateFormModel(), "formModel")
        val nextDestination = Destination.Template("next-step")
        whenever(uploadedObjectKeyParameterService.getParameterOrNull()).thenReturn("prefix/cert.pdf")
        whenever(certificateUploadHelper.completeUpload("prefix/cert.pdf", UploadGasCertStep.ROUTE_SEGMENT)).thenReturn(formData)
        whenever(mockState.uploadGasCertStep).thenReturn(uploadGasCertStep)
        whenever(uploadGasCertStep.validateSubmittedData(formData)).thenReturn(bindingResult)
        whenever(uploadGasCertStep.getNextDestination()).thenReturn(nextDestination)

        // Act
        stepConfig.afterStepIsReached(mockState)
        val destination = stepConfig.resolveChosenTemplate(mockState, "template-name")

        // Assert
        verify(uploadGasCertStep).submitFormData(bindingResult)
        verify(uploadGasCertStep).saveStateIfAllowed()
        assertSame(nextDestination, destination)
    }

    @Test
    fun `reaching the step with an invalid upload renders the template with its errors`() {
        // Arrange
        val stepConfig = setupStepConfig()
        val formData = mapOf("name" to "cert.bmp")
        val bindingResult = BeanPropertyBindingResult(GasSafetyUploadCertificateFormModel(), "formModel")
        bindingResult.rejectValue("certificate", "anyCode", "forms.uploadCertificate.error.wrongType")
        whenever(uploadedObjectKeyParameterService.getParameterOrNull()).thenReturn("prefix/cert.bmp")
        whenever(certificateUploadHelper.completeUpload("prefix/cert.bmp", UploadGasCertStep.ROUTE_SEGMENT)).thenReturn(formData)
        whenever(mockState.uploadGasCertStep).thenReturn(uploadGasCertStep)
        whenever(uploadGasCertStep.validateSubmittedData(formData)).thenReturn(bindingResult)

        // Act
        stepConfig.afterStepIsReached(mockState)
        val destination = stepConfig.resolveChosenTemplate(mockState, "template-name")

        // Assert
        verify(uploadGasCertStep, never()).submitFormData(any())
        val template = assertInstanceOf(Destination.Template::class.java, destination)
        assertEquals("template-name", template.templateName)
        assertEquals(mapOf(BindingResult.MODEL_KEY_PREFIX + "formModel" to bindingResult), template.content)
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
                uploadedObjectKeyParameterService,
                certificateUploadHelper,
                memberIdService,
                UploadedFileIdService().apply { recordUploadedFileId(uploadedFileId) },
                featureFlagManager,
            )
        stepConfig.urlPath = UploadGasCertStep.ROUTE_SEGMENT
        stepConfig.validator = AlwaysTrueValidator()
        return stepConfig
    }
}
