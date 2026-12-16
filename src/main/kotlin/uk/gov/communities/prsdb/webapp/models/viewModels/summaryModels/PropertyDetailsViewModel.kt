package uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels

import org.springframework.context.MessageSource
import uk.gov.communities.prsdb.webapp.controllers.LandlordUpdateCorrespondenceAddressController
import uk.gov.communities.prsdb.webapp.controllers.LandlordUpdateCorrespondenceEmailController
import uk.gov.communities.prsdb.webapp.controllers.UpdateFreeholdersController
import uk.gov.communities.prsdb.webapp.controllers.UpdatePropertyManagerController
import uk.gov.communities.prsdb.webapp.controllers.UpdateSuperiorLandlordsController
import uk.gov.communities.prsdb.webapp.controllers.UpdateSystemOperatorPropertyNotesController
import uk.gov.communities.prsdb.webapp.database.entity.PropertyOwnership
import uk.gov.communities.prsdb.webapp.helpers.converters.MessageKeyConverter
import uk.gov.communities.prsdb.webapp.helpers.extensions.MessageSourceExtensions.Companion.getMessageForKey
import uk.gov.communities.prsdb.webapp.journeys.shared.helpers.FreeholderSummaryCardHelper
import uk.gov.communities.prsdb.webapp.journeys.shared.helpers.SuperiorLandlordSummaryCardHelper

class PropertyDetailsViewModel(
    propertyOwnership: PropertyOwnership,
    viewType: PropertyDetailsViewType = PropertyDetailsViewType.LANDLORD,
    messageSource: MessageSource,
    withSystemOperatorNotes: Boolean = false,
) : PropertyDetailsViewModelBase(
        propertyOwnership,
        viewType,
        messageSource,
    ) {
    val showTenancySection: Boolean = isOccupied

    val singleLineAddress: String = propertyOwnership.address.singleLineAddress

    val tenancyHeadingKey: String = "propertyDetails.propertyRecord.tenancy.heading"

    val peopleResponsibleTabHeadingKey: String = "propertyDetails.peopleResponsible.heading"

    val peopleResponsibleOwnershipHeadingKey: String = "propertyDetails.peopleResponsible.ownership.heading"

    val peopleResponsibleOwnershipSection: List<SummaryListRowViewModel> = ownershipAnswerRows()

    val showJointLandlordsLayout: Boolean = propertyOwnership.markedJointLandlord || propertyOwnership.landlords.size > 1

    val landlordsHeadingKey: String =
        if (showJointLandlordsLayout) {
            "propertyDetails.landlordDetails.landlordsHeading.joint"
        } else {
            "propertyDetails.landlordDetails.landlordsHeading.individual"
        }

    val showFreeholderSection: Boolean = propertyOwnership.ownershipType.requiresFreeholderRecords()

    private val freeholderHeadingType = if (propertyOwnership.ownershipType.isJointFreeholder()) "joint" else "nonJoint"

    val freeholderSectionHeadingKey: String = "registerProperty.freeholders.checkAnswers.heading.$freeholderHeadingType"

    val freeholderSectionLinkTextKey: String = "registerProperty.freeholders.checkAnswers.changeLink.$freeholderHeadingType"

    val showFreeholderSectionUpdateLink: Boolean = viewType == PropertyDetailsViewType.LANDLORD

    val unknownFreeholderBodyTextKey: String =
        if (viewType == PropertyDetailsViewType.LOCAL_COUNCIL) {
            FreeholderSummaryCardHelper.COUNCIL_UNKNOWN_FREEHOLDER_BODY_KEY
        } else {
            FreeholderSummaryCardHelper.LANDLORD_UNKNOWN_FREEHOLDER_BODY_KEY
        }

    val freeholderSectionUpdateUrl: String =
        UpdateFreeholdersController.getUpdateFreeholdersFirstStepRoute(propertyOwnership.id)

    val showSuperiorLandlordSection: Boolean = propertyOwnership.ownershipType.requiresSuperiorLandlordInfo()

    val hasSuperiorLandlords: Boolean = propertyOwnership.superiorLandlords.isNotEmpty()

    val showSuperiorLandlordSectionUpdateLink: Boolean = viewType == PropertyDetailsViewType.LANDLORD

    val unknownSuperiorLandlordBodyTextKey: String =
        if (viewType == PropertyDetailsViewType.LOCAL_COUNCIL) {
            SuperiorLandlordSummaryCardHelper.COUNCIL_UNKNOWN_SUPERIOR_LANDLORD_BODY_KEY
        } else {
            SuperiorLandlordSummaryCardHelper.LANDLORD_UNKNOWN_SUPERIOR_LANDLORD_BODY_KEY
        }

    val superiorLandlordSectionUpdateUrl: String =
        UpdateSuperiorLandlordsController.getUpdateSuperiorLandlordsFirstStepRoute(propertyOwnership.id)

    val superiorLandlordNotUsedRows: List<SummaryListRowViewModel> =
        listOf(
            rowWithViewTypeSpecificChangeLink(
                key = "registerProperty.superiorLandlords.checkAnswers.anyoneInOwnershipChain",
                // Resolves as 'No'
                value = MessageKeyConverter.convert(false),
                landlordActionLink = superiorLandlordSectionUpdateUrl,
            ),
        )

    val hasPropertyManager: Boolean = propertyOwnership.propertyManager != null

    val propertyManagerUpdateUrl: String = UpdatePropertyManagerController.getUpdatePropertyManagerFirstStepRoute(propertyOwnership.id)

    val showPropertyManagerUpdateLink: Boolean = viewType == PropertyDetailsViewType.LANDLORD

    val propertyManagerNotUsedRows: List<SummaryListRowViewModel> =
        if (!hasPropertyManager) {
            listOf(
                rowWithViewTypeSpecificChangeLink(
                    key = "registerProperty.propertyManager.usingPropertyManager.fieldSetHeading",
                    value = "registerProperty.propertyManager.usingPropertyManager.radios.no",
                    landlordActionLink = propertyManagerUpdateUrl,
                ),
            )
        } else {
            emptyList()
        }

    val registrationDetails: List<SummaryListRowViewModel> =
        mutableListOf(registrationNumberRow(), registrationDateRow()).apply {
            if (withSystemOperatorNotes) {
                addSystemOperatorNotesRow(
                    notes = propertyOwnership.systemOperatorNotes,
                    changeLink = UpdateSystemOperatorPropertyNotesController.getUpdateNotesStepPath(propertyOwnership.id),
                )
            }
        }

    val propertyDetailsSection: List<SummaryListRowViewModel> =
        listOf(addressRow(), localCouncilRow(), propertyTypeRow(), bedroomsRow())

    val correspondenceSection: List<SummaryListRowViewModel> =
        listOf(
            rowWithViewTypeSpecificChangeLink(
                key = "propertyDetails.propertyRecord.correspondence.emailAddress",
                value = propertyOwnership.correspondenceEmail,
                landlordActionLink =
                    LandlordUpdateCorrespondenceEmailController
                        .getUpdateCorrespondenceEmailFirstStepRoute(propertyOwnership.id),
            ),
            rowWithViewTypeSpecificChangeLink(
                key = "propertyDetails.propertyRecord.correspondence.address",
                value = propertyOwnership.correspondenceAddress.toMultiLineAddress().split("\n"),
                landlordActionLink =
                    LandlordUpdateCorrespondenceAddressController
                        .getUpdateCorrespondenceAddressFirstStepRoute(propertyOwnership.id),
            ),
        )

    val occupiedSection: List<SummaryListRowViewModel> =
        listOf(occupiedRow())

    val licensingSection: List<SummaryListRowViewModel> = buildLicensingSection()

    val licensingProvideLaterParagraph: String? =
        if (isLicensingProvideLater && viewType == PropertyDetailsViewType.LOCAL_COUNCIL) {
            if (hasBeenOccupiedSinceRegistration) {
                getProvideLaterDeadlineText("propertyDetails.propertyRecord.licensing.councilOccupied")
            } else {
                messageSource.getMessageForKey("propertyDetails.propertyRecord.licensing.councilNotProvided")
            }
        } else {
            null
        }

    val tenancySection: List<SummaryListRowViewModel> = buildTenancySection()

    val tenancyProvideLaterParagraph: String? =
        when {
            !showTenancySection || viewType != PropertyDetailsViewType.LOCAL_COUNCIL -> {
                null
            }

            isTenancyProvideLater && hasBeenOccupiedSinceRegistration -> {
                getProvideLaterDeadlineText("propertyDetails.propertyRecord.tenancy.councilOccupied")
            }

            isTenancyProvideLater -> {
                messageSource.getMessageForKey("propertyDetails.propertyRecord.tenancy.councilNotProvided")
            }

            else -> {
                null
            }
        }
}
