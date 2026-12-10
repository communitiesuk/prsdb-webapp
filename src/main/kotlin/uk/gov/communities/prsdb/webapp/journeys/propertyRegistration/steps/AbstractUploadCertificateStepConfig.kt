package uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps

import org.springframework.validation.BindingResult
import uk.gov.communities.prsdb.webapp.constants.enums.CertificateType
import uk.gov.communities.prsdb.webapp.journeys.AbstractRequestableStepConfig
import uk.gov.communities.prsdb.webapp.journeys.JourneyState
import uk.gov.communities.prsdb.webapp.journeys.JourneyStep.RequestableStep
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.states.CertificateUpload
import uk.gov.communities.prsdb.webapp.journeys.shared.Complete
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.UploadCertificateFormModel
import uk.gov.communities.prsdb.webapp.services.CollectionKeyParameterService
import uk.gov.communities.prsdb.webapp.services.FileUploadCookieService
import uk.gov.communities.prsdb.webapp.services.UploadedFileIdService
import uk.gov.communities.prsdb.webapp.services.VirusScanCallbackService
import kotlin.math.max

abstract class AbstractUploadCertificateStepConfig<TFormModel : UploadCertificateFormModel, TState : JourneyState>(
    private val virusScanCallbackService: VirusScanCallbackService,
    private val fileUploadCookieService: FileUploadCookieService,
    private val memberIdService: CollectionKeyParameterService,
    private val uploadedFileIdService: UploadedFileIdService,
) : AbstractRequestableStepConfig<Complete, TFormModel, TState>() {
    protected abstract val certificateType: CertificateType

    protected abstract val fieldSetHeadingKey: String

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
        fileUploadCookieService.addFileUploadCookieToResponse()

        return mapOf(
            "fieldSetHeading" to fieldSetHeadingKey,
            "fieldSetHint" to null,
        )
    }

    override fun chooseTemplate(state: TState): String = "forms/registrationCertificateForm"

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
