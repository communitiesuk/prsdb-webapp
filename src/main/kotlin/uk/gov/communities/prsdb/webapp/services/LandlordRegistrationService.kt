package uk.gov.communities.prsdb.webapp.services

import jakarta.transaction.Transactional
import kotlinx.datetime.toJavaLocalDate
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.ACTIVE_INACTIVE
import uk.gov.communities.prsdb.webapp.constants.MULTI_USER_ORGANISATIONS
import uk.gov.communities.prsdb.webapp.constants.enums.CharityRegulator
import uk.gov.communities.prsdb.webapp.constants.enums.OrgType
import uk.gov.communities.prsdb.webapp.constants.enums.OrganisationalLandlordUserRole
import uk.gov.communities.prsdb.webapp.database.entity.IndividualLandlord
import uk.gov.communities.prsdb.webapp.database.entity.Landlord
import uk.gov.communities.prsdb.webapp.database.entity.OrganisationalLandlord
import uk.gov.communities.prsdb.webapp.helpers.LandlordScheduledDeactivationDateHelper
import uk.gov.communities.prsdb.webapp.helpers.TransactionHelper.Companion.runAfterTransactionCommits
import uk.gov.communities.prsdb.webapp.models.dataModels.AddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.GoverningBodyMemberDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.LandlordRegistrationConfirmationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.OrganisationalLandlordRegistrationConfirmationEmail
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
    private val featureFlagManager: FeatureFlagManager,
    private val confirmationService: AssistedLandlordRegistrationConfirmationService,
) {
    @Transactional
    fun registerIndividualLandlord(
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

        val landlord =
            landlordService.createIndividualLandlord(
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

        sendRegistrationConfirmationEmail(landlord)

        return landlord
    }

    @Transactional
    fun registerAssistedIndividualLandlord(
        name: String,
        phoneNumber: String,
        address: AddressDataModel,
        dateOfBirth: LocalDate,
        countryOfResidence: String,
        hasAcceptedPrivacyNotice: Boolean,
        nonEnglandOrWalesAddress: String? = null,
    ): IndividualLandlord {
        val landlord =
            registerIndividualLandlord(
                baseUserId = "ads-ind:landlord:prsdb:${UUID.randomUUID().toString().replace("-", "")}",
                name = name,
                email = null,
                phoneNumber = phoneNumber,
                address = address,
                countryOfResidence = countryOfResidence,
                isVerified = false,
                hasAcceptedPrivacyNotice = hasAcceptedPrivacyNotice,
                dateOfBirth = dateOfBirth,
                nonEnglandOrWalesAddress = nonEnglandOrWalesAddress,
            )

        runAfterTransactionCommits {
            confirmationService.setLastLandlordRegisteredThisSession(landlord.id)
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

    private fun sendRegistrationConfirmationEmail(landlord: IndividualLandlord) {
        // TODO PDJB-1952: Decide whether ADS users receive this notification by letter or not at all.
        landlord.email?.let {
            registrationConfirmationSender.sendEmail(
                it,
                LandlordRegistrationConfirmationEmail(
                    RegistrationNumberDataModel.fromRegistrationNumber(landlord.registrationNumber).toString(),
                    absoluteUrlProvider.buildLandlordDashboardUri().toString(),
                    scheduledDeactivationDate = getScheduledDeactivationDateIfActiveInactiveEnabled(landlord),
                ),
            )
        }
    }

    private fun sendOrganisationalRegistrationConfirmationEmail(landlord: OrganisationalLandlord) {
        val currentUser = currentUserService.getRegisteredUserDetails()
        // TODO PDJB-1952: Decide whether ADS users receive this notification by letter or not at all.
        currentUser.email?.let { email ->
            organisationalRegistrationConfirmationSender.sendEmail(
                email,
                OrganisationalLandlordRegistrationConfirmationEmail(
                    registrantName = currentUser.name,
                    organisationName = landlord.name,
                    lrn = RegistrationNumberDataModel.fromRegistrationNumber(landlord.registrationNumber).toString(),
                    prsdURL = absoluteUrlProvider.buildLandlordDashboardUri().toString(),
                    // TODO: PDJB-1828: Remove check when the MULTI_USER_ORGANISATIONS flag is removed
                    isMultiUserOrganisationsEnabled = featureFlagManager.checkFeature(MULTI_USER_ORGANISATIONS),
                    scheduledDeactivationDate = getScheduledDeactivationDateIfActiveInactiveEnabled(landlord),
                ),
            )
        }
    }

    // TODO PDJB-2149: Remove the ACTIVE_INACTIVE feature flag check and always return the scheduled deactivation date
    private fun getScheduledDeactivationDateIfActiveInactiveEnabled(landlord: Landlord): LocalDate? =
        if (featureFlagManager.checkFeature(ACTIVE_INACTIVE)) {
            LandlordScheduledDeactivationDateHelper.getScheduledDeactivationDateFromCreatedDate(landlord.createdDate).toJavaLocalDate()
        } else {
            null
        }
}
