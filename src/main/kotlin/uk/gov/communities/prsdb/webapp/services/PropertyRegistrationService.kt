package uk.gov.communities.prsdb.webapp.services

import jakarta.persistence.EntityExistsException
import jakarta.transaction.Transactional
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.constants.PROVIDE_LATER_DEADLINE_DAYS
import uk.gov.communities.prsdb.webapp.constants.enums.PaymentStatus
import uk.gov.communities.prsdb.webapp.database.entity.JointLandlordInvitation
import uk.gov.communities.prsdb.webapp.database.entity.Landlord
import uk.gov.communities.prsdb.webapp.database.entity.LettingAgentAccess
import uk.gov.communities.prsdb.webapp.database.entity.PropertyOwnership
import uk.gov.communities.prsdb.webapp.database.repository.PaymentRepository
import uk.gov.communities.prsdb.webapp.database.repository.PropertyOwnershipRepository
import uk.gov.communities.prsdb.webapp.helpers.DateTimeHelper
import uk.gov.communities.prsdb.webapp.helpers.NotificationHelper.Companion.sendAddedToPropertyNotifications
import uk.gov.communities.prsdb.webapp.helpers.NotificationHelper.Companion.sendNotificationAndLogFailures
import uk.gov.communities.prsdb.webapp.helpers.RenewalDateHelper
import uk.gov.communities.prsdb.webapp.helpers.TransactionHelper.Companion.runAfterTransactionCommits
import uk.gov.communities.prsdb.webapp.models.dataModels.LetterAddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.PropertyRegistrationDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyRegistrationConfirmationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplateModel
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.PropertyRegistrationConfirmationLetter
import java.time.LocalDate
import java.time.MonthDay
import java.time.format.DateTimeFormatter
import java.util.Locale

@PrsdbWebService
class PropertyRegistrationService(
    private val addressService: AddressService,
    private val licenseService: LicenseService,
    private val propertyOwnershipService: PropertyOwnershipService,
    private val propertyManagerService: PropertyManagerService,
    private val userToLandlordService: UserToLandlordService,
    private val absoluteUrlProvider: AbsoluteUrlProvider,
    private val confirmationEmailSender: EmailNotificationService<PropertyRegistrationConfirmationEmail>,
    private val propertyOwnershipRepository: PropertyOwnershipRepository,
    private val confirmationService: PropertyRegistrationConfirmationService,
    private val jointLandlordInvitationService: JointLandlordInvitationService,
    private val associatedPartyNotificationService: AssociatedPartyNotificationService,
    private val propertyComplianceService: PropertyComplianceService,
    private val lettingAgentAccessService: LettingAgentAccessService,
    private val delegateToLettingAgentEmailService: DelegateToLettingAgentEmailService,
    private val currentUserService: CurrentUserService,
    private val paymentRepository: PaymentRepository,
    private val activationService: ActivationService,
    private val confirmationLetterSender: LetterNotificationService<LetterTemplateModel>,
) {
    @Transactional
    fun registerProperty(registrationData: PropertyRegistrationDataModel): PropertyOwnership =
        with(registrationData) {
            val landlord = userToLandlordService.getCurrentLandlordForUser()
            val anniversary = landlord.anniversary ?: MonthDay.now(DateTimeHelper.UK_ZONE)

            val propertyOwnership =
                createPropertyOwnershipAndRelatedEntities(
                    registrationData,
                    landlord,
                    anniversary,
                    renewalDate ?: RenewalDateHelper.getRenewalDate(anniversary),
                )

            val landlordReactivated = !landlord.isActive
            activationService.reactivateLandlordIfInactive(landlord)

            landlord.setAnniversaryIfAbsent(anniversary)

            val lettingAgentInvitation =
                lettingAgentEmail?.let { email -> lettingAgentAccessService.createInvitation(propertyOwnership, email) }

            val jointLandlordInvitations =
                if (jointLandlordEmails.isNullOrEmpty()) {
                    emptyList()
                } else {
                    jointLandlordInvitationService.createInvitations(jointLandlordEmails, propertyOwnership, landlord)
                }

            propertyComplianceService.saveRegistrationComplianceData(
                propertyOwnership.registrationNumber.number,
                hasGasSupply,
                gasSafetyCertIssueDate,
                gasSafetyFileUploadIds,
                gasSafetyCertProvideLater = gasSafetyCertProvideLater,
                electricalSafetyFileUploadIds,
                eicrExpiryDate,
                electricalCertType,
                electricalSafetyCertProvideLater = electricalSafetyCertProvideLater,
                epcCertificateNumber,
                epcExpiryDate,
                epcEnergyRating,
                tenancyStartedBeforeEpcExpiry,
                epcExemptionReason,
                epcMeesExemptionReason,
                epcProvideLater = epcProvideLater,
                eicIssueDate = eicIssueDate,
            )

            runAfterTransactionCommits {
                confirmationService.setLastPrnRegisteredThisSession(propertyOwnership.registrationNumber.number)
                confirmationService.setLandlordReactivatedByLastRegistration(landlordReactivated)
                sendRegistrationNotifications(
                    registrationData,
                    landlord,
                    propertyOwnership,
                    lettingAgentInvitation,
                    jointLandlordInvitations,
                    landlordReactivated,
                )
            }

            propertyOwnership
        }

    private fun createPropertyOwnershipAndRelatedEntities(
        registrationData: PropertyRegistrationDataModel,
        registeringLandlord: Landlord,
        anniversary: MonthDay,
        renewalDate: LocalDate,
    ): PropertyOwnership =
        with(registrationData) {
            if (addressModel.uprn != null && propertyOwnershipRepository.existsByIsActiveTrueAndAddress_Uprn(addressModel.uprn)) {
                throw EntityExistsException("Address already registered")
            }

            val address = addressService.findOrCreateAddress(addressModel)

            val license =
                if (LicenseService.licenceShouldBeStored(licenseType)) {
                    licenseService.createLicense(licenseType, licenceNumber)
                } else {
                    null
                }

            val propertyManagerEntity =
                propertyManager?.let { propertyManagerService.createPropertyManager(it.name, it.email) }

            propertyOwnershipService.createPropertyOwnership(
                ownershipType = ownershipType,
                isOccupied = isOccupied,
                numberOfHouseholds = numberOfHouseholds,
                numberOfPeople = numberOfPeople,
                numBedrooms = numBedrooms,
                billsIncludedList = billsIncludedList,
                customBillsIncluded = customBillsIncluded,
                furnishedStatus = furnishedStatus,
                rentFrequency = rentFrequency,
                customRentFrequency = customRentFrequency,
                rentAmount = rentAmount,
                registeringLandlord = registeringLandlord,
                anniversary = anniversary,
                renewalDate = renewalDate,
                propertyBuildType = propertyType,
                customPropertyType = customPropertyType,
                markedJointLandlord = markedJointLandlord,
                tenancyProvideLater = tenancyProvideLater,
                address = address,
                license = license,
                licenseProvideLater = licenseProvideLater,
                correspondenceEmail = correspondenceEmail,
                correspondenceAddressModel = correspondenceAddressModel,
                freeholders = freeholders,
                superiorLandlords = superiorLandlords,
                propertyManager = propertyManagerEntity,
            )
        }

    private fun sendRegistrationNotifications(
        registrationData: PropertyRegistrationDataModel,
        landlord: Landlord,
        propertyOwnership: PropertyOwnership,
        lettingAgentInvitation: LettingAgentAccess?,
        jointLandlordInvitations: List<JointLandlordInvitation>,
        landlordReactivated: Boolean,
    ) {
        sendNotificationAndLogFailures(
            "the property registration confirmation email or letter for property ownership ${propertyOwnership.id}",
        ) {
            sendConfirmation(registrationData, propertyOwnership, landlordReactivated)
        }

        sendAddedToPropertyNotifications("freeholder", registrationData.freeholders, propertyOwnership.id) { freeholder ->
            associatedPartyNotificationService.sendNotificationToFreeholderAddedToProperty(freeholder, propertyOwnership)
        }

        sendAddedToPropertyNotifications(
            "superior landlord",
            registrationData.superiorLandlords,
            propertyOwnership.id,
        ) { superiorLandlord ->
            associatedPartyNotificationService.sendNotificationToSuperiorLandlordAddedToProperty(superiorLandlord, propertyOwnership)
        }

        registrationData.propertyManager?.let { propertyManager ->
            sendNotificationAndLogFailures(
                "the property manager added-to-property notification for property ownership ${propertyOwnership.id}",
            ) {
                associatedPartyNotificationService.sendNotificationToPropertyManagerAddedToProperty(propertyManager, propertyOwnership)
            }
        }

        lettingAgentInvitation?.let { invitation ->
            sendNotificationAndLogFailures("the letting agent invitation email for property ownership ${propertyOwnership.id}") {
                sendLettingAgentInvitationEmail(invitation)
            }
        }

        jointLandlordInvitations.forEach { invitation ->
            sendNotificationAndLogFailures("the joint landlord invitation email for property ownership ${propertyOwnership.id}") {
                jointLandlordInvitationService.sendInvitationEmail(invitation)
            }
        }

        if (jointLandlordInvitations.isNotEmpty()) {
            sendNotificationAndLogFailures(
                "the joint landlord invitation confirmation emails for property ownership ${propertyOwnership.id}",
            ) {
                jointLandlordInvitationService.sendInvitationConfirmationEmails(
                    jointLandlordInvitations.map { it.invitedEmail },
                    propertyOwnership,
                    landlord,
                )
            }
        }
    }

    private fun sendConfirmation(
        registrationData: PropertyRegistrationDataModel,
        propertyOwnership: PropertyOwnership,
        landlordReactivated: Boolean,
    ) {
        val currentUser = currentUserService.getRegisteredUserDetails()
        val email = currentUser.email
        if (email == null) {
            sendConfirmationLetter(registrationData, propertyOwnership, currentUser)
        } else {
            sendConfirmationEmail(registrationData, propertyOwnership, landlordReactivated, currentUser.name, email)
        }
    }

    private fun sendConfirmationEmail(
        registrationData: PropertyRegistrationDataModel,
        propertyOwnership: PropertyOwnership,
        landlordReactivated: Boolean,
        recipientName: String,
        recipientEmail: String,
    ) = with(registrationData) {
        // TODO PDJB-2415: For organisational landlords, also send this email to the organisation's contact email address
        // TODO PDJB-1274: For organisational landlords, also send this email to all organisation admins
        confirmationEmailSender.sendEmail(
            recipientEmail,
            PropertyRegistrationConfirmationEmail(
                recipientName = recipientName,
                singleLineAddress = propertyOwnership.address.singleLineAddress,
                multiLineAddress = propertyOwnership.address.toMultiLineAddress(),
                prn =
                    RegistrationNumberDataModel
                        .fromRegistrationNumber(propertyOwnership.registrationNumber)
                        .toString(),
                propertyUrl = absoluteUrlProvider.buildPropertyDetailsUri(propertyOwnership.id).toString(),
                isOccupied = propertyOwnership.isOccupied,
                provideLaterDeadline = propertyOwnership.provideLaterDeadline,
                jointLandlordEmails = jointLandlordEmails,
                isDelegatedToLettingAgent = isDelegatedToLettingAgent,
                licenseProvideLater = licenseProvideLater,
                gasSafetyCertProvideLater = gasSafetyCertProvideLater,
                electricalSafetyCertProvideLater = electricalSafetyCertProvideLater,
                epcProvideLater = epcProvideLater,
                tenancyProvideLater = tenancyProvideLater,
                landlordReactivated = landlordReactivated,
                paymentDetails = getPaymentDetails(propertyOwnership),
            ),
        )
    }

    // ADS users have no email address, so they're posted the details they entered instead
    private fun sendConfirmationLetter(
        registrationData: PropertyRegistrationDataModel,
        propertyOwnership: PropertyOwnership,
        currentUser: CurrentUserService.RegisteredUserDetails,
    ) {
        val postalAddress = checkNotNull(currentUser.address) { "The current user has no email address or postal address" }
        val registrationDetails =
            checkNotNull(registrationData.confirmationLetterDetails) {
                "No confirmation letter details for property ownership ${propertyOwnership.id}"
            }
        confirmationLetterSender.sendLetter(
            LetterAddressDataModel.fromNameAndAddress(currentUser.name, postalAddress),
            PropertyRegistrationConfirmationLetter(
                recipientName = currentUser.name,
                propertyAddress = propertyOwnership.address.toMultiLineAddress(),
                prn = RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber).toString(),
                registrationDetails = registrationDetails,
                paymentDetails = getPaymentDetails(propertyOwnership),
            ),
        )
    }

    private fun getPaymentDetails(propertyOwnership: PropertyOwnership): PropertyRegistrationConfirmationEmail.PaymentDetails {
        val payment =
            checkNotNull(
                paymentRepository.findFirstByAssociatedPropertyAndStatusOrderByPaymentCreatedAtDesc(
                    propertyOwnership,
                    PaymentStatus.SUCCEEDED,
                ),
            ) { "No succeeded payment found for property ownership ${propertyOwnership.id}" }

        return PropertyRegistrationConfirmationEmail.PaymentDetails(
            amountInPence = payment.amountInPence,
            paymentDate = payment.quoteDate,
            renewalDate = propertyOwnership.renewalDate,
        )
    }

    private fun sendLettingAgentInvitationEmail(invitation: LettingAgentAccess) {
        val deadlineDate =
            LocalDate.now().plusDays(PROVIDE_LATER_DEADLINE_DAYS.toLong()).format(
                DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.UK),
            )
        delegateToLettingAgentEmailService.sendDelegationEmailToLettingAgent(
            invitation.propertyOwnership,
            invitation.invitedEmail,
            deadlineDate,
            invitationToken = invitation.token,
        )
    }
}
