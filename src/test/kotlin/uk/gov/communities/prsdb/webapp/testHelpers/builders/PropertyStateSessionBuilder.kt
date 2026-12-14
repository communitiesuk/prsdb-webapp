package uk.gov.communities.prsdb.webapp.testHelpers.builders

import kotlinx.datetime.LocalDate
import kotlinx.serialization.json.Json
import kotlinx.serialization.serializer
import org.mockito.Mockito.mock
import uk.gov.communities.prsdb.webapp.constants.enums.CorrespondenceEmailOption
import uk.gov.communities.prsdb.webapp.constants.enums.EpcExemptionReason
import uk.gov.communities.prsdb.webapp.constants.enums.FreeholderContactType
import uk.gov.communities.prsdb.webapp.constants.enums.LicensingType
import uk.gov.communities.prsdb.webapp.constants.enums.MeesExemptionReason
import uk.gov.communities.prsdb.webapp.constants.enums.OwnershipTypeBeforePdjb955
import uk.gov.communities.prsdb.webapp.constants.enums.PropertyType
import uk.gov.communities.prsdb.webapp.constants.enums.RentFrequency
import uk.gov.communities.prsdb.webapp.constants.enums.SuperiorLandlordContactType
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps.CorrespondenceEmailStep
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps.FreeholdType
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps.OwnershipKind
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps.OwnershipTypeStep
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps.PropertyRegistrationCyaStep
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps.PropertyTypeStep
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.LookupAddressStep
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.SelectAddressStep
import uk.gov.communities.prsdb.webapp.journeys.shared.tasks.CorrespondenceAddressTask
import uk.gov.communities.prsdb.webapp.models.dataModels.AddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.EpcDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.FreeholderDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.SuperiorLandlordDataModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.CheckAnswersFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.CorrespondenceEmailFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.LookupAddressFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.OwnershipTypeFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.PropertyTypeFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.SelectAddressFormModel
import uk.gov.communities.prsdb.webapp.services.LocalCouncilService
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockEpcData

class PropertyStateSessionBuilder(
    override val mockLocalCouncilService: LocalCouncilService = mock(),
) : JourneyStateSessionBuilder<PropertyStateSessionBuilder>(),
    AddressStateBuilder<PropertyStateSessionBuilder>,
    LicensingStateBuilder<PropertyStateSessionBuilder>,
    OccupancyStateBuilder<PropertyStateSessionBuilder>,
    GasSafetyStateBuilder<PropertyStateSessionBuilder>,
    ElectricalSafetyStateBuilder<PropertyStateSessionBuilder>,
    EpcStateBuilder<PropertyStateSessionBuilder>,
    JointLandlordsStateBuilder<PropertyStateSessionBuilder>,
    AssociatedPartiesStateBuilder<PropertyStateSessionBuilder>,
    WhoProvidesDetailsStateBuilder<PropertyStateSessionBuilder> {
    fun withIsAddressAlreadyRegistered(isRegistered: Boolean): PropertyStateSessionBuilder {
        additionalDataMap["isAddressAlreadyRegistered"] = Json.Default.encodeToString(serializer(), isRegistered)
        return this
    }

    fun withCheckedAnswers(): PropertyStateSessionBuilder {
        val checkAnswersFormModel = CheckAnswersFormModel()
        withSubmittedValue(PropertyRegistrationCyaStep.ROUTE_SEGMENT, checkAnswersFormModel)
        return this
    }

    fun withPropertyType(
        type: PropertyType = PropertyType.DETACHED_HOUSE,
        customType: String = "type",
    ): PropertyStateSessionBuilder {
        val propertyTypeFormModel =
            PropertyTypeFormModel().apply {
                propertyType = type
                if (type == PropertyType.OTHER) {
                    customPropertyType = customType
                }
            }
        withSubmittedValue(PropertyTypeStep.ROUTE_SEGMENT, propertyTypeFormModel)
        return this
    }

    fun withOwnershipType(ownershipType: OwnershipTypeBeforePdjb955 = OwnershipTypeBeforePdjb955.FREEHOLD): PropertyStateSessionBuilder {
        val ownershipTypeFormModel =
            OwnershipTypeFormModel().apply {
                this.ownershipType = ownershipType
            }
        withSubmittedValue(OwnershipTypeStep.ROUTE_SEGMENT, ownershipTypeFormModel)
        return this
    }

    fun withCompletedCorrespondence(
        singleLineAddress: String = "1 Fictional Road, FA1 1AA",
        houseNameOrNumber: String = "1",
        postcode: String = "FA1 1AA",
    ): PropertyStateSessionBuilder {
        withSubmittedValue(
            CorrespondenceEmailStep.ROUTE_SEGMENT,
            CorrespondenceEmailFormModel().apply { correspondenceEmailOption = CorrespondenceEmailOption.ACCOUNT_EMAIL },
        )

        val addressScope = CorrespondenceAddressTask.ROUTE_SEGMENT
        val lookupAddressFormModel =
            LookupAddressFormModel().apply {
                this.houseNameOrNumber = houseNameOrNumber
                this.postcode = postcode
            }
        withSubmittedValue("$addressScope/${LookupAddressStep.ROUTE_SEGMENT}", lookupAddressFormModel)
        additionalDataMap["$addressScope/cachedAddresses"] =
            Json.encodeToString(
                serializer(),
                listOf(AddressDataModel(singleLineAddress, localCouncilId = null, uprn = null, postcode = postcode)),
            )

        val selectAddressFormModel =
            SelectAddressFormModel().apply {
                address = singleLineAddress
            }
        withSubmittedValue("$addressScope/${SelectAddressStep.ROUTE_SEGMENT}", selectAddressFormModel)
        additionalDataMap["$addressScope/cachedSelectedAddress"] = Json.encodeToString(serializer(), singleLineAddress)

        return this
    }

    companion object {
        fun beforePropertyRegistrationSelectAddress(customLookedUpAddresses: List<AddressDataModel>? = null) =
            if (customLookedUpAddresses != null) {
                PropertyStateSessionBuilder()
                    .withLookupAddress()
                    .withCachedAddresses(customLookedUpAddresses)
            } else {
                PropertyStateSessionBuilder().withLookupAddress()
            }

        fun beforePropertyRegistrationManualAddress() = beforePropertyRegistrationSelectAddress().withManualAddressSelected()

        fun beforePropertyRegistrationSelectLocalCouncil() = beforePropertyRegistrationManualAddress().withManualAddress()

        fun beforePropertyRegistrationPropertyType() = PropertyStateSessionBuilder().withLookupAddress().withSelectedAddress()

        fun beforePropertyRegistrationCorrespondenceEmailAddress() =
            beforePropertyRegistrationPropertyType()
                .withPropertyType()
                .withBedrooms()
                .withOwnershipType()
                .withHasNoJointLandlords()
                .withOwnershipStructure()
                .withNoPropertyManager()

        fun beforePropertyRegistrationOwnershipType() =
            beforePropertyRegistrationPropertyType().withPropertyType().withCompletedCorrespondence()

        fun beforePropertyRegistrationPropertyManager() =
            beforePropertyRegistrationPropertyType()
                .withPropertyType()
                .withBedrooms()
                .withHasNoJointLandlords()
                .withOwnershipStructure()

        fun beforePropertyRegistrationLicensingType() = beforePropertyRegistrationOwnershipType().withOwnershipType()

        fun beforePropertyRegistrationOccupiedLicensingType() =
            beforePropertyRegistrationOwnershipType()
                .withBedrooms()
                .withOwnershipType()
                .withHasNoJointLandlords()
                .withOwnershipStructure()
                .withNoPropertyManager()
                .withOccupancyStatus(true)
                .withLandlordProvidesRentalDetails()

        fun beforePropertyRegistrationOccupancy() =
            beforePropertyRegistrationOwnershipType()
                .withBedrooms()
                .withOwnershipType()
                .withHasNoJointLandlords()
                .withOwnershipStructure()
                .withNoPropertyManager()

        fun beforePropertyRegistrationRentedOutSelectiveLicence() =
            beforePropertyRegistrationOccupiedLicensingType().withLicensingType(LicensingType.SELECTIVE_LICENCE)

        fun beforePropertyRegistrationRentedOutHmoMandatoryLicence() =
            beforePropertyRegistrationOccupiedLicensingType().withLicensingType(LicensingType.HMO_MANDATORY_LICENCE)

        fun beforePropertyRegistrationRentedOutHmoAdditionalLicence() =
            beforePropertyRegistrationOccupiedLicensingType().withLicensingType(LicensingType.HMO_ADDITIONAL_LICENCE)

        fun beforePropertyRegistrationHouseholds() =
            beforePropertyRegistrationLicensingType()
                .withLicensingType(LicensingType.NO_LICENSING)
                .withOccupancyStatus(true)
                .withLandlordProvidesRentalDetails()

        fun beforePropertyRegistrationPeople() = beforePropertyRegistrationHouseholds().withHouseholds()

        fun beforeTenancyDetails() =
            beforePropertyRegistrationCheckEpcAnswersProvideLaterOccupied()
                .withNoTenants()
                .withBedrooms()
                .withOccupancyStatus(true)
                .withCheckEpcAnswersComplete()
                .withLandlordProvidesRentalDetails()

        fun beforePropertyRegistrationBedrooms() = beforePropertyRegistrationPeople().withPeople()

        fun beforePropertyRegistrationRentIncludesBills() = beforePropertyRegistrationBedrooms().withBedrooms()

        fun beforePropertyRegistrationBillsIncluded() = beforePropertyRegistrationRentIncludesBills().withRentIncludesBills(true)

        fun beforePropertyRegistrationFurnished() = beforePropertyRegistrationBillsIncluded().withBillsIncluded()

        fun beforePropertyRegistrationRentFrequency() = beforePropertyRegistrationFurnished().withFurnished()

        fun beforePropertyRegistrationRentAmount(rentFrequency: RentFrequency) =
            beforePropertyRegistrationRentFrequency().withRentFrequency(
                rentFrequency,
            )

        fun beforePropertyRegistrationHasJointLandlords() = beforePropertyRegistrationRentAmount(RentFrequency.MONTHLY).withRentAmount()

        fun beforePropertyRegistrationOwnsProperty() = beforePropertyRegistrationHasJointLandlords().withHasNoJointLandlords()

        fun beforePropertyRegistrationOwnershipKind() = beforePropertyRegistrationOwnsProperty().withOwnsProperty()

        fun beforePropertyRegistrationFreeholdType(ownershipKind: OwnershipKind = OwnershipKind.FREEHOLD_ONLY) =
            beforePropertyRegistrationOwnershipKind().withOwnershipKind(ownershipKind)

        fun beforePropertyRegistrationFreeholdersInfo(isJointFreeholder: Boolean = true) =
            if (isJointFreeholder) {
                beforePropertyRegistrationFreeholdType(OwnershipKind.FREEHOLD_ONLY)
                    .withFreeholdType(FreeholdType.JOINT_TENANTS)
            } else {
                beforePropertyRegistrationOwnsProperty()
                    .withOwnsProperty()
                    .withOwnershipKind(OwnershipKind.LEASEHOLD_ONLY)
            }

        val DEFAULT_FREEHOLDERS =
            mapOf(
                1 to
                    FreeholderDataModel(
                        detailsKnown = true,
                        name = "Freeholder With Address",
                        address = AddressDataModel.fromManualAddressData("1 Freehold Street", "Freeholdtown", "FH1 1AA"),
                    ),
                2 to FreeholderDataModel(detailsKnown = true, name = "Freeholder With Email", email = "freeholder@example.com"),
                3 to FreeholderDataModel(detailsKnown = false),
            )

        fun beforePropertyRegistrationFreeholdersList(
            isJointFreeholder: Boolean = true,
            freeholders: Map<Int, FreeholderDataModel> = DEFAULT_FREEHOLDERS,
        ) = beforePropertyRegistrationFreeholdersInfo(isJointFreeholder)
            .withFreeholdersInfoComplete()
            .withFreeholders(freeholders)

        fun beforePropertyRegistrationFreeholderProvideDetails(isJointFreeholder: Boolean = true) =
            beforePropertyRegistrationFreeholdersInfo(isJointFreeholder)
                .withFreeholdersInfoComplete()

        fun beforePropertyRegistrationFreeholderName(isJointFreeholder: Boolean = true) =
            beforePropertyRegistrationFreeholderProvideDetails(isJointFreeholder)
                .withFreeholderProvideDetails()

        fun beforePropertyRegistrationFreeholderContactType(
            jointFreeholders: Boolean = true,
            freeholderName: String = "Test Freeholder",
        ) = beforePropertyRegistrationFreeholderName(jointFreeholders)
            .withFreeholderName(freeholderName)

        fun beforePropertyRegistrationFreeholderEmail(
            jointFreeholders: Boolean = true,
            freeholderName: String = "Test Freeholder",
            existingFreeholders: Map<Int, FreeholderDataModel>? = null,
        ) = beforePropertyRegistrationFreeholderContactType(jointFreeholders, freeholderName)
            .withFreeholderContactType(FreeholderContactType.EMAIL)
            .apply { if (existingFreeholders != null) withFreeholders(existingFreeholders) }

        fun beforePropertyRegistrationFreeholderAddressInUk(
            jointFreeholders: Boolean = true,
            freeholderName: String = "Test Freeholder",
        ) = beforePropertyRegistrationFreeholderContactType(jointFreeholders, freeholderName)
            .withFreeholderContactType(FreeholderContactType.POSTAL_ADDRESS)

        fun beforePropertyRegistrationFreeholderLookupAddress(
            jointFreeholders: Boolean = true,
            freeholderName: String = "Test Freeholder",
        ) = beforePropertyRegistrationFreeholderAddressInUk(jointFreeholders, freeholderName)
            .withFreeholderAddressInUk()

        fun beforePropertyRegistrationFreeholderNonUkAddress(
            jointFreeholders: Boolean = true,
            freeholderName: String = "Test Freeholder",
        ) = beforePropertyRegistrationFreeholderAddressInUk(jointFreeholders, freeholderName)
            .withFreeholderAddressInUk(addressInUk = false)

        fun beforePropertyRegistrationFreeholderSelectAddress(
            jointFreeholders: Boolean = true,
            freeholderName: String = "Test Freeholder",
        ) = beforePropertyRegistrationFreeholderLookupAddress(jointFreeholders, freeholderName)
            .withFreeholderLookupAddress()

        fun beforePropertyRegistrationFreeholderManualAddress(
            jointFreeholders: Boolean = true,
            freeholderName: String = "Test Freeholder",
        ) = beforePropertyRegistrationFreeholderLookupAddress(jointFreeholders, freeholderName)
            .withFreeholderLookupAddress()
            .withFreeholderManualAddressSelected()

        fun beforePropertyRegistrationHasSuperiorLandlords() =
            beforePropertyRegistrationFreeholdType(OwnershipKind.FREEHOLD_AND_LEASEHOLD)
                .withFreeholdType(FreeholdType.SOLE_OWNERSHIP)

        fun beforePropertyRegistrationHasSuperiorLandlordsAfterFreeholders(
            freeholders: Map<Int, FreeholderDataModel> = DEFAULT_FREEHOLDERS,
        ) = beforePropertyRegistrationFreeholdersList(isJointFreeholder = false, freeholders = freeholders)
            .withFreeholdersListComplete()

        val DEFAULT_SUPERIOR_LANDLORDS =
            mapOf(
                1 to
                    SuperiorLandlordDataModel(
                        detailsKnown = true,
                        name = "Superior Landlord With Address",
                        address = AddressDataModel.fromManualAddressData("1 Superior Street", "Superiortown", "SL1 1AA"),
                    ),
                2 to
                    SuperiorLandlordDataModel(
                        detailsKnown = true,
                        name = "Superior Landlord With Email",
                        email = "superior.landlord@example.com",
                    ),
                3 to SuperiorLandlordDataModel(detailsKnown = false),
            )

        fun beforePropertyRegistrationSuperiorLandlordProvideDetails() =
            beforePropertyRegistrationHasSuperiorLandlords()
                .withAnyoneInOwnershipChain()

        fun beforePropertyRegistrationSuperiorLandlordName() =
            beforePropertyRegistrationSuperiorLandlordProvideDetails()
                .withSuperiorLandlordProvideDetails()

        fun beforePropertyRegistrationSuperiorLandlordContactType(superiorLandlordName: String = "Test Superior Landlord") =
            beforePropertyRegistrationSuperiorLandlordName()
                .withSuperiorLandlordName(superiorLandlordName)

        fun beforePropertyRegistrationSuperiorLandlordEmail(existingSuperiorLandlords: Map<Int, SuperiorLandlordDataModel>? = null) =
            beforePropertyRegistrationSuperiorLandlordContactType()
                .withSuperiorLandlordContactType(SuperiorLandlordContactType.EMAIL)
                .apply { if (existingSuperiorLandlords != null) withSuperiorLandlords(existingSuperiorLandlords) }

        fun beforePropertyRegistrationSuperiorLandlordAddressInUk() =
            beforePropertyRegistrationSuperiorLandlordContactType()
                .withSuperiorLandlordContactType(SuperiorLandlordContactType.POSTAL_ADDRESS)

        fun beforePropertyRegistrationSuperiorLandlordLookupAddress() =
            beforePropertyRegistrationSuperiorLandlordAddressInUk()
                .withSuperiorLandlordAddressInUk()

        fun beforePropertyRegistrationSuperiorLandlordNonUkAddress() =
            beforePropertyRegistrationSuperiorLandlordAddressInUk()
                .withSuperiorLandlordAddressInUk(false)

        fun beforePropertyRegistrationSuperiorLandlordSelectAddress() =
            beforePropertyRegistrationSuperiorLandlordLookupAddress()
                .withSuperiorLandlordLookupAddress()

        fun beforePropertyRegistrationSuperiorLandlordManualAddress() =
            beforePropertyRegistrationSuperiorLandlordLookupAddress()
                .withSuperiorLandlordLookupAddress()
                .withSuperiorLandlordManualAddressSelected()

        fun beforePropertyRegistrationSuperiorLandlordsList(
            superiorLandlords: Map<Int, SuperiorLandlordDataModel> = DEFAULT_SUPERIOR_LANDLORDS,
        ) = beforePropertyRegistrationHasSuperiorLandlords()
            .withAnyoneInOwnershipChain()
            .withSuperiorLandlords(superiorLandlords)

        fun beforePropertyRegistrationInviteJointLandlords(alreadyInvitedEmails: MutableList<String>? = null) =
            if (alreadyInvitedEmails != null) {
                beforePropertyRegistrationHasJointLandlords().withHasJointLandlords(true).withInvitedJointLandlords(alreadyInvitedEmails)
            } else {
                beforePropertyRegistrationHasJointLandlords().withHasJointLandlords(true)
            }

        fun beforePropertyRegistrationHasGasSupply(propertyIsOccupied: Boolean = true) =
            beforePropertyRegistrationInviteJointLandlords()
                .withHasNoJointLandlords()
                .withOwnershipStructure()
                .withNoPropertyManager()
                .withOccupancyStatus(propertyIsOccupied)
                .apply { if (propertyIsOccupied) withLandlordProvidesRentalDetails() }

        fun beforePropertyRegistrationHasGasCert() = beforePropertyRegistrationHasGasSupply().withGasSupply()

        fun beforePropertyRegistrationGasCertIssueDate() = beforePropertyRegistrationHasGasCert().withGasCertificate()

        fun beforePropertyRegistrationUploadGasCert() = beforePropertyRegistrationGasCertIssueDate().withGasCertIssueDate()

        fun beforePropertyRegistrationCheckGasSafetyAnswersNoGasSupply() = beforePropertyRegistrationHasGasSupply().withNoGasSupply()

        fun beforePropertyRegistrationCheckGasSafetyAnswersUploadedCert() =
            beforePropertyRegistrationHasGasCert()
                .withGasCertificate()
                .withGasCertIssueDate()
                .withGasCertUploads()

        fun beforePropertyRegistrationCheckGasSafetyAnswersProvideLater() =
            beforePropertyRegistrationHasGasSupply().withProvideGasCertLaterFromGasSupply()

        fun beforePropertyRegistrationCheckGasSafetyAnswersNoCert() = beforePropertyRegistrationHasGasCert().withNoGasCertificate()

        fun beforePropertyRegistrationCheckGasSafetyAnswersCertExpired() =
            beforePropertyRegistrationHasGasCert()
                .withGasCertificate()
                .withGasCertIssueDate(issueDate = LocalDate(2020, 1, 1))
                .withGasCertUploads()
                .withGasCertExpiredAcknowledged()

        fun beforePropertyRegistrationHasElectricalCert(propertyIsOccupied: Boolean = true) =
            beforePropertyRegistrationHasGasSupply(propertyIsOccupied).withGasSafetyTaskCompletedWithNoGasSupply()

        fun beforePropertyRegistrationEicIssueDate() =
            beforePropertyRegistrationHasElectricalCert()
                .withEic()

        fun beforePropertyRegistrationEicrExpiryDate() =
            beforePropertyRegistrationHasElectricalCert()
                .withEicr()

        fun beforePropertyRegistrationCheckElectricalSafetyAnswersUploadedEic() =
            beforePropertyRegistrationHasElectricalCert()
                .withEic()
                .withEicIssueDate()
                .withEicUploads()

        fun beforePropertyRegistrationCheckElectricalSafetyAnswersUploadedEicr() =
            beforePropertyRegistrationHasElectricalCert()
                .withEicr()
                .withEicrExpiryDate()
                .withEicrUploads()

        fun beforePropertyRegistrationCheckElectricalSafetyAnswersProvideLater() =
            beforePropertyRegistrationHasElectricalCert()
                .withProvideElectricalCertLater()

        fun beforePropertyRegistrationCheckElectricalSafetyAnswersNoCert() =
            beforePropertyRegistrationHasElectricalCert()
                .withNoElectricalSafetyCertificate()

        fun beforePropertyRegistrationCheckElectricalSafetyAnswersEicExpired() =
            beforePropertyRegistrationHasElectricalCert()
                .withEic()
                .withEicIssueDate(issueDate = LocalDate(2015, 1, 1))
                .withEicUploads()
                .withEicExpiredAcknowledged()

        fun beforePropertyRegistrationCheckElectricalSafetyAnswersEicrExpired() =
            beforePropertyRegistrationHasElectricalCert()
                .withEicr()
                .withEicrExpiryDate(expiryDate = LocalDate(2020, 1, 1))
                .withEicrUploads()
                .withEicrExpiredAcknowledged()

        fun beforePropertyRegistrationHasEpc() =
            beforePropertyRegistrationHasElectricalCert()
                .withElectricalSafetyCertificateMissing()
                .withEpcNotFoundByUprn()

        fun beforePropertyRegistrationFindYourEpc(propertyIsOccupied: Boolean = true) =
            beforePropertyRegistrationHasElectricalCert()
                .withElectricalSafetyCertificateMissing()
                .withPropertyHasEpc()
                .withOccupancyStatus(propertyIsOccupied)

        fun beforePropertyRegistrationConfirmEpcDetailsRetrievedByCertificateNumber(
            epcDataModel: EpcDataModel = MockEpcData.createEpcDataModel(),
        ) = beforePropertyRegistrationFindYourEpc()
            .withFindYourEpc(epcDataModel)

        fun beforePropertyRegistrationIsEpcRequired() =
            beforePropertyRegistrationHasElectricalCert()
                .withElectricalSafetyCertificateMissing()
                .withPropertyHasNoEpc()

        fun beforePropertyRegistrationEpcExemption() = beforePropertyRegistrationIsEpcRequired().withIsEpcNotRequired()

        fun beforePropertyRegistrationConfirmEpcDetailsByUprn(epcDataModel: EpcDataModel = MockEpcData.createEpcDataModel()) =
            beforePropertyRegistrationHasElectricalCert()
                .withElectricalSafetyCertificateMissing()
                .withEpcRetrievedByUprn(epcDataModel)

        fun beforePropertyRegistrationProvideEpcLater(propertyIsOccupied: Boolean = true) =
            beforePropertyRegistrationHasElectricalCert()
                .withElectricalSafetyCertificateMissing()
                .withEpcProvideLater()
                .withOccupancyStatus(propertyIsOccupied)

        fun beforePropertyRegistrationEpcInDateAtStartOfTenancyCheck() =
            beforePropertyRegistrationHasElectricalCert()
                .withElectricalSafetyCertificateMissing()
                .withAcceptedEpcFoundByUprn(MockEpcData.createEpcDataModel(expiryDate = MockEpcData.expiryDateInThePast))
                .withOccupancyStatus(true)

        fun beforePropertyRegistrationHasMeesExemption() =
            beforePropertyRegistrationHasElectricalCert()
                .withElectricalSafetyCertificateMissing()
                .withEpcLowEnergyRating()

        fun beforePropertyRegistrationMeesExemptionReason() =
            beforePropertyRegistrationHasMeesExemption()
                .withHasMeesExemption(true)

        fun beforePropertyRegistrationEpcExpired(propertyIsOccupied: Boolean = true) =
            beforePropertyRegistrationFindYourEpc(propertyIsOccupied)
                .withEpcExpired()
                .apply { if (propertyIsOccupied) withEpcNotInDateAtStartOfTenancy() }

        fun beforePropertyRegistrationEpcMissing(propertyIsOccupied: Boolean = true) =
            beforePropertyRegistrationFindYourEpc(propertyIsOccupied)
                .withEpcMissing()

        fun beforePropertyRegistrationLowEnergyRating(propertyIsOccupied: Boolean = true) =
            beforePropertyRegistrationHasMeesExemption()
                .withHasMeesExemption(false)
                .withOccupancyStatus(propertyIsOccupied)

        fun beforePropertyRegistrationCheckEpcAnswersCompliantEpc(epcDataModel: EpcDataModel = MockEpcData.createEpcDataModel()) =
            beforePropertyRegistrationHasElectricalCert()
                .withElectricalSafetyCertificateMissing()
                .withAcceptedEpcFoundByUprn(epcDataModel)
                .withOccupancyStatus(true)

        fun beforePropertyRegistrationCheckEpcAnswersLowRatingWithExemption(
            exemptionReason: MeesExemptionReason = MeesExemptionReason.HIGH_COST,
        ) = beforePropertyRegistrationHasElectricalCert()
            .withElectricalSafetyCertificateMissing()
            .withEpcLowEnergyRating()
            .withHasMeesExemption(true)
            .withMeesExemptionReason(exemptionReason)

        fun beforePropertyRegistrationCheckEpcAnswersExpiredEpcInDateAtTenancyStart() =
            beforePropertyRegistrationHasElectricalCert()
                .withElectricalSafetyCertificateMissing()
                .withAcceptedEpcFoundByUprn(MockEpcData.createEpcDataModel(expiryDate = MockEpcData.expiryDateInThePast))
                .withOccupancyStatus(true)
                .withEpcInDateAtTenancyStart(true)

        fun beforePropertyRegistrationCheckEpcAnswersExpiredEpcLowRatingWithExemption(
            exemptionReason: MeesExemptionReason = MeesExemptionReason.HIGH_COST,
        ) = beforePropertyRegistrationHasElectricalCert()
            .withElectricalSafetyCertificateMissing()
            .withAcceptedEpcFoundByUprn(
                MockEpcData.createEpcDataModel(
                    expiryDate = MockEpcData.expiryDateInThePast,
                    energyRating = "F",
                ),
            ).withOccupancyStatus(true)
            .withEpcInDateAtTenancyStart(true)
            .withHasMeesExemption(true)
            .withMeesExemptionReason(exemptionReason)

        fun beforePropertyRegistrationCheckEpcAnswersExpiredEpcLowRatingNoExemptionOccupied() =
            beforePropertyRegistrationHasElectricalCert()
                .withElectricalSafetyCertificateMissing()
                .withAcceptedEpcFoundByUprn(
                    MockEpcData.createEpcDataModel(
                        expiryDate = MockEpcData.expiryDateInThePast,
                        energyRating = "F",
                    ),
                ).withOccupancyStatus(true)
                .withEpcInDateAtTenancyStart(true)
                .withHasMeesExemption(false)
                .withLowEnergyRatingComplete()

        fun beforePropertyRegistrationCheckEpcAnswersProvideLaterOccupied() =
            beforePropertyRegistrationHasElectricalCert()
                .withElectricalSafetyCertificateMissing()
                .withEpcProvideLater()
                .withOccupancyStatus(true)
                .withProvideEpcLaterComplete()

        fun beforePropertyRegistrationCheckEpcAnswersProvideLaterUnoccupied() =
            beforePropertyRegistrationHasElectricalCert()
                .withElectricalSafetyCertificateMissing()
                .withEpcProvideLater()
                .withOccupancyStatus(false)
                .withProvideEpcLaterComplete()

        fun beforePropertyRegistrationCheckEpcAnswersLowRatingNoExemptionOccupied() =
            beforePropertyRegistrationHasElectricalCert()
                .withElectricalSafetyCertificateMissing()
                .withEpcLowEnergyRating()
                .withHasMeesExemption(false)
                .withOccupancyStatus(true)
                .withLowEnergyRatingComplete()

        fun beforePropertyRegistrationCheckEpcAnswersLowRatingNoExemptionUnoccupied() =
            beforePropertyRegistrationHasElectricalCert()
                .withElectricalSafetyCertificateMissing()
                .withEpcLowEnergyRating()
                .withHasMeesExemption(false)
                .withOccupancyStatus(false)
                .withLowEnergyRatingComplete()

        fun beforePropertyRegistrationCheckEpcAnswersNoEpcExempt(
            exemptionReason: EpcExemptionReason = EpcExemptionReason.TEMPORARY_BUILDING,
        ) = beforePropertyRegistrationHasElectricalCert()
            .withElectricalSafetyCertificateMissing()
            .withPropertyHasNoEpc()
            .withIsEpcNotRequired()
            .withEpcExemptionReason(exemptionReason)

        fun beforePropertyRegistrationCheckEpcAnswersNoEpcOccupiedNotExempt() =
            beforePropertyRegistrationHasElectricalCert()
                .withElectricalSafetyCertificateMissing()
                .withEpcMissing()
                .withOccupancyStatus(true)
                .withEpcMissingComplete()

        fun beforePropertyRegistrationConfirmMissingCompliance() =
            beforePropertyRegistrationCheckEpcAnswersNoEpcOccupiedNotExempt()
                .withCheckEpcAnswersComplete()
                .withCheckedAnswers()

        fun beforePropertyRegistrationCheckAnswers() =
            beforePropertyRegistrationOccupancy()
                .withOccupancyStatus(false)
                .withHasNoJointLandlords()
                .withLicensingType(LicensingType.NO_LICENSING)
                .withGasSafetyTaskCompletedWithNoGasSupply()
                .withElectricalSafetyCertificateMissing()
                .withCompliantEpc()

        fun beforePropertyRegistrationCheckAnswersWithProvideTenancyDetailsLater() =
            beforePropertyRegistrationOccupancy()
                .withOccupancyStatus(true)
                .withLandlordProvidesRentalDetails()
                .withLicensingType(LicensingType.NO_LICENSING)
                .withProvideTenancyDetailsLater()
                .withBedrooms()
                .withHasNoJointLandlords()
                .withGasSafetyTaskCompletedWithNoGasSupply()
                .withElectricalSafetyCertificateMissing()
                .withCompliantEpc()

        fun beforePropertyRegistrationCheckAnswersWithSelectiveLicence() =
            beforePropertyRegistrationLicensingType()
                .withLicensing(LicensingType.SELECTIVE_LICENCE, "SL-12345")
                .withOccupancyStatus(false)
                .withBedrooms()
                .withHasNoJointLandlords()
                .withOwnershipStructure()
                .withNoPropertyManager()
                .withGasSafetyTaskCompletedWithNoGasSupply()
                .withElectricalSafetyCertificateMissing()
                .withCompliantEpc()

        fun beforePropertyRegistrationCheckAnswersDelegatedToLettingAgent() =
            beforePropertyRegistrationOwnershipType()
                .withBedrooms()
                .withOwnershipType()
                .withHasNoJointLandlords()
                .withOwnershipStructure()
                .withNoPropertyManager()
                .withOccupancyStatus(true)
                .withDelegatedToLettingAgent()

        fun beforePropertyRegistrationCheckAnswersOccupied(
            households: Int = 2,
            people: Int = 4,
            bedrooms: Int = 3,
            rentAmount: String = "400",
            billsIncluded: Boolean = true,
        ) = beforePropertyRegistrationOccupancy()
            .withTenants(
                households = households,
                people = people,
                bedrooms = bedrooms,
                rentAmount = rentAmount,
                includesBills = billsIncluded,
            ).withLandlordProvidesRentalDetails()
            .withHasNoJointLandlords()
            .withLicensingType(LicensingType.NO_LICENSING)
            .withGasSafetyTaskCompletedWithNoGasSupply()
            .withElectricalSafetyCertificateMissing()
            .withCompliantEpc()

        fun beforePropertyRegistrationCheckAnswersGasCertUploaded() =
            beforePropertyRegistrationOccupancy()
                .withOccupancyStatus(false)
                .withBedrooms()
                .withHasNoJointLandlords()
                .withLicensingType(LicensingType.NO_LICENSING)
                .withGasSafetyTaskCompletedWithUploadedCert()
                .withElectricalSafetyCertificateMissing()
                .withCompliantEpc()

        fun beforePropertyRegistrationCheckAnswersEicUploaded() =
            beforePropertyRegistrationOccupancy()
                .withOccupancyStatus(false)
                .withBedrooms()
                .withHasNoJointLandlords()
                .withLicensingType(LicensingType.NO_LICENSING)
                .withGasSafetyTaskCompletedWithNoGasSupply()
                .withEic()
                .withEicIssueDate()
                .withEicUploads()
                .withCheckElectricalSafetyAnswersComplete()
                .withPropertyHasNoEpc()
                .withIsEpcNotRequired()
                .withEpcExemptionReason(EpcExemptionReason.TEMPORARY_BUILDING)
                .withCheckEpcAnswersComplete()

        fun beforePropertyRegistrationCheckAnswersEicrUploaded() =
            beforePropertyRegistrationOccupancy()
                .withOccupancyStatus(false)
                .withBedrooms()
                .withHasNoJointLandlords()
                .withLicensingType(LicensingType.NO_LICENSING)
                .withGasSafetyTaskCompletedWithNoGasSupply()
                .withEicr()
                .withEicrExpiryDate()
                .withEicrUploads()
                .withCheckElectricalSafetyAnswersComplete()
                .withPropertyHasNoEpc()
                .withIsEpcNotRequired()
                .withEpcExemptionReason(EpcExemptionReason.TEMPORARY_BUILDING)
                .withCheckEpcAnswersComplete()

        fun beforePropertyRegistrationCheckAnswersEpcLowRatingWithExemption(
            exemptionReason: MeesExemptionReason = MeesExemptionReason.HIGH_COST,
        ) = beforePropertyRegistrationOccupancy()
            .withOccupancyStatus(false)
            .withBedrooms()
            .withHasNoJointLandlords()
            .withLicensingType(LicensingType.NO_LICENSING)
            .withGasSafetyTaskCompletedWithNoGasSupply()
            .withElectricalSafetyCertificateMissing()
            .withEpcLowEnergyRating()
            .withHasMeesExemption(true)
            .withMeesExemptionReason(exemptionReason)
            .withCheckEpcAnswersComplete()

        fun beforePropertyRegistrationCheckAnswersEpcExpiredInDateAtTenancyStart() =
            beforePropertyRegistrationOccupancy()
                .withOccupancyStatus(true)
                .withLandlordProvidesRentalDetails()
                .withProvideTenancyDetailsLater()
                .withBedrooms()
                .withHasNoJointLandlords()
                .withLicensingType(LicensingType.NO_LICENSING)
                .withGasSafetyTaskCompletedWithNoGasSupply()
                .withElectricalSafetyCertificateMissing()
                .withAcceptedEpcFoundByUprn(MockEpcData.createEpcDataModel(expiryDate = MockEpcData.expiryDateInThePast))
                .withEpcInDateAtTenancyStart(true)
                .withCheckEpcAnswersComplete()

        fun beforePropertyRegistrationCheckAnswersNoEpcExempt() =
            beforePropertyRegistrationOccupancy()
                .withOccupancyStatus(false)
                .withBedrooms()
                .withHasNoJointLandlords()
                .withLicensingType(LicensingType.NO_LICENSING)
                .withGasSafetyTaskCompletedWithNoGasSupply()
                .withElectricalSafetyCertificateMissing()
                .withPropertyHasNoEpc()
                .withIsEpcNotRequired()
                .withEpcExemptionReason(EpcExemptionReason.TEMPORARY_BUILDING)
                .withCheckEpcAnswersComplete()

        fun beforePropertyRegistrationCheckAnswersEpcFoundByCertificateNumber() =
            beforePropertyRegistrationConfirmEpcDetailsRetrievedByCertificateNumber()
                .withAcceptedEpcFoundByCertificateNumber()

        fun beforeTenancyDetailsHouseholds() = beforeTenancyDetails().withHouseholds()

        fun beforeTenancyDetailsPeople() = beforeTenancyDetailsHouseholds().withPeople()

        fun beforeTenancyDetailsBedrooms() = beforeTenancyDetailsPeople().withPeople()

        fun beforeTenancyDetailsRentIncludesBills() = beforeTenancyDetailsBedrooms().withBedrooms()

        fun beforeTenancyDetailsBillsIncluded() = beforeTenancyDetailsRentIncludesBills().withRentIncludesBills(true)

        fun beforeTenancyDetailsFurnished() = beforeTenancyDetailsBillsIncluded().withBillsIncluded()

        fun beforeTenancyDetailsRentFrequency() = beforeTenancyDetailsFurnished().withFurnished()

        fun beforeTenancyDetailsRentAmount(rentFrequency: RentFrequency) =
            beforeTenancyDetailsRentFrequency().withRentFrequency(rentFrequency)
    }
}
