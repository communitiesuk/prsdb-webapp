package uk.gov.communities.prsdb.webapp.journeys.propertyRegistration

import kotlinx.datetime.toJavaLocalDate
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebComponent
import uk.gov.communities.prsdb.webapp.constants.enums.LicensingType
import uk.gov.communities.prsdb.webapp.constants.enums.OwnershipType
import uk.gov.communities.prsdb.webapp.constants.enums.PropertyType
import uk.gov.communities.prsdb.webapp.exceptions.NotNullFormModelValueIsNullException.Companion.notNullValue
import uk.gov.communities.prsdb.webapp.journeys.UnrecoverableJourneyStateException
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.states.anyoneInOwnershipChain
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.states.getFreeholdersOrNull
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.states.getSuperiorLandlordsOrNull
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps.HasElectricalCertMode
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps.HasEpcMode
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps.HasGasSupplyMode
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps.LicensingTypeMode
import uk.gov.communities.prsdb.webapp.journeys.shared.YesOrNo
import uk.gov.communities.prsdb.webapp.models.dataModels.FreeholderDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.PropertyManagerDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.PropertyRegistrationDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.SuperiorLandlordDataModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.NewNumberOfPeopleFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.NumberOfBedroomsFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.NumberOfHouseholdsFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.OccupancyFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.PropertyManagerDetailsFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.PropertyTypeFormModel

@PrsdbWebComponent
class PropertyRegistrationDataModelFactory {
    fun fromJourneyState(state: PropertyRegistrationJourneyState): PropertyRegistrationDataModel {
        val isOccupied = state.occupied.formModel.notNullValue(OccupancyFormModel::occupied)
        val isDelegatedToLettingAgent = state.isDelegatedToLettingAgent()
        val lettingAgentEmail =
            if (isDelegatedToLettingAgent) {
                state.whoProvidesDetailsTask.lettingAgentEmailStep.formModel.emailAddress
            } else {
                null
            }
        val shouldRequireTenancyDetails = isOccupied && !state.provideTenancyDetailsLater && !isDelegatedToLettingAgent
        val billsIncludedDataModel = state.rentIncludesBillsTask.getBillsIncludedOrNull()
        val jointLandlordsTask = state.ownershipAndLandlordsTask.jointLandlordsTask
        val jointLandlordEmails: List<String>? =
            jointLandlordsTask.inviteJointLandlordsTask.invitedJointLandlordEmailsMap
                ?.values
                ?.toList()
        val markedJointLandlord = jointLandlordsTask.hasJointLandlordsStep.formModel.hasJointLandlords == true
        val ownershipType =
            state.ownershipAndLandlordsTask.ownershipStructureTask.ownershipTypeTask.ownershipType
                ?: throw UnrecoverableJourneyStateException(
                    state.journeyId,
                    "Property registration was submitted before the ownership type task was complete",
                )

        return PropertyRegistrationDataModel(
            addressModel = state.propertyDetailsTask.addressTask.getAddress(),
            propertyType =
                state.propertyDetailsTask.propertyTypeStep.formModel
                    .notNullValue(PropertyTypeFormModel::propertyType),
            customPropertyType =
                if (state.propertyDetailsTask.propertyTypeStep.formModel.propertyType == PropertyType.OTHER) {
                    state.propertyDetailsTask.propertyTypeStep.formModel.customPropertyType
                } else {
                    null
                },
            licenseType = if (isDelegatedToLettingAgent) LicensingType.PROVIDE_LATER else state.licensingTask.getLicensingType(),
            licenceNumber = state.licensingTask.getLicenceNumberOrNull() ?: "",
            ownershipType = ownershipType,
            freeholders = getFreeholders(state, ownershipType),
            superiorLandlords = getSuperiorLandlords(state, ownershipType),
            isOccupied = isOccupied,
            numberOfHouseholds =
                if (shouldRequireTenancyDetails) {
                    state.householdsAndTenantsTask.households.formModel
                        .notNullValue(NumberOfHouseholdsFormModel::numberOfHouseholds)
                        .toInt()
                } else {
                    0
                },
            numberOfPeople =
                if (shouldRequireTenancyDetails) {
                    state.householdsAndTenantsTask.tenants.formModel
                        .notNullValue(NewNumberOfPeopleFormModel::numberOfPeople)
                        .toInt()
                } else {
                    0
                },
            numBedrooms =
                state.bedrooms.formModel
                    .notNullValue(NumberOfBedroomsFormModel::numberOfBedrooms)
                    .toInt(),
            billsIncludedList = if (shouldRequireTenancyDetails) billsIncludedDataModel?.standardBillsIncludedListAsString else null,
            customBillsIncluded = if (shouldRequireTenancyDetails) billsIncludedDataModel?.customBillsIncluded else null,
            furnishedStatus = if (shouldRequireTenancyDetails) state.furnishedStatus.formModel.furnishedStatus else null,
            rentFrequency =
                if (shouldRequireTenancyDetails) {
                    state.rentFrequencyAndAmountTask.rentFrequency.formModel.rentFrequency
                } else {
                    null
                },
            customRentFrequency =
                if (shouldRequireTenancyDetails) {
                    state.rentFrequencyAndAmountTask.getCustomRentFrequencyIfSelected()
                } else {
                    null
                },
            rentAmount =
                if (shouldRequireTenancyDetails) {
                    state.rentFrequencyAndAmountTask.rentAmount.formModel.rentAmount
                        .toBigDecimal()
                } else {
                    null
                },
            jointLandlordEmails = jointLandlordEmails,
            lettingAgentEmail = lettingAgentEmail,
            markedJointLandlord = markedJointLandlord,
            hasGasSupply =
                when (state.gasSafetyTask.gasSafetyDetailsTask.hasGasSupplyStep.outcome) {
                    HasGasSupplyMode.HAS_SUPPLY -> {
                        true
                    }

                    HasGasSupplyMode.NO_SUPPLY -> {
                        false
                    }

                    HasGasSupplyMode.PROVIDE_LATER -> {
                        null
                    }

                    null -> {
                        if (isDelegatedToLettingAgent) {
                            null
                        } else {
                            throw IllegalStateException(
                                "hasGasSupply must be answered before registration unless it is delegated to a letting agent",
                            )
                        }
                    }
                },
            gasSafetyCertIssueDate =
                state.gasSafetyTask.gasSafetyDetailsTask
                    .getGasSafetyCertificateIssueDateIfReachable()
                    ?.toJavaLocalDate(),
            gasSafetyFileUploadIds = state.gasSafetyTask.gasSafetyDetailsTask.gasUploadIds,
            gasSafetyCertProvideLater =
                isDelegatedToLettingAgent ||
                    state.gasSafetyTask.gasSafetyDetailsTask.hasGasSupplyStep.outcome == HasGasSupplyMode.PROVIDE_LATER,
            electricalSafetyFileUploadIds = state.electricalSafetyTask.electricalSafetyDetailsTask.electricalUploadIds,
            eicrExpiryDate =
                state.electricalSafetyTask.electricalSafetyDetailsTask
                    .getEicrExpiryDateIfReachable()
                    ?.toJavaLocalDate(),
            eicIssueDate =
                state.electricalSafetyTask.electricalSafetyDetailsTask
                    .getEicIssueDateIfReachable()
                    ?.toJavaLocalDate(),
            // TODO PDJB-1679: Remove this argument when the legacy EIC expiry-date field is removed.
            eicExpiryDate = null,
            electricalCertType =
                state.electricalSafetyTask.electricalSafetyDetailsTask
                    .mapElectricalCertificateTypeToGlobalCertificateType(),
            electricalSafetyCertProvideLater =
                isDelegatedToLettingAgent ||
                    state.electricalSafetyTask.electricalSafetyDetailsTask
                        .hasElectricalCertStep.outcome == HasElectricalCertMode.PROVIDE_THIS_LATER,
            epcCertificateNumber =
                state.epcTask.epcDetailsTask.acceptedEpcIfStillAccepted
                    ?.certificateNumber,
            epcExpiryDate =
                state.epcTask.epcDetailsTask.acceptedEpcIfStillAccepted
                    ?.expiryDateAsJavaLocalDate,
            epcEnergyRating =
                state.epcTask.epcDetailsTask.acceptedEpcIfStillAccepted
                    ?.energyRating,
            tenancyStartedBeforeEpcExpiry =
                state.epcTask.epcDetailsTask.epcInDateAtStartOfTenancyCheckStep
                    .formModelIfReachableOrNull
                    ?.tenancyStartedBeforeExpiry,
            epcExemptionReason =
                state.epcTask.epcDetailsTask.epcExemptionStep
                    .formModelIfReachableOrNull
                    ?.exemptionReason,
            epcMeesExemptionReason =
                state.epcTask.epcDetailsTask.meesExemptionStep
                    .formModelIfReachableOrNull
                    ?.exemptionReason,
            epcProvideLater =
                isDelegatedToLettingAgent || state.epcTask.epcDetailsTask.hasEpcStep.outcome == HasEpcMode.PROVIDE_LATER,
            licenseProvideLater =
                isDelegatedToLettingAgent ||
                    state.licensingTask.licensingTypeStep.outcome == LicensingTypeMode.PROVIDE_LATER,
            tenancyProvideLater = isDelegatedToLettingAgent || state.provideTenancyDetailsLater,
            isDelegatedToLettingAgent = isDelegatedToLettingAgent,
            correspondenceEmail =
                state.correspondenceTask.correspondenceEmailStep.formModel
                    .getEmailAddress { state.loggedInLandlordEmailAtStartOfJourney },
            correspondenceAddressModel = state.correspondenceTask.addressTask.getAddress(),
            propertyManager = getPropertyManager(state),
        )
    }

    private fun getPropertyManager(state: PropertyRegistrationJourneyState): PropertyManagerDataModel? {
        val propertyManagerTask = state.ownershipAndLandlordsTask.propertyManagerTask
        val usingPropertyManager =
            propertyManagerTask.propertyManagerStep.outcome
                ?: throw UnrecoverableJourneyStateException(
                    state.journeyId,
                    "Property registration was submitted before the property manager step was answered",
                )
        if (usingPropertyManager == YesOrNo.NO) return null

        val formModel = propertyManagerTask.propertyManagerDetailsStep.formModel
        return PropertyManagerDataModel(
            name = formModel.notNullValue(PropertyManagerDetailsFormModel::name),
            email = formModel.notNullValue(PropertyManagerDetailsFormModel::emailAddress),
        )
    }

    private fun getFreeholders(
        state: PropertyRegistrationJourneyState,
        ownershipType: OwnershipType,
    ): List<FreeholderDataModel> {
        if (!ownershipType.requiresFreeholderRecords()) return emptyList()

        val freeholders =
            state.ownershipAndLandlordsTask.ownershipStructureTask.freeholdersTask
                .getFreeholdersOrNull()
                ?: throw UnrecoverableJourneyStateException(
                    state.journeyId,
                    "Property registration was submitted with an ownership type requiring freeholder records but no freeholders",
                )

        return freeholders.values.toList()
    }

    private fun getSuperiorLandlords(
        state: PropertyRegistrationJourneyState,
        ownershipType: OwnershipType,
    ): List<SuperiorLandlordDataModel> {
        if (!ownershipType.requiresSuperiorLandlordInfo()) return emptyList()

        val superiorLandlordsTask = state.ownershipAndLandlordsTask.ownershipStructureTask.superiorLandlordsTask
        val anyoneInOwnershipChain =
            superiorLandlordsTask.anyoneInOwnershipChain
                ?: throw UnrecoverableJourneyStateException(
                    state.journeyId,
                    "Property registration was submitted before the anyone in ownership chain step was answered",
                )
        if (!anyoneInOwnershipChain) return emptyList()

        val superiorLandlords =
            superiorLandlordsTask.getSuperiorLandlordsOrNull()
                ?: throw UnrecoverableJourneyStateException(
                    state.journeyId,
                    "Property registration was submitted with anyone in ownership chain answered yes but no superior landlords",
                )

        return superiorLandlords.values.toList()
    }
}
