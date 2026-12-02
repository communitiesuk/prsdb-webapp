package uk.gov.communities.prsdb.webapp.application

import jakarta.transaction.Transactional
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toKotlinLocalDate
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.boot.SpringApplication
import org.springframework.context.ApplicationContext
import uk.gov.communities.prsdb.webapp.annotations.taskAnnotations.PrsdbScheduledTask
import uk.gov.communities.prsdb.webapp.annotations.taskAnnotations.PrsdbTaskService
import uk.gov.communities.prsdb.webapp.constants.INCOMPLETE_PROPERTY_AGE_WHEN_REMINDER_EMAIL_DUE_IN_DAYS
import uk.gov.communities.prsdb.webapp.exceptions.PersistentEmailSendException
import uk.gov.communities.prsdb.webapp.exceptions.TrackEmailSentException
import uk.gov.communities.prsdb.webapp.exceptions.TransientEmailSentException
import uk.gov.communities.prsdb.webapp.helpers.CompleteByDateHelper
import uk.gov.communities.prsdb.webapp.helpers.DateTimeHelper
import uk.gov.communities.prsdb.webapp.helpers.extensions.savedJourneyStateExtensions.SavedJourneyStateExtensions.Companion.getPropertyRegistrationSingleLineAddress
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.IncompletePropertyReminderEmail
import uk.gov.communities.prsdb.webapp.services.AbsoluteUrlProvider
import uk.gov.communities.prsdb.webapp.services.EmailNotificationService
import uk.gov.communities.prsdb.webapp.services.IncompletePropertiesService
import uk.gov.communities.prsdb.webapp.services.LandlordUserEmailService
import java.time.LocalDate
import kotlin.system.exitProcess

@PrsdbScheduledTask("incomplete-property-reminder-scheduled-task")
class IncompletePropertiesReminderTaskApplicationRunner(
    private val context: ApplicationContext,
    private val taskLogic: IncompletePropertiesReminderTaskLogic,
) : ApplicationRunner {
    override fun run(args: ApplicationArguments) {
        println("Executing incomplete properties reminder scheduled task")

        val failureCount = taskLogic.sendIncompletePropertyReminders()

        val exitCode = if (failureCount > 0) 1 else 0
        val code =
            SpringApplication.exit(context, { exitCode }).also {
                println("Scheduled task executed. Application will exit now.")
            }
        exitProcess(code)
    }
}

@PrsdbTaskService
class IncompletePropertiesReminderTaskLogic(
    private val emailSender: EmailNotificationService<IncompletePropertyReminderEmail>,
    private val absoluteUrlProvider: AbsoluteUrlProvider,
    private val incompletePropertiesService: IncompletePropertiesService,
    private val landlordUserEmailService: LandlordUserEmailService,
) {
    @Transactional
    fun sendIncompletePropertyReminders(): Int {
        val prsdUrl = absoluteUrlProvider.buildLandlordDashboardUri().toString()
        val cutoffDate =
            DateTimeHelper.getJavaInstantFromLocalDate(
                LocalDate.now().minusDays(INCOMPLETE_PROPERTY_AGE_WHEN_REMINDER_EMAIL_DUE_IN_DAYS.toLong()),
            )

        val pagesOfProperties =
            incompletePropertiesService.getNumberOfPagesOfIncompletePropertiesOlderThanDate(cutoffDate)

        var sentCount = 0
        var failureCount = 0

        for (page in 0..<pagesOfProperties) {
            val incompleteProperties =
                incompletePropertiesService.getIncompletePropertiesDueReminderPage(cutoffDate, page)
            val emailsByUserId =
                landlordUserEmailService.getEmailsByBaseUserId(incompleteProperties.map { it.user.id }.distinct())
            incompleteProperties.forEach { property ->
                if (!emailsByUserId.containsKey(property.user.id)) {
                    println(
                        "No email address found for the user who started incomplete property with savedJourneyStateId: " +
                            property.savedJourneyState.id,
                    )
                    failureCount++
                    return@forEach
                }
                // TODO PDJB-1952: Decide whether ADS users receive this notification by letter or not at all.
                val recipientEmail = emailsByUserId[property.user.id]
                recipientEmail?.let { email ->
                    try {
                        emailSender.sendEmail(
                            email,
                            IncompletePropertyReminderEmail(
                                singleLineAddress =
                                    property.savedJourneyState.getPropertyRegistrationSingleLineAddress(),
                                daysToComplete =
                                    LocalDate.now().toKotlinLocalDate().daysUntil(
                                        CompleteByDateHelper.getIncompletePropertyCompleteByDateFromSavedJourneyState(
                                            property.savedJourneyState,
                                        ),
                                    ),
                                prsdUrl = prsdUrl,
                            ),
                        )
                        println("Email sent for incomplete property with savedJourneyStateId: ${property.savedJourneyState.id}")

                        incompletePropertiesService.recordReminderEmailSent(property.savedJourneyState)
                        sentCount++
                    } catch (ex: PersistentEmailSendException) {
                        printMessagesForFailedTask(
                            ex,
                            "Failed to send reminder email for incomplete property with savedJourneyStateId: " +
                                "${property.savedJourneyState.id}",
                        )
                        failureCount++
                    } catch (ex: TransientEmailSentException) {
                        printMessagesForFailedTask(
                            ex,
                            "Failed to send reminder email for incomplete property with savedJourneyStateId: " +
                                "${property.savedJourneyState.id}",
                        )
                        failureCount++
                    } catch (ex: TrackEmailSentException) {
                        printMessagesForFailedTask(
                            ex,
                            "Failed to record reminder email sent for incomplete property with savedJourneyStateId: " +
                                "${property.savedJourneyState.id}",
                        )
                        failureCount++
                    }
                } ?: println(
                    "Skipping reminder for incomplete property with savedJourneyStateId: " +
                        "${property.savedJourneyState.id}: no email address",
                )
            }
        }

        println("Incomplete property reminder task complete. Emails sent: $sentCount. Failures: $failureCount.")

        return failureCount
    }

    private fun printMessagesForFailedTask(
        ex: Exception,
        statusMessage: String,
    ) {
        println(statusMessage)
        println("Exception message: ${ex.message}")
        println("Stack trace: ${ex.stackTraceToString()}")
    }
}
