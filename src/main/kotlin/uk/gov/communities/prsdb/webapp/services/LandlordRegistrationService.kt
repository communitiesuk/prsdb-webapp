package uk.gov.communities.prsdb.webapp.services

import jakarta.transaction.Transactional
import kotlinx.datetime.toJavaLocalDate
import org.springframework.context.MessageSource
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.constants.enums.CharityRegulator
import uk.gov.communities.prsdb.webapp.constants.enums.OrgType
import uk.gov.communities.prsdb.webapp.constants.enums.OrganisationalLandlordUserRole
import uk.gov.communities.prsdb.webapp.database.entity.IndividualLandlord
import uk.gov.communities.prsdb.webapp.database.entity.Landlord
import uk.gov.communities.prsdb.webapp.database.entity.OrganisationalLandlord
import uk.gov.communities.prsdb.webapp.helpers.LandlordScheduledDeactivationDateHelper
import uk.gov.communities.prsdb.webapp.helpers.NotificationHelper.Companion.sendNotificationAndLogFailures
import uk.gov.communities.prsdb.webapp.helpers.TransactionHelper.Companion.runAfterTransactionCommits
import uk.gov.communities.prsdb.webapp.helpers.extensions.orAdsUserSentinel
import uk.gov.communities.prsdb.webapp.models.dataModels.AddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.GoverningBodyMemberDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.LetterAddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.LandlordRegistrationConfirmationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.OrganisationalLandlordRegistrationConfirmationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.AssistedLandlordRegistrationConfirmationLetter
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplateModel
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.toLetterText
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.assistedLandlordDetailsSummaryRows
import java.time.LocalDate
import java.util.UUID

@PrsdbWebService
class LandlordRegistrationService(
    private val landlordService: LandlordService,
    private val prsdbUserService: PrsdbUserService,
    private val organisationalLandlordUserService: OrganisationalLandlordUserService,
    private val organisationGoverningBodyMemberService: OrganisationGoverningBodyMemberService,
    private val registrationConfirmationSender: EmailNotificationService<LandlordRegistrationConfirmationEmail>,
    private val organisationalRegistrationConfirmationSender: EmailNotificationService<OrganisationalLandlordRegistrationConfirmationEmail>,
    private val absoluteUrlProvider: AbsoluteUrlProvider,
    private val currentUserService: CurrentUserService,
    private val confirmationService: AssistedLandlordRegistrationConfirmationService,
    private val letterNotificationService: LetterNotificationService<LetterTemplateModel>,
    private val messageSource: MessageSource,
) {
    @Transactional
    fun registerIndividualLandlord(
        baseUserId: String,
        name: String,
        email: String,
        phoneNumber: String,
        address: AddressDataModel,
        dateOfBirth: LocalDate,
        countryOfResidence: String,
        isVerified: Boolean,
        hasAcceptedPrivacyNotice: Boolean,
        nonEnglandOrWalesAddress: String? = null,
    ): IndividualLandlord {
        val landlord =
            createIndividualLandlord(
                baseUserId = baseUserId,
                name = name,
                email = email,
                phoneNumber = phoneNumber,
                address = address,
                dateOfBirth = dateOfBirth,
                countryOfResidence = countryOfResidence,
                isVerified = isVerified,
                hasAcceptedPrivacyNotice = hasAcceptedPrivacyNotice,
                nonEnglandOrWalesAddress = nonEnglandOrWalesAddress,
            )

        sendRegistrationConfirmationEmail(landlord, email)

        return landlord
    }

    private fun createIndividualLandlord(
        baseUserId: String,
        name: String,
        email: String?,
        phoneNumber: String,
        address: AddressDataModel,
        dateOfBirth: LocalDate,
        countryOfResidence: String,
        isVerified: Boolean,
        hasAcceptedPrivacyNotice: Boolean,
        nonEnglandOrWalesAddress: String? = null,
    ): IndividualLandlord {
        val baseUser = prsdbUserService.findOrCreatePrsdbUser(baseUserId)

        return landlordService.createIndividualLandlord(
            baseUser = baseUser,
            name = name,
            email = email,
            phoneNumber = phoneNumber,
            addressDataModel = address,
            countryOfResidence = countryOfResidence,
            isVerified = isVerified,
            hasAcceptedPrivacyNotice = hasAcceptedPrivacyNotice,
            nonEnglandOrWalesAddress = nonEnglandOrWalesAddress,
            dateOfBirth = dateOfBirth,
        )
    }

    @Transactional
    fun registerAssistedIndividualLandlord(
        name: String,
        phoneNumber: String,
        address: AddressDataModel,
        dateOfBirth: LocalDate,
        countryOfResidence: String,
        hasAcceptedPrivacyNotice: Boolean,
    ): IndividualLandlord {
        val landlord =
            createIndividualLandlord(
                baseUserId = "ads-ind:landlord:prsdb:${UUID.randomUUID().toString().replace("-", "")}",
                name = name,
                email = null,
                phoneNumber = phoneNumber,
                address = address,
                countryOfResidence = countryOfResidence,
                isVerified = false,
                hasAcceptedPrivacyNotice = hasAcceptedPrivacyNotice,
                dateOfBirth = dateOfBirth,
            )

        runAfterTransactionCommits {
            confirmationService.setLastLandlordRegisteredThisSession(landlord.id)
            sendNotificationAndLogFailures("the registration confirmation letter for assisted landlord ${landlord.id}") {
                letterNotificationService.sendLetter(
                    LetterAddressDataModel.fromNameAndAddress(name, address),
                    AssistedLandlordRegistrationConfirmationLetter(
                        landlordName = name,
                        lrn = RegistrationNumberDataModel.fromRegistrationNumber(landlord.registrationNumber).toString(),
                        registrationDetails =
                            assistedLandlordDetailsSummaryRows(name, dateOfBirth, phoneNumber, address).toLetterText(messageSource),
                    ),
                )
            }
        }

        return landlord
    }

    @Transactional
    fun registerOrganisationLandlord(
        baseUserId: String,
        organisationTypes: List<OrgType>,
        organisationHasCompanyNumber: Boolean,
        orgIsRegisteredCharity: Boolean,
        organisationName: String,
        organisationAddress: AddressDataModel,
        organisationEmail: String,
        organisationPhoneNumber: String,
        organisationCompanyNumber: String?,
        organisationCharityRegisteredWith: CharityRegulator?,
        organisationCharityNumber: String?,
        organisationLeadTrusteeName: String?,
        organisationLeadTrusteeDateOfBirth: LocalDate?,
        organisationLeadTrusteeEmail: String?,
        organisationLeadTrusteePhoneNumber: String?,
        organisationLeadTrusteeAddress: AddressDataModel?,
        organisationMainContactName: String,
        organisationMainContactEmail: String,
        organisationMainContactPhoneNumber: String,
        organisationRegistrantName: String,
        organisationRegistrantDateOfBirth: LocalDate,
        organisationRegistrantEmail: String,
        organisationRegistrantPhoneNumber: String,
        organisationGoverningBodyMembers: List<GoverningBodyMemberDataModel>,
    ): OrganisationalLandlord {
        val baseUser = prsdbUserService.findOrCreatePrsdbUser(baseUserId)

        val isTrust = OrgType.TRUST in organisationTypes
        val hasCharityNumber =
            orgIsRegisteredCharity && organisationCharityRegisteredWith != CharityRegulator.NONE

        val landlord =
            landlordService.createOrganisationLandlord(
                organisationName = organisationName,
                organisationAddress = organisationAddress,
                organisationEmail = organisationEmail,
                organisationPhoneNumber = organisationPhoneNumber,
                isCompany = OrgType.COMPANY in organisationTypes,
                isCharity = OrgType.CHARITY in organisationTypes,
                isTrust = isTrust,
                companyNumber = if (organisationHasCompanyNumber) organisationCompanyNumber!! else null,
                charityRegisteredWith = if (orgIsRegisteredCharity) organisationCharityRegisteredWith!! else null,
                charityNumber = if (hasCharityNumber) organisationCharityNumber!! else null,
                leadTrusteeName = if (isTrust) organisationLeadTrusteeName else null,
                leadTrusteeDateOfBirth = if (isTrust) organisationLeadTrusteeDateOfBirth else null,
                leadTrusteeEmail = if (isTrust) organisationLeadTrusteeEmail else null,
                leadTrusteePhoneNumber = if (isTrust) organisationLeadTrusteePhoneNumber else null,
                leadTrusteeAddress = if (isTrust) organisationLeadTrusteeAddress else null,
                mainContactName = organisationMainContactName,
                mainContactEmail = organisationMainContactEmail,
                mainContactPhoneNumber = organisationMainContactPhoneNumber,
                registrantName = organisationRegistrantName,
                registrantDateOfBirth = organisationRegistrantDateOfBirth,
                registrantEmail = organisationRegistrantEmail,
                registrantPhoneNumber = organisationRegistrantPhoneNumber,
            )

        organisationalLandlordUserService.createOrganisationalLandlordUser(
            landlord,
            baseUser,
            organisationRegistrantName,
            organisationRegistrantEmail,
            role = OrganisationalLandlordUserRole.ADMIN,
        )

        if (!organisationHasCompanyNumber) {
            organisationGoverningBodyMemberService.createGoverningBodyMembers(landlord, organisationGoverningBodyMembers)
        }

        sendOrganisationalRegistrationConfirmationEmail(landlord)

        return landlord
    }

    private fun sendRegistrationConfirmationEmail(
        landlord: IndividualLandlord,
        email: String,
    ) {
        registrationConfirmationSender.sendEmail(
            email,
            LandlordRegistrationConfirmationEmail(
                landlord.name,
                RegistrationNumberDataModel.fromRegistrationNumber(landlord.registrationNumber).toString(),
                absoluteUrlProvider.buildLandlordDashboardUri().toString(),
                scheduledDeactivationDate = getScheduledDeactivationDate(landlord),
            ),
        )
    }

    private fun sendOrganisationalRegistrationConfirmationEmail(landlord: OrganisationalLandlord) {
        val currentUser = currentUserService.getRegisteredUserDetails()
        // TODO PDJB-1952: Decide whether ADS users receive this notification by letter or not at all.
        organisationalRegistrationConfirmationSender.sendEmail(
            currentUser.email.orAdsUserSentinel(),
            OrganisationalLandlordRegistrationConfirmationEmail(
                registrantName = currentUser.name,
                organisationName = landlord.name,
                lrn = RegistrationNumberDataModel.fromRegistrationNumber(landlord.registrationNumber).toString(),
                prsdURL = absoluteUrlProvider.buildLandlordDashboardUri().toString(),
                scheduledDeactivationDate = getScheduledDeactivationDate(landlord),
            ),
        )
    }

    private fun getScheduledDeactivationDate(landlord: Landlord): LocalDate =
        LandlordScheduledDeactivationDateHelper.getScheduledDeactivationDateFromCreatedDate(landlord.createdDate).toJavaLocalDate()
}
