package uk.gov.communities.prsdb.webapp.applications

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.ConfigurableApplicationContext
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.TestPropertySource
import org.springframework.test.context.bean.override.mockito.MockitoBean
import uk.gov.communities.prsdb.webapp.PrsdbWebappApplication
import uk.gov.communities.prsdb.webapp.TestcontainersConfiguration
import uk.gov.communities.prsdb.webapp.application.DeactivateInactiveLandlordsTaskLogic
import uk.gov.communities.prsdb.webapp.application.DeactivateMissingDetailPropertiesTaskLogic
import uk.gov.communities.prsdb.webapp.application.DeleteExpiredJointLandlordInvitationsTaskLogic
import uk.gov.communities.prsdb.webapp.application.DeleteExpiredOrganisationalLandlordInvitationsTaskLogic
import uk.gov.communities.prsdb.webapp.application.DeleteIncompletePropertiesTaskLogic
import uk.gov.communities.prsdb.webapp.application.IncompletePropertiesReminderTaskLogic
import uk.gov.communities.prsdb.webapp.application.JointLandlordInvitationExpiryEmailTaskLogic
import uk.gov.communities.prsdb.webapp.application.ReconcilePaymentsTaskLogic
import uk.gov.communities.prsdb.webapp.clients.GovUkPayClient
import uk.gov.communities.prsdb.webapp.clients.OsDownloadsClient
import uk.gov.communities.prsdb.webapp.config.AuditingConfig
import uk.gov.communities.prsdb.webapp.config.ExternalHttpClientConfig
import uk.gov.communities.prsdb.webapp.config.FeatureFlagConfig
import uk.gov.communities.prsdb.webapp.config.FeatureFlipStrategyInitialiser
import uk.gov.communities.prsdb.webapp.config.GovUkPayConfig
import uk.gov.communities.prsdb.webapp.config.LocalSqsConfig
import uk.gov.communities.prsdb.webapp.config.NotifyConfig
import uk.gov.communities.prsdb.webapp.config.OsDownloadsConfig
import uk.gov.communities.prsdb.webapp.config.factories.BooleanFlipStrategyFactory
import uk.gov.communities.prsdb.webapp.config.factories.ReleaseDateFlipStrategyFactory
import uk.gov.communities.prsdb.webapp.database.audit.AuditTaskNameRecorder
import uk.gov.communities.prsdb.webapp.database.repository.LandlordSearchRepositoryImpl
import uk.gov.communities.prsdb.webapp.database.repository.PropertyOwnershipSearchRepositoryImpl
import uk.gov.communities.prsdb.webapp.local.services.NotificationDeliveryStubService
import uk.gov.communities.prsdb.webapp.services.AbsoluteUrlProvider
import uk.gov.communities.prsdb.webapp.services.DeactivationEmailService
import uk.gov.communities.prsdb.webapp.services.DeactivationService
import uk.gov.communities.prsdb.webapp.services.EmailNotificationService
import uk.gov.communities.prsdb.webapp.services.IncompletePropertiesService
import uk.gov.communities.prsdb.webapp.services.JointLandlordInvitationDeletionService
import uk.gov.communities.prsdb.webapp.services.JointLandlordInvitationExpiryEmailService
import uk.gov.communities.prsdb.webapp.services.LandlordUserEmailService
import uk.gov.communities.prsdb.webapp.services.LetterNotificationService
import uk.gov.communities.prsdb.webapp.services.LettingAgentAccessService
import uk.gov.communities.prsdb.webapp.services.NgdAddressLoader
import uk.gov.communities.prsdb.webapp.services.NotificationQueueService
import uk.gov.communities.prsdb.webapp.services.NotifyEmailDeliveryService
import uk.gov.communities.prsdb.webapp.services.NotifyIdService
import uk.gov.communities.prsdb.webapp.services.NotifyLetterDeliveryService
import uk.gov.communities.prsdb.webapp.services.OrganisationalLandlordInvitationDeletionService
import uk.gov.communities.prsdb.webapp.services.PaymentReconciliationService
import uk.gov.communities.prsdb.webapp.services.SwapToIndividualNudgeEmailService
import uk.gov.communities.prsdb.webapp.services.UserToLandlordService
import uk.gov.communities.prsdb.webapp.testHelpers.ApplicationTestHelper
import uk.gov.communities.prsdb.webapp.testHelpers.ApplicationTestHelper.Companion.simpleBeanName

@Import(TestcontainersConfiguration::class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("web-server-deactivated", "local")
// These environment variables are required for the expected beans to be created - values aren't needed
@TestPropertySource(properties = ["EMAILNOTIFICATIONS_APIKEY", "OS_API_KEY"])
class PrsdbTaskApplicationTests {
    @Autowired
    private lateinit var context: ConfigurableApplicationContext

    @MockitoBean
    lateinit var osDownloadsClient: OsDownloadsClient

    @Test
    fun `only necessary PRSDB beans are available in non web mode`() {
        val expectedBeansByName =
            listOf(
                PrsdbWebappApplication::class.simpleBeanName,
                NotificationDeliveryStubService::class.simpleBeanName,
                NotifyEmailDeliveryService::class.simpleBeanName,
                EmailNotificationService::class.simpleBeanName,
                NotifyLetterDeliveryService::class.simpleBeanName,
                LetterNotificationService::class.simpleBeanName,
                NotificationQueueService::class.simpleBeanName,
                LocalSqsConfig::class.simpleBeanName,
                NotifyConfig::class.simpleBeanName,
                AbsoluteUrlProvider::class.simpleBeanName,
                OsDownloadsConfig::class.simpleBeanName,
                NotifyIdService::class.simpleBeanName,
                TestcontainersConfiguration::class.simpleBeanName,
                NgdAddressLoader::class.simpleBeanName,
                FeatureFlagConfig::class.simpleBeanName,
                FeatureFlipStrategyInitialiser::class.simpleBeanName,
                BooleanFlipStrategyFactory::class.simpleBeanName,
                ReleaseDateFlipStrategyFactory::class.simpleBeanName,
                PropertyOwnershipSearchRepositoryImpl::class.simpleBeanName,
                LandlordSearchRepositoryImpl::class.simpleBeanName,
                IncompletePropertiesService::class.simpleBeanName,
                DeactivationService::class.simpleBeanName,
                DeactivationEmailService::class.simpleBeanName,
                LettingAgentAccessService::class.simpleBeanName,
                UserToLandlordService::class.simpleBeanName,
                AuditingConfig::class.simpleBeanName,
                AuditTaskNameRecorder::class.simpleBeanName,
                JointLandlordInvitationExpiryEmailService::class.simpleBeanName,
                JointLandlordInvitationDeletionService::class.simpleBeanName,
                SwapToIndividualNudgeEmailService::class.simpleBeanName,
                IncompletePropertiesReminderTaskLogic::class.simpleBeanName,
                DeleteIncompletePropertiesTaskLogic::class.simpleBeanName,
                DeactivateMissingDetailPropertiesTaskLogic::class.simpleBeanName,
                JointLandlordInvitationExpiryEmailTaskLogic::class.simpleBeanName,
                DeleteExpiredJointLandlordInvitationsTaskLogic::class.simpleBeanName,
                OrganisationalLandlordInvitationDeletionService::class.simpleBeanName,
                DeleteExpiredOrganisationalLandlordInvitationsTaskLogic::class.simpleBeanName,
                LandlordUserEmailService::class.simpleBeanName,
                GovUkPayConfig::class.simpleBeanName,
                ExternalHttpClientConfig::class.simpleBeanName,
                GovUkPayClient::class.simpleBeanName,
                PaymentReconciliationService::class.simpleBeanName,
                ReconcilePaymentsTaskLogic::class.simpleBeanName,
                DeactivateInactiveLandlordsTaskLogic::class.simpleBeanName,
            ).map { it.lowercase() }.toSet()

        val beanNames = ApplicationTestHelper.getAvailableBeanNames(context)

        assertEquals(expectedBeansByName, beanNames) { buildHelpfulErrorMessage(expectedBeansByName, beanNames) }
    }

    fun buildHelpfulErrorMessage(
        expectedBeans: Set<String>,
        actualBeans: Set<String>,
    ): String {
        val missingBeans = expectedBeans.filter { !actualBeans.contains(it) }
        val unexpectedBeans = actualBeans.filter { !expectedBeans.contains(it) }

        val combinedMessage =
            if (missingBeans.isNotEmpty() && unexpectedBeans.isNotEmpty()) {
                """There are beans missing that are expected and unexpected beans present in non web server mode.
                |This could be because some beans have been renamed, or there may be multiple problems that need addressing:
                """.trimMargin()
            } else {
                null
            }
        val missingBeansMessage =
            if (missingBeans.isNotEmpty()) {
                """The following beans expected for non web server mode are missing - check they haven't been changed to web only or removed (or remove them from the expected list):
                |${missingBeans.joinToString("\n- ", prefix = "- ")}
                """.trimMargin()
            } else {
                null
            }
        val unexpectedBeansMessage =
            if (unexpectedBeans.isNotEmpty()) {
                """The following beans are being created in non web server mode but have not been added to the expected list: 
                |${unexpectedBeans.joinToString("\n- ", prefix = "- ")}
                """.trimMargin()
            } else {
                null
            }

        return listOfNotNull(combinedMessage, missingBeansMessage, unexpectedBeansMessage).joinToString("\n\n")
    }
}
