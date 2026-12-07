package uk.gov.communities.prsdb.webapp.services

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.database.entity.PropertyOwnership
import uk.gov.communities.prsdb.webapp.helpers.NotificationHelper
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.JointLandlordPropertyReactivatedNotification
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyReactivationConfirmationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyRegistrationConfirmationEmail

@PrsdbWebService
class PropertyReactivationEmailService(
    private val propertyOwnershipService: PropertyOwnershipService,
    private val currentUserService: CurrentUserService,
    private val userToLandlordService: UserToLandlordService,
    private val absoluteUrlProvider: AbsoluteUrlProvider,
    private val paymentService: PaymentService,
    private val confirmationEmailSender: EmailNotificationService<PropertyReactivationConfirmationEmail>,
    private val jointLandlordNotificationSender: EmailNotificationService<JointLandlordPropertyReactivatedNotification>,
) {
    fun sendJointLandlordNotifications(propertyOwnershipId: Long) {
        val propertyOwnership = propertyOwnershipService.getPropertyOwnership(propertyOwnershipId)
        val reactivatingLandlord = userToLandlordService.getCurrentLandlordForUser()
        val propertyRecordUrl = absoluteUrlProvider.buildPropertyDetailsUri(propertyOwnershipId).toString()

        propertyOwnership.otherLandlordsTo(reactivatingLandlord).forEach { jointLandlord ->
            NotificationHelper.sendNotificationAndLogFailures(
                "the joint landlord property reactivation notification for property ownership $propertyOwnershipId" +
                    " and joint landlord ${jointLandlord.id}",
            ) {
                jointLandlordNotificationSender.sendEmailToLandlord(
                    jointLandlord,
                    JointLandlordPropertyReactivatedNotification(
                        recipientName = jointLandlord.name,
                        multiLineAddress = propertyOwnership.address.toMultiLineAddress(),
                        registrationNumber =
                            RegistrationNumberDataModel.fromRegistrationNumber(propertyOwnership.registrationNumber).toString(),
                        propertyRecordUrl = propertyRecordUrl,
                    ),
                )
            }
        }
    }

    fun sendConfirmationEmail(
        propertyOwnershipId: Long,
        landlordReactivated: Boolean,
        paymentMade: Boolean,
    ) {
        val propertyOwnership = propertyOwnershipService.getPropertyOwnership(propertyOwnershipId)
        val currentUser = currentUserService.getRegisteredUserDetails()
        val hasJointLandlords = propertyOwnership.otherLandlordsTo(userToLandlordService.getCurrentLandlordForUser()).isNotEmpty()

        // TODO PDJB-1274: Update emails to account for other users in the org
        // TODO PDJB-1952: Decide whether ADS users receive this notification by letter or not at all.
        currentUser.email?.let { email ->
            confirmationEmailSender.sendEmail(
                email,
                PropertyReactivationConfirmationEmail(
                    recipientName = currentUser.name,
                    multiLineAddress = propertyOwnership.address.toMultiLineAddress(),
                    registrationNumber =
                        RegistrationNumberDataModel.fromRegistrationNumber(
                            propertyOwnership.registrationNumber,
                        ).toString(),
                    dashboardUrl = absoluteUrlProvider.buildLandlordDashboardUri().toString(),
                    hasJointLandlords = hasJointLandlords,
                    landlordReactivated = landlordReactivated,
                    paymentDetails = if (paymentMade) getPaymentDetails(propertyOwnership) else null,
                ),
            )
        }
    }

    private fun getPaymentDetails(propertyOwnership: PropertyOwnership): PropertyRegistrationConfirmationEmail.PaymentDetails {
        val payment =
            checkNotNull(paymentService.getLatestSucceededPaymentForProperty(propertyOwnership)) {
                "No succeeded payment found for property ownership ${propertyOwnership.id}"
            }

        return PropertyRegistrationConfirmationEmail.PaymentDetails(
            amountInPence = payment.amountInPence,
            paymentDate = payment.quoteDate,
            renewalDate = propertyOwnership.renewalDate,
        )
    }
}
