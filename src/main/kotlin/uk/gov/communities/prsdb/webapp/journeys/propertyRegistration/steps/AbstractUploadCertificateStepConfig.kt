package uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps

import org.springframework.validation.BindingResult
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.PRESIGNED_POST_UPLOADS
import uk.gov.communities.prsdb.webapp.constants.enums.CertificateType
import uk.gov.communities.prsdb.webapp.helpers.CertificateUploadHelper
import uk.gov.communities.prsdb.webapp.journeys.AbstractRequestableStepConfig
import uk.gov.communities.prsdb.webapp.journeys.Destination
import uk.gov.communities.prsdb.webapp.journeys.JourneyState
import uk.gov.communities.prsdb.webapp.journeys.JourneyStep.RequestableStep
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.states.CertificateUpload
import uk.gov.communities.prsdb.webapp.journeys.shared.Complete
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.UploadCertificateFormModel
import uk.gov.communities.prsdb.webapp.services.CollectionKeyParameterService
import uk.gov.communities.prsdb.webapp.services.FileUploadCookieService
import uk.gov.communities.prsdb.webapp.services.UploadedFileIdService
import uk.gov.communities.prsdb.webapp.services.UploadedObjectKeyParameterService
import uk.gov.communities.prsdb.webapp.services.VirusScanCallbackService
import kotlin.math.max

abstract class AbstractUploadCertificateStepConfig<TFormModel : UploadCertificateFormModel, TState : JourneyState>(
    private val virusScanCallbackService: VirusScanCallbackService,
    private val fileUploadCookieService: FileUploadCookieService,
    private val uploadedObjectKeyParameterService: UploadedObjectKeyParameterService,
    private val certificateUploadHelper: CertificateUploadHelper,
    private val memberIdService: CollectionKeyParameterService,
    private val uploadedFileIdService: UploadedFileIdService,
    private val featureFlagManager: FeatureFlagManager,
) : AbstractRequestableStepConfig<Complete, TFormModel, TState>() {
    protected abstract val certificateType: CertificateType

    protected abstract val fieldSetHeadingKey: String

    private var uploadSubmission: BindingResult? = null

    protected abstract fun getUploadStep(state: TState): RequestableStep<*, *, *>

    protected abstract fun getPropertyOwnershipId(state: TState): Long?

    protected abstract fun getUploadMap(state: TState): Map<Int, CertificateUpload>

    protected abstract fun setUploadMap(
        state: TState,
        uploadMap: Map<Int, CertificateUpload>,
    )

    protected abstract fun getNextUploadMemberId(state: TState): Int

    protected abstract fun getHighestAssignedMemberId(state: TState): Int?

    protected abstract fun setHighestAssignedMemberId(
        state: TState,
        memberId: Int,
    )

    override fun getStepSpecificContent(state: TState): Map<String, Any?> {
        // TODO PDJB-2537: Remove the multipart upload form when the PRESIGNED_POST_UPLOADS flag is removed
        val uploadFormContent =
            if (featureFlagManager.checkFeature(PRESIGNED_POST_UPLOADS)) {
                mapOf("uploadForm" to certificateUploadHelper.createUploadForm(urlPath))
            } else {
                fileUploadCookieService.addFileUploadCookieToResponse()
                emptyMap()
            }

        return mapOf(
            "fieldSetHeading" to fieldSetHeadingKey,
            "fieldSetHint" to null,
        ) + uploadFormContent
    }

    override fun chooseTemplate(state: TState): String = "forms/registrationCertificateForm"

    // S3 redirects back to the upload step with the key of the uploaded file, so reaching the step with one submits the upload
    override fun afterStepIsReached(state: TState) {
        val objectKey = uploadedObjectKeyParameterService.getParameterOrNull() ?: return

        val uploadStep = getUploadStep(state)
        val bindingResult = uploadStep.validateSubmittedData(certificateUploadHelper.completeUpload(objectKey, urlPath))
        if (!bindingResult.hasErrors()) {
            uploadStep.submitFormData(bindingResult)
            uploadStep.saveStateIfAllowed()
        }
        uploadSubmission = bindingResult
    }

    override fun resolveChosenTemplate(
        state: TState,
        templateName: String,
    ): Destination {
        val submission = uploadSubmission ?: return super.resolveChosenTemplate(state, templateName)

        return if (submission.hasErrors()) {
            Destination.Template(templateName, mapOf(BindingResult.MODEL_KEY_PREFIX + "formModel" to submission))
        } else {
            getUploadStep(state).getNextDestination()
        }
    }

    override fun mode(state: TState) = if (getUploadMap(state).isNotEmpty()) Complete.COMPLETE else null

    // Checked here rather than on the form model so that whether a file was uploaded can't be set by the submitted form data
    final override fun afterPrimaryValidation(
        state: TState,
        bindingResult: BindingResult,
    ) {
        if (!bindingResult.hasErrors() && uploadedFileIdService.getUploadedFileIdOrNull() == null) {
            bindingResult.rejectValueWithMessageKey(
                UploadCertificateFormModel::certificate.name,
                "forms.uploadCertificate.error.unsuccessfulUpload",
            )
        }
    }

    final override fun afterStepDataIsAdded(state: TState) {
        uploadedFileIdService.getUploadedFileIdOrNull()?.let { fileUploadId ->
            virusScanCallbackService.saveVirusScanFailureEmail(
                journeyId = state.journeyId,
                fileUploadId = fileUploadId,
                certificateType = certificateType,
                propertyOwnershipId = getPropertyOwnershipId(state),
            )

            val formModel = getFormModelFromState(state)

            val keyToUpdate = memberIdService.getParameterOrNull() ?: getNextUploadMemberId(state)

            val currentMap = getUploadMap(state).toMutableMap()
            currentMap[keyToUpdate] = CertificateUpload(fileUploadId, formModel.name)
            setUploadMap(state, currentMap)

            // We need entries to have unique indexes as if a user goes back to the delete page of an old upload, we want to ensure they can't delete a file they didn't mean to
            setHighestAssignedMemberId(state, max(keyToUpdate, getHighestAssignedMemberId(state) ?: 0))

            getUploadStep(state).clearFormData()
        }
    }
}
