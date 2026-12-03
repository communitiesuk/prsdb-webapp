package uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps

import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.JourneyFrameworkComponent
import uk.gov.communities.prsdb.webapp.constants.FILE_UPLOAD_URL_SUBSTRING
import uk.gov.communities.prsdb.webapp.constants.enums.CertificateType
import uk.gov.communities.prsdb.webapp.helpers.CertificateFilenameHelper
import uk.gov.communities.prsdb.webapp.journeys.AbstractRequestableStepConfig
import uk.gov.communities.prsdb.webapp.journeys.JourneyStep.RequestableStep
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.states.CertificateUpload
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.states.GasSafetyDetailState
import uk.gov.communities.prsdb.webapp.journeys.shared.Complete
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.GasSafetyUploadCertificateFormModel
import uk.gov.communities.prsdb.webapp.services.CollectionKeyParameterService
import uk.gov.communities.prsdb.webapp.services.FileUploadCookieService
import uk.gov.communities.prsdb.webapp.services.UploadService
import uk.gov.communities.prsdb.webapp.services.VirusScanCallbackService
import kotlin.collections.set
import kotlin.math.max

@JourneyFrameworkComponent
class UploadGasCertStepConfig(
    private val virusScanCallbackService: VirusScanCallbackService,
    private val fileUploadCookieService: FileUploadCookieService,
    private val memberIdService: CollectionKeyParameterService,
    private val uploadService: UploadService,
) : AbstractRequestableStepConfig<Complete, GasSafetyUploadCertificateFormModel, GasSafetyDetailState>() {
    override val formModelClass = GasSafetyUploadCertificateFormModel::class

    override fun getStepSpecificContent(state: GasSafetyDetailState): Map<String, Any?> {
        fileUploadCookieService.addFileUploadCookieToResponse()

        return mapOf(
            "fieldSetHeading" to "forms.uploadCertificate.gasSafety.fieldSetHeading",
            "fieldSetHint" to null,
        )
    }

    override fun chooseTemplate(state: GasSafetyDetailState): String = "forms/registrationCertificateForm"

    override fun mode(state: GasSafetyDetailState) = if (state.gasUploadMap.isNotEmpty()) Complete.COMPLETE else null

    override fun afterStepDataIsAdded(state: GasSafetyDetailState) {
        getFormModelFromState(state).fileUploadId?.let { fileUploadId ->
            val objectKey = uploadService.getFileUploadById(fileUploadId).objectKey
            if (!CertificateFilenameHelper.isCertFilenameForJourneyStep(objectKey, state.journeyId, urlPath)) {
                state.uploadGasCertStep.clearFormData()
                throw ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "File upload $fileUploadId was not uploaded by step $urlPath of journey ${state.journeyId}",
                )
            }

            virusScanCallbackService.saveVirusScanFailureEmail(
                journeyId = state.journeyId,
                fileUploadId = fileUploadId,
                certificateType = CertificateType.GasSafetyCert,
                propertyOwnershipId = state.propertyOwnershipId,
            )

            val formModel = getFormModelFromState(state)

            val keyToUpdate = memberIdService.getParameterOrNull() ?: state.getNextGasUploadMemberId()

            val currentMap = state.gasUploadMap.toMutableMap()
            currentMap[keyToUpdate] = CertificateUpload(fileUploadId, formModel.name)
            state.gasUploadMap = currentMap

            // We need entries to have unique indexes as if a user goes back to the delete page of an old upload, we want to ensure they can't delete a file they didn't mean to
            state.highestAssignedGasMemberId = max(keyToUpdate, state.highestAssignedGasMemberId ?: 0)

            state.uploadGasCertStep.clearFormData()
        }
    }
}

@JourneyFrameworkComponent
final class UploadGasCertStep(
    stepConfig: UploadGasCertStepConfig,
) : RequestableStep<Complete, GasSafetyUploadCertificateFormModel, GasSafetyDetailState>(stepConfig) {
    companion object {
        const val ROUTE_SEGMENT = "gas-safety-certificate-$FILE_UPLOAD_URL_SUBSTRING"
    }
}
