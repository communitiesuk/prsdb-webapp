package uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig

import org.springframework.context.MessageSource
import org.springframework.security.core.context.SecurityContextHolder
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.JourneyFrameworkComponent
import uk.gov.communities.prsdb.webapp.constants.DEPRECATED
import uk.gov.communities.prsdb.webapp.constants.ENGLAND_OR_WALES
import uk.gov.communities.prsdb.webapp.constants.enums.CharityRegulator
import uk.gov.communities.prsdb.webapp.constants.enums.OrgType
import uk.gov.communities.prsdb.webapp.exceptions.NotNullFormModelValueIsNullException.Companion.notNullValue
import uk.gov.communities.prsdb.webapp.helpers.converters.MessageKeyConverter
import uk.gov.communities.prsdb.webapp.helpers.extensions.MessageSourceExtensions.Companion.getMessageForKey
import uk.gov.communities.prsdb.webapp.journeys.Destination
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.states.LandlordRegistrationState
import uk.gov.communities.prsdb.webapp.journeys.shared.helpers.OrgCompaniesHouseDetailsHelper
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.AbstractCheckYourAnswersStep
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.AbstractCheckYourAnswersStepConfig
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.EmailFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.LeadTrusteeEmailFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.LeadTrusteeNameFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.LeadTrusteePhoneFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.NameFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.OrgCharityNumberEnglandAndWalesFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.OrgCharityNumberNorthernIrelandFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.OrgCharityNumberScotlandFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.OrgCompanyNumberFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.OrgIsRegisteredCharityFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.OrgIsRegisteredCompanyFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.OrgMainContactFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.OrgNameFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.OrgPhoneNumberFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.PhoneNumberFormModel
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.PrivacyNoticeFormModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryCardActionViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryCardViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryListRowViewModel
import uk.gov.communities.prsdb.webapp.services.LandlordRegistrationService
import uk.gov.communities.prsdb.webapp.services.SecurityContextService

@JourneyFrameworkComponent
class LandlordRegistrationCyaStepConfig(
    private val landlordRegistrationService: LandlordRegistrationService,
    private val securityContextService: SecurityContextService,
    private val messageSource: MessageSource,
    private val orgCompaniesHouseDetailsHelper: OrgCompaniesHouseDetailsHelper,
) : AbstractCheckYourAnswersStepConfig<LandlordRegistrationState>() {
    override fun chooseTemplate(state: LandlordRegistrationState) =
        if (isOrgLandlord(state)) {
            "forms/orgLandlordRegistrationCheckAnswersForm"
        } else {
            "forms/checkAnswersForm"
        }

    override fun getStepSpecificContent(state: LandlordRegistrationState): Map<String, Any?> =
        if (isOrgLandlord(state)) {
            getOrgStepContent(state)
        } else {
            getIndividualStepContent(state)
        }

    override fun afterStepDataIsAdded(state: LandlordRegistrationState) {
        if (state.isAssistedRegistration) {
            landlordRegistrationService.registerAssistedIndividualLandlord(
                name =
                    state.identityTask.nameStep.formModel
                        .notNullValue(NameFormModel::name),
                dateOfBirth =
                    state.identityTask.dateOfBirthStep.formModel
                        .toLocalDate(),
                phoneNumber = state.phoneNumberStep.formModel.notNullValue(PhoneNumberFormModel::phoneNumber),
                address = state.individualLandlordAddressTask.getAddress(),
                countryOfResidence = ENGLAND_OR_WALES,
                hasAcceptedPrivacyNotice = state.privacyNoticeStep.formModel.notNullValue(PrivacyNoticeFormModel::agreesToPrivacyNotice),
            )
            return // Roles don't need to be reloaded, so don't refresh the security context
        }

        if (isOrgLandlord(state)) {
            val org = state.orgLandlordRegistrationTask

            val organisationTypes = org.orgTypeStep.formModel.getSelectedOrgTypes()
            val isTrust = OrgType.TRUST in organisationTypes
            val isRegisteredCharity =
                org.charityTask.orgIsRegisteredCharityStep.formModel.notNullValue(
                    OrgIsRegisteredCharityFormModel::charity,
                )
            val hasCompanyNumber = isRegisteredWithCompaniesHouse(state)

            val charityRegulator =
                if (isRegisteredCharity) org.charityTask.orgCharityRegisteredWithStep.formModel.charityRegisteredWith else null

            val mainContact = org.orgMainContactStep.formModel

            val governingBodyMembers =
                if (hasCompanyNumber) {
                    emptyList()
                } else {
                    (org.orgGovBodyTask.orgGovBodyMembersTask.governingBodyMembersMap ?: emptyMap())
                        .values
                        .toList()
                }

            landlordRegistrationService.registerOrganisationLandlord(
                baseUserId = SecurityContextHolder.getContext().authentication!!.name,
                organisationTypes = organisationTypes,
                organisationHasCompanyNumber = hasCompanyNumber,
                orgIsRegisteredCharity = isRegisteredCharity,
                organisationName = org.orgNameStep.formModel.notNullValue(OrgNameFormModel::orgName),
                organisationAddress = org.orgAddressTask.getAddress(),
                organisationEmail = org.orgEmailStep.formModel.notNullValue(EmailFormModel::emailAddress),
                organisationPhoneNumber = org.orgPhoneNumberStep.formModel.notNullValue(OrgPhoneNumberFormModel::phoneNumber),
                organisationCompanyNumber =
                    if (hasCompanyNumber) {
                        org.companiesHouseTask.orgCompanyNumberStep.formModel.notNullValue(
                            OrgCompanyNumberFormModel::companyNumber,
                        )
                    } else {
                        null
                    },
                organisationCharityRegisteredWith = charityRegulator,
                organisationCharityNumber = getCharityNumber(state, charityRegulator),
                organisationLeadTrusteeName =
                    if (isTrust) {
                        org.leadTrusteeTask.leadTrusteeNameStep.formModel
                            .notNullValue(LeadTrusteeNameFormModel::name)
                    } else {
                        null
                    },
                organisationLeadTrusteeDateOfBirth =
                    if (isTrust) {
                        org.leadTrusteeTask.leadTrusteeDobStep.formModel
                            .toLocalDateOrNull()
                    } else {
                        null
                    },
                organisationLeadTrusteeEmail =
                    if (isTrust) {
                        org.leadTrusteeTask.leadTrusteeEmailStep.formModel.notNullValue(
                            LeadTrusteeEmailFormModel::emailAddress,
                        )
                    } else {
                        null
                    },
                organisationLeadTrusteePhoneNumber =
                    if (isTrust) {
                        org.leadTrusteeTask.leadTrusteePhoneStep.formModel.notNullValue(
                            LeadTrusteePhoneFormModel::phoneNumber,
                        )
                    } else {
                        null
                    },
                organisationLeadTrusteeAddress = if (isTrust) org.leadTrusteeTask.trusteeAddressTask.getAddress() else null,
                organisationMainContactName = mainContact.notNullValue(OrgMainContactFormModel::name),
                organisationMainContactEmail = mainContact.notNullValue(OrgMainContactFormModel::emailAddress),
                organisationMainContactPhoneNumber = mainContact.notNullValue(OrgMainContactFormModel::phoneNumber),
                organisationRegistrantName = state.identityTask.getName(),
                organisationRegistrantDateOfBirth = state.identityTask.getDateOfBirth(),
                organisationRegistrantEmail = state.emailStep.formModel.notNullValue(EmailFormModel::emailAddress),
                organisationRegistrantPhoneNumber = state.phoneNumberStep.formModel.notNullValue(PhoneNumberFormModel::phoneNumber),
                organisationGoverningBodyMembers = governingBodyMembers,
            )
        } else {
            landlordRegistrationService.registerIndividualLandlord(
                baseUserId = SecurityContextHolder.getContext().authentication!!.name,
                name = state.identityTask.getName(),
                email =
                    state.emailStep.formModel
                        .notNullValue(EmailFormModel::emailAddress),
                phoneNumber =
                    state.phoneNumberStep.formModel.notNullValue(
                        PhoneNumberFormModel::phoneNumber,
                    ),
                address = state.individualLandlordAddressTask.getAddress(),
                // TODO PDJB-2309: remove once the individual_country_of_residence column is dropped
                countryOfResidence = DEPRECATED,
                isVerified = state.identityTask.getIsIdentityVerified(),
                hasAcceptedPrivacyNotice = state.privacyNoticeStep.formModel.notNullValue(PrivacyNoticeFormModel::agreesToPrivacyNotice),
                // TODO PDJB-2309: remove once the individual_non_england_or_wales_address column is dropped
                nonEnglandOrWalesAddress = null,
                dateOfBirth = state.identityTask.getDateOfBirth(),
            )
        }

        securityContextService.refreshContext()
    }

    // Overrides AbstractCheckYourAnswersStepConfig, which deleted the journey
    // We don't want to delete the journey at this stage when this page is included within another journey,
    // such as accepting a joint landlord invitation
    override fun resolveNextDestination(
        state: LandlordRegistrationState,
        defaultDestination: Destination,
    ): Destination = defaultDestination

    private fun isOrgLandlord(state: LandlordRegistrationState): Boolean =
        !state.isAssistedRegistration && state.landlordTypeStep.outcome == LandlordTypeMode.ORGANISATION

    // Individual landlord content
    private fun getIndividualStepContent(state: LandlordRegistrationState): Map<String, Any?> =
        mapOf(
            "title" to "registerAsALandlord.checkAnswers.pageTitle",
            "summaryName" to "registerAsALandlord.checkAnswers.summaryName",
            "showWarning" to true,
            "submitButtonText" to "forms.buttons.confirmAndContinue",
            "insetText" to false,
            "summaryListData" to getSummaryList(state),
        )

    private fun getSummaryList(state: LandlordRegistrationState) =
        getIdentityRows(state) +
            getLandlordTypeRows(state) +
            getEmailAndPhoneRows(state) +
            getAddressRows(state)

    private fun getLandlordTypeRows(state: LandlordRegistrationState): List<SummaryListRowViewModel> =
        if (!state.isAssistedRegistration && state.landlordTypeStep.outcome == LandlordTypeMode.INDIVIDUAL) {
            listOf(
                SummaryListRowViewModel.forCheckYourAnswersPage(
                    "registerAsALandlord.checkAnswers.rowHeading.landlordType",
                    "registerAsALandlord.checkAnswers.landlordTypeValue",
                    Destination.VisitableStep(state.landlordTypeStep, state.getCyaJourneyId(state.landlordTypeStep)),
                ),
            )
        } else {
            emptyList()
        }

    private fun getIdentityRows(state: LandlordRegistrationState): List<SummaryListRowViewModel> {
        val isIdentityVerified = state.identityTask.getIsIdentityVerified()
        return listOf(
            SummaryListRowViewModel.forCheckYourAnswersPage(
                "registerAsALandlord.checkAnswers.rowHeading.name",
                state.identityTask.getName(),
                if (isIdentityVerified) {
                    Destination.Nowhere()
                } else {
                    Destination.VisitableStep(state.identityTask.nameStep, state.getCyaJourneyId(state.identityTask.nameStep))
                },
            ),
            SummaryListRowViewModel.forCheckYourAnswersPage(
                "registerAsALandlord.checkAnswers.rowHeading.dateOfBirth",
                state.identityTask.getDateOfBirth(),
                if (isIdentityVerified) {
                    Destination.Nowhere()
                } else {
                    Destination.VisitableStep(
                        state.identityTask.dateOfBirthStep,
                        state.getCyaJourneyId(state.identityTask.dateOfBirthStep),
                    )
                },
            ),
        )
    }

    private fun getEmailAndPhoneRows(state: LandlordRegistrationState): List<SummaryListRowViewModel> =
        (
            if (!state.isAssistedRegistration) {
                listOf(
                    SummaryListRowViewModel.forCheckYourAnswersPage(
                        "registerAsALandlord.checkAnswers.rowHeading.email",
                        state.emailStep.formModel
                            .notNullValue(EmailFormModel::emailAddress),
                        Destination.VisitableStep(
                            state.emailStep,
                            state.getCyaJourneyId(state.emailStep),
                        ),
                    ),
                )
            } else {
                emptyList()
            }
        ) +
            listOf(
                SummaryListRowViewModel.forCheckYourAnswersPage(
                    "registerAsALandlord.checkAnswers.rowHeading.telephoneNumber",
                    state.phoneNumberStep.formModel
                        .notNullValue(PhoneNumberFormModel::phoneNumber),
                    Destination.VisitableStep(
                        state.phoneNumberStep,
                        state.getCyaJourneyId(state.phoneNumberStep),
                    ),
                ),
            )

    private fun getAddressRows(state: LandlordRegistrationState): List<SummaryListRowViewModel> =
        listOf(
            SummaryListRowViewModel.forCheckYourAnswersPage(
                "registerAsALandlord.checkAnswers.rowHeading.homeAddress",
                state.individualLandlordAddressTask.getAddress().singleLineAddress,
                Destination.VisitableStep(
                    state.individualLandlordAddressTask.addressInUkStep,
                    state.getCyaJourneyId(state.individualLandlordAddressTask.addressInUkStep),
                ),
            ),
        )

    // Organisation landlord content

    private fun isRegisteredWithCompaniesHouse(state: LandlordRegistrationState): Boolean =
        state.orgLandlordRegistrationTask.companiesHouseTask.orgIsRegisteredCompanyStep.formModel
            .notNullValue(OrgIsRegisteredCompanyFormModel::companiesHouse)

    private fun getOrgStepContent(state: LandlordRegistrationState): Map<String, Any?> {
        val registeredWithCompaniesHouse = isRegisteredWithCompaniesHouse(state)
        return mapOf(
            "submitButtonText" to "registerAsALandlord.orgCheckAnswers.submitButton",
            "yourDetailsCard" to getYourDetailsCard(state),
            "landlordDetails" to getLandlordDetailsRows(state),
            "governingBodyMemberCards" to
                (
                    listOfNotNull(getLeadTrusteeCard(state)) +
                        if (registeredWithCompaniesHouse) emptyList() else getGovBodyMemberCards(state)
                ),
            "mainContactCard" to getMainContactCard(state),
        )
    }

    private fun getYourDetailsCard(state: LandlordRegistrationState): SummaryCardViewModel {
        val verified = state.identityTask.getIsIdentityVerified()
        val rows =
            listOf(
                SummaryListRowViewModel.forCheckYourAnswersPage(
                    "registerAsALandlord.orgCheckAnswers.yourDetails.name",
                    state.identityTask.getName(),
                    if (verified) {
                        Destination.Nowhere()
                    } else {
                        Destination.VisitableStep(state.identityTask.nameStep, state.getCyaJourneyId(state.identityTask.nameStep))
                    },
                ),
                SummaryListRowViewModel.forCheckYourAnswersPage(
                    "registerAsALandlord.orgCheckAnswers.yourDetails.dateOfBirth",
                    state.identityTask.getDateOfBirth(),
                    if (verified) {
                        Destination.Nowhere()
                    } else {
                        Destination.VisitableStep(
                            state.identityTask.dateOfBirthStep,
                            state.getCyaJourneyId(state.identityTask.dateOfBirthStep),
                        )
                    },
                ),
                SummaryListRowViewModel.forCheckYourAnswersPage(
                    "registerAsALandlord.orgCheckAnswers.yourDetails.email",
                    state.emailStep.formModel.notNullValue(EmailFormModel::emailAddress),
                    Destination.VisitableStep(
                        state.emailStep,
                        state.getCyaJourneyId(state.emailStep),
                    ),
                ),
                SummaryListRowViewModel.forCheckYourAnswersPage(
                    "registerAsALandlord.orgCheckAnswers.yourDetails.phoneNumber",
                    state.phoneNumberStep.formModel.notNullValue(PhoneNumberFormModel::phoneNumber),
                    Destination.VisitableStep(
                        state.phoneNumberStep,
                        state.getCyaJourneyId(state.phoneNumberStep),
                    ),
                ),
            )
        return SummaryCardViewModel(
            title = "registerAsALandlord.orgCheckAnswers.yourDetails.cardTitle",
            summaryList = rows,
        )
    }

    private fun getLandlordDetailsRows(state: LandlordRegistrationState): List<SummaryListRowViewModel> {
        val org = state.orgLandlordRegistrationTask

        return buildList {
            add(
                SummaryListRowViewModel.forCheckYourAnswersPage(
                    "registerAsALandlord.orgCheckAnswers.landlordDetails.landlordType",
                    "registerAsALandlord.orgCheckAnswers.landlordDetails.landlordTypeValue",
                    Destination.VisitableStep(state.landlordTypeStep, state.getCyaJourneyId(state.landlordTypeStep)),
                ),
            )
            add(
                SummaryListRowViewModel.forCheckYourAnswersPage(
                    "registerAsALandlord.orgCheckAnswers.landlordDetails.organisationName",
                    org.orgNameStep.formModel.notNullValue(OrgNameFormModel::orgName),
                    Destination.VisitableStep(org.orgNameStep, state.getCyaJourneyId(org.orgNameStep)),
                ),
            )
            add(
                SummaryListRowViewModel.forCheckYourAnswersPage(
                    "registerAsALandlord.orgCheckAnswers.landlordDetails.organisationAddress",
                    org.orgAddressTask
                        .getAddress()
                        .singleLineAddress,
                    Destination.VisitableStep(
                        org.orgAddressTask.addressInUkStep,
                        state.getCyaJourneyId(org.orgAddressTask.addressInUkStep),
                    ),
                ),
            )
            add(
                SummaryListRowViewModel.forCheckYourAnswersPage(
                    "registerAsALandlord.orgCheckAnswers.landlordDetails.organisationEmail",
                    org.orgEmailStep.formModel.notNullValue(EmailFormModel::emailAddress),
                    Destination.VisitableStep(org.orgEmailStep, state.getCyaJourneyId(org.orgEmailStep)),
                ),
            )
            add(
                SummaryListRowViewModel.forCheckYourAnswersPage(
                    "registerAsALandlord.orgCheckAnswers.landlordDetails.organisationPhone",
                    org.orgPhoneNumberStep.formModel.notNullValue(OrgPhoneNumberFormModel::phoneNumber),
                    Destination.VisitableStep(org.orgPhoneNumberStep, state.getCyaJourneyId(org.orgPhoneNumberStep)),
                ),
            )
            add(
                SummaryListRowViewModel.forCheckYourAnswersPage(
                    "registerAsALandlord.orgCheckAnswers.landlordDetails.organisationType",
                    org.orgTypeStep.formModel
                        .getSelectedOrgTypes()
                        .joinToString(", ") { messageSource.getMessageForKey(MessageKeyConverter.convert(it)) },
                    Destination.VisitableStep(org.orgTypeStep, state.getCyaJourneyId(org.orgTypeStep)),
                ),
            )

            val isRegisteredCharity =
                org.charityTask.orgIsRegisteredCharityStep.formModel.notNullValue(
                    OrgIsRegisteredCharityFormModel::charity,
                )
            add(
                SummaryListRowViewModel.forCheckYourAnswersPage(
                    "registerAsALandlord.orgCheckAnswers.landlordDetails.registeredCharity",
                    isRegisteredCharity,
                    Destination.VisitableStep(
                        org.charityTask.orgIsRegisteredCharityStep,
                        state.getCyaJourneyId(org.charityTask.orgIsRegisteredCharityStep),
                    ),
                ),
            )

            val charityRegulator =
                if (isRegisteredCharity) {
                    org.charityTask.orgCharityRegisteredWithStep.formModel.charityRegisteredWith
                } else {
                    null
                }
            val showCharityRegulator = charityRegulator != null
            val showCharityNumber = charityRegulator != null && charityRegulator != CharityRegulator.NONE

            if (showCharityRegulator) {
                add(
                    SummaryListRowViewModel.forCheckYourAnswersPage(
                        "registerAsALandlord.orgCheckAnswers.landlordDetails.charityCommission",
                        charityRegulator,
                        Destination.VisitableStep(
                            org.charityTask.orgCharityRegisteredWithStep,
                            state.getCyaJourneyId(org.charityTask.orgCharityRegisteredWithStep),
                        ),
                    ),
                )
            }
            if (showCharityNumber) {
                add(charityNumberRow(state, charityRegulator))
            }

            addAll(
                orgCompaniesHouseDetailsHelper.getCompanyDetailsRows(
                    state,
                    org.companiesHouseTask.orgIsRegisteredCompanyStep,
                    org.companiesHouseTask.orgCompanyNumberStep,
                ),
            )
        }
    }

    private fun charityNumberRow(
        state: LandlordRegistrationState,
        regulator: CharityRegulator,
    ): SummaryListRowViewModel {
        val org = state.orgLandlordRegistrationTask
        val headingKey = "registerAsALandlord.orgCheckAnswers.landlordDetails.charityNumber"
        return when (regulator) {
            CharityRegulator.ENGLAND_AND_WALES -> {
                SummaryListRowViewModel.forCheckYourAnswersPage(
                    headingKey,
                    org.charityTask.orgCharityNumberEnglandAndWalesStep.formModel.notNullValue(
                        OrgCharityNumberEnglandAndWalesFormModel::charityNumber,
                    ),
                    Destination.VisitableStep(
                        org.charityTask.orgCharityNumberEnglandAndWalesStep,
                        state.getCyaJourneyId(org.charityTask.orgCharityNumberEnglandAndWalesStep),
                    ),
                )
            }

            CharityRegulator.NORTHERN_IRELAND -> {
                SummaryListRowViewModel.forCheckYourAnswersPage(
                    headingKey,
                    org.charityTask.orgCharityNumberNorthernIrelandStep.formModel.notNullValue(
                        OrgCharityNumberNorthernIrelandFormModel::charityNumber,
                    ),
                    Destination.VisitableStep(
                        org.charityTask.orgCharityNumberNorthernIrelandStep,
                        state.getCyaJourneyId(org.charityTask.orgCharityNumberNorthernIrelandStep),
                    ),
                )
            }

            CharityRegulator.SCOTLAND -> {
                SummaryListRowViewModel.forCheckYourAnswersPage(
                    headingKey,
                    org.charityTask.orgCharityNumberScotlandStep.formModel
                        .notNullValue(OrgCharityNumberScotlandFormModel::charityNumber),
                    Destination.VisitableStep(
                        org.charityTask.orgCharityNumberScotlandStep,
                        state.getCyaJourneyId(org.charityTask.orgCharityNumberScotlandStep),
                    ),
                )
            }

            CharityRegulator.NONE -> {
                error("charityNumberRow should only be called for a regulator that issues a charity number")
            }
        }
    }

    private fun getLeadTrusteeCard(state: LandlordRegistrationState): SummaryCardViewModel? {
        val org = state.orgLandlordRegistrationTask
        if (OrgType.TRUST !in org.orgTypeStep.formModel.getSelectedOrgTypes()) {
            return null
        }
        val rows =
            listOf(
                SummaryListRowViewModel.forCheckYourAnswersPage(
                    "registerAsALandlord.orgCheckAnswers.governingBody.name",
                    org.leadTrusteeTask.leadTrusteeNameStep.formModel
                        .notNullValue(LeadTrusteeNameFormModel::name),
                    Destination.Nowhere(),
                ),
                SummaryListRowViewModel.forCheckYourAnswersPage(
                    "registerAsALandlord.orgCheckAnswers.governingBody.dateOfBirth",
                    org.leadTrusteeTask.leadTrusteeDobStep.formModel
                        .toLocalDateOrNull(),
                    Destination.Nowhere(),
                ),
                SummaryListRowViewModel.forCheckYourAnswersPage(
                    "registerAsALandlord.orgCheckAnswers.governingBody.email",
                    org.leadTrusteeTask.leadTrusteeEmailStep.formModel
                        .notNullValue(LeadTrusteeEmailFormModel::emailAddress),
                    Destination.Nowhere(),
                ),
                SummaryListRowViewModel.forCheckYourAnswersPage(
                    "registerAsALandlord.orgCheckAnswers.governingBody.phoneNumber",
                    org.leadTrusteeTask.leadTrusteePhoneStep.formModel
                        .notNullValue(LeadTrusteePhoneFormModel::phoneNumber),
                    Destination.Nowhere(),
                ),
                SummaryListRowViewModel.forCheckYourAnswersPage(
                    "registerAsALandlord.orgCheckAnswers.governingBody.address",
                    org.leadTrusteeTask.trusteeAddressTask
                        .getAddress()
                        .toMultiLineAddress()
                        .split("\n"),
                    Destination.Nowhere(),
                ),
            )
        return SummaryCardViewModel(
            title = "registerAsALandlord.orgCheckAnswers.governingBody.leadTrusteeCardTitle",
            summaryList = rows,
            actions =
                SummaryCardActionViewModel.changeAction(
                    Destination.VisitableStep(
                        org.leadTrusteeTask.leadTrusteeNameStep,
                        state.getCyaJourneyId(org.leadTrusteeTask.leadTrusteeNameStep),
                    ),
                ),
        )
    }

    private fun getGovBodyMemberCards(state: LandlordRegistrationState): List<SummaryCardViewModel> =
        orgCompaniesHouseDetailsHelper.getGovBodyMemberCards(
            state,
            state.orgLandlordRegistrationTask.orgGovBodyTask.orgGovBodyMembersTask,
        )

    private fun getMainContactCard(state: LandlordRegistrationState): SummaryCardViewModel {
        val org = state.orgLandlordRegistrationTask
        val mainContact = org.orgMainContactStep.formModel
        val rows =
            listOf(
                SummaryListRowViewModel.forCheckYourAnswersPage(
                    "registerAsALandlord.orgCheckAnswers.mainContact.name",
                    mainContact.notNullValue(OrgMainContactFormModel::name),
                    Destination.Nowhere(),
                ),
                SummaryListRowViewModel.forCheckYourAnswersPage(
                    "registerAsALandlord.orgCheckAnswers.mainContact.email",
                    mainContact.notNullValue(OrgMainContactFormModel::emailAddress),
                    Destination.Nowhere(),
                ),
                SummaryListRowViewModel.forCheckYourAnswersPage(
                    "registerAsALandlord.orgCheckAnswers.mainContact.phoneNumber",
                    mainContact.notNullValue(OrgMainContactFormModel::phoneNumber),
                    Destination.Nowhere(),
                ),
            )
        return SummaryCardViewModel(
            title = "registerAsALandlord.orgCheckAnswers.mainContact.cardTitle",
            summaryList = rows,
            actions =
                SummaryCardActionViewModel.changeAction(
                    Destination.VisitableStep(org.orgMainContactStep, state.getCyaJourneyId(org.orgMainContactStep)),
                ),
        )
    }

    private fun getCharityNumber(
        state: LandlordRegistrationState,
        charityRegulator: CharityRegulator?,
    ): String? {
        val org = state.orgLandlordRegistrationTask
        return when (charityRegulator) {
            CharityRegulator.ENGLAND_AND_WALES -> {
                org.charityTask.orgCharityNumberEnglandAndWalesStep.formModel.notNullValue(
                    OrgCharityNumberEnglandAndWalesFormModel::charityNumber,
                )
            }

            CharityRegulator.NORTHERN_IRELAND -> {
                org.charityTask.orgCharityNumberNorthernIrelandStep.formModel.notNullValue(
                    OrgCharityNumberNorthernIrelandFormModel::charityNumber,
                )
            }

            CharityRegulator.SCOTLAND -> {
                org.charityTask.orgCharityNumberScotlandStep.formModel.notNullValue(
                    OrgCharityNumberScotlandFormModel::charityNumber,
                )
            }

            CharityRegulator.NONE, null -> {
                null
            }
        }
    }
}

@JourneyFrameworkComponent
final class LandlordRegistrationCyaStep(
    stepConfig: LandlordRegistrationCyaStepConfig,
) : AbstractCheckYourAnswersStep<LandlordRegistrationState>(stepConfig)
