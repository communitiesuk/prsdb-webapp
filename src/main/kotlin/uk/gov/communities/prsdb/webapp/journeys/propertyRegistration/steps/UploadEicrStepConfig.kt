package uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.JourneyFrameworkComponent
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.FILE_UPLOAD_URL_SUBSTRING
import uk.gov.communities.prsdb.webapp.constants.enums.CertificateType
import uk.gov.communities.prsdb.webapp.helpers.CertificateUploadHelper
import uk.gov.communities.prsdb.webapp.journeys.JourneyStep.RequestableStep
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.states.CertificateUpload
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.states.ElectricalSafetyDetailState
import uk.gov.communities.prsdb.webapp.journeys.shared.Complete
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.ElectricalUploadCertificateFormModel
import uk.gov.communities.prsdb.webapp.services.CollectionKeyParameterService
import uk.gov.communities.prsdb.webapp.services.FileUploadCookieService
import uk.gov.communities.prsdb.webapp.services.UploadedFileIdService
import uk.gov.communities.prsdb.webapp.services.UploadedObjectKeyParameterService
import uk.gov.communities.prsdb.webapp.services.VirusScanCallbackService

@JourneyFrameworkComponent
class UploadEicrStepConfig(
    virusScanCallbackService: VirusScanCallbackService,
    fileUploadCookieService: FileUploadCookieService,
    uploadedObjectKeyParameterService: UploadedObjectKeyParameterService,
    certificateUploadHelper: CertificateUploadHelper,
    memberIdService: CollectionKeyParameterService,
    uploadedFileIdService: UploadedFileIdService,
    featureFlagManager: FeatureFlagManager,
) : AbstractUploadCertificateStepConfig<ElectricalUploadCertificateFormModel, ElectricalSafetyDetailState>(
        virusScanCallbackService,
        fileUploadCookieService,
        uploadedObjectKeyParameterService,
        certificateUploadHelper,
        memberIdService,
        uploadedFileIdService,
        featureFlagManager,
    ) {
    override val formModelClass = ElectricalUploadCertificateFormModel::class

    override val certificateType = CertificateType.Eicr

    override val fieldSetHeadingKey = "forms.uploadCertificate.eicr.fieldSetHeading"

    override fun getUploadStep(state: ElectricalSafetyDetailState) = state.uploadEicrStep

    override fun getPropertyOwnershipId(state: ElectricalSafetyDetailState) = state.propertyOwnershipId

    override fun getUploadMap(state: ElectricalSafetyDetailState) = state.eicrUploadMap

    override fun setUploadMap(
        state: ElectricalSafetyDetailState,
        uploadMap: Map<Int, CertificateUpload>,
    ) {
        state.eicrUploadMap = uploadMap
    }

    override fun getNextUploadMemberId(state: ElectricalSafetyDetailState) = state.getNextEicrUploadMemberId()

    override fun getHighestAssignedMemberId(state: ElectricalSafetyDetailState) = state.highestAssignedEicrMemberId

    override fun setHighestAssignedMemberId(
        state: ElectricalSafetyDetailState,
        memberId: Int,
    ) {
        state.highestAssignedEicrMemberId = memberId
    }
}

@JourneyFrameworkComponent
final class UploadEicrStep(
    stepConfig: UploadEicrStepConfig,
) : RequestableStep<Complete, ElectricalUploadCertificateFormModel, ElectricalSafetyDetailState>(stepConfig) {
    companion object {
        const val ROUTE_SEGMENT = "eicr-$FILE_UPLOAD_URL_SUBSTRING"
    }
}
