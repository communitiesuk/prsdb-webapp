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
class UploadEicStepConfig(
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

    override val certificateType = CertificateType.Eic

    override val fieldSetHeadingKey = "forms.uploadCertificate.eic.fieldSetHeading"

    override fun getUploadStep(state: ElectricalSafetyDetailState) = state.uploadEicStep

    override fun getPropertyOwnershipId(state: ElectricalSafetyDetailState) = state.propertyOwnershipId

    override fun getUploadMap(state: ElectricalSafetyDetailState) = state.eicUploadMap

    override fun setUploadMap(
        state: ElectricalSafetyDetailState,
        uploadMap: Map<Int, CertificateUpload>,
    ) {
        state.eicUploadMap = uploadMap
    }

    override fun getNextUploadMemberId(state: ElectricalSafetyDetailState) = state.getNextEicUploadMemberId()

    override fun getHighestAssignedMemberId(state: ElectricalSafetyDetailState) = state.highestAssignedEicMemberId

    override fun setHighestAssignedMemberId(
        state: ElectricalSafetyDetailState,
        memberId: Int,
    ) {
        state.highestAssignedEicMemberId = memberId
    }
}

@JourneyFrameworkComponent
final class UploadEicStep(
    stepConfig: UploadEicStepConfig,
) : RequestableStep<Complete, ElectricalUploadCertificateFormModel, ElectricalSafetyDetailState>(stepConfig) {
    companion object {
        const val ROUTE_SEGMENT = "eic-$FILE_UPLOAD_URL_SUBSTRING"
    }
}
