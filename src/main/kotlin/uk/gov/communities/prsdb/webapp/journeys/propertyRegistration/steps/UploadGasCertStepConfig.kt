package uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.JourneyFrameworkComponent
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.FILE_UPLOAD_URL_SUBSTRING
import uk.gov.communities.prsdb.webapp.constants.enums.CertificateType
import uk.gov.communities.prsdb.webapp.helpers.CertificateUploadHelper
import uk.gov.communities.prsdb.webapp.journeys.JourneyStep.RequestableStep
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.states.CertificateUpload
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.states.GasSafetyDetailState
import uk.gov.communities.prsdb.webapp.journeys.shared.Complete
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.GasSafetyUploadCertificateFormModel
import uk.gov.communities.prsdb.webapp.services.CollectionKeyParameterService
import uk.gov.communities.prsdb.webapp.services.FileUploadCookieService
import uk.gov.communities.prsdb.webapp.services.UploadedFileIdService
import uk.gov.communities.prsdb.webapp.services.UploadedObjectKeyParameterService
import uk.gov.communities.prsdb.webapp.services.VirusScanCallbackService

@JourneyFrameworkComponent
class UploadGasCertStepConfig(
    virusScanCallbackService: VirusScanCallbackService,
    fileUploadCookieService: FileUploadCookieService,
    uploadedObjectKeyParameterService: UploadedObjectKeyParameterService,
    certificateUploadHelper: CertificateUploadHelper,
    memberIdService: CollectionKeyParameterService,
    uploadedFileIdService: UploadedFileIdService,
    featureFlagManager: FeatureFlagManager,
) : AbstractUploadCertificateStepConfig<GasSafetyUploadCertificateFormModel, GasSafetyDetailState>(
        virusScanCallbackService,
        fileUploadCookieService,
        uploadedObjectKeyParameterService,
        certificateUploadHelper,
        memberIdService,
        uploadedFileIdService,
        featureFlagManager,
    ) {
    override val formModelClass = GasSafetyUploadCertificateFormModel::class

    override val certificateType = CertificateType.GasSafetyCert

    override val fieldSetHeadingKey = "forms.uploadCertificate.gasSafety.fieldSetHeading"

    override fun getUploadStep(state: GasSafetyDetailState) = state.uploadGasCertStep

    override fun getPropertyOwnershipId(state: GasSafetyDetailState) = state.propertyOwnershipId

    override fun getUploadMap(state: GasSafetyDetailState) = state.gasUploadMap

    override fun setUploadMap(
        state: GasSafetyDetailState,
        uploadMap: Map<Int, CertificateUpload>,
    ) {
        state.gasUploadMap = uploadMap
    }

    override fun getNextUploadMemberId(state: GasSafetyDetailState) = state.getNextGasUploadMemberId()

    override fun getHighestAssignedMemberId(state: GasSafetyDetailState) = state.highestAssignedGasMemberId

    override fun setHighestAssignedMemberId(
        state: GasSafetyDetailState,
        memberId: Int,
    ) {
        state.highestAssignedGasMemberId = memberId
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
