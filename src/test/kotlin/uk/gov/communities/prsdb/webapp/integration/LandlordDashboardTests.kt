package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.Page
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import uk.gov.communities.prsdb.webapp.constants.ACTIVE_INACTIVE
import uk.gov.communities.prsdb.webapp.constants.ACTIVE_PROPERTIES_FRAGMENT
import uk.gov.communities.prsdb.webapp.constants.DEACTIVATED_PROPERTIES_FRAGMENT
import uk.gov.communities.prsdb.webapp.constants.PROPERTY_REGISTRATION_PHASE_THREE
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BaseComponent.Companion.assertThat
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.ComplianceActionsPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.LandlordDetailsPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.LandlordIncompletePropertiesPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.OutstandingActionsPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage.Companion.assertPageIs
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyRegistrationJourneyPages.TaskListPagePropertyRegistration
import kotlin.test.Test
import kotlin.test.assertEquals

class LandlordDashboardTests : IntegrationTestWithImmutableData("data-local.sql") {
    @Test
    fun `the dashboard loads displaying the user's name and lrn`() {
        val dashboard = navigator.goToLandlordDashboard()
        assertThat(dashboard.dashboardBannerHeading).containsText("Alexander Smith")
        assertThat(dashboard.dashboardBannerSubHeading).containsText("Landlord registration number")
        assertThat(dashboard.dashboardBannerSubHeading).containsText("L-CKSQ-3SX9")
    }

    @Test
    fun `the register property buttons links to the property registration journey`(page: Page) {
        val dashboard = navigator.goToLandlordDashboard()
        dashboard.registerPropertyButton.clickAndWait()
        assertPageIs(page, TaskListPagePropertyRegistration::class)
    }

    @Test
    fun `the incomplete property details button links to the incomplete properties page`(page: Page) {
        val dashboard = navigator.goToLandlordDashboard()
        dashboard.viewIncompletePropertiesButton.clickAndWait()
        assertPageIs(page, LandlordIncompletePropertiesPage::class)
    }

    @Test
    fun `the view property records button links to property records tab on the landlord details page`(page: Page) {
        val dashboard = navigator.goToLandlordDashboard()
        dashboard.viewPropertyRecordsButton.clickAndWait()
        val detailsPage = assertPageIs(page, LandlordDetailsPage::class)
        assertEquals(ACTIVE_PROPERTIES_FRAGMENT, detailsPage.tabs.activeTabPanelId)
    }

    @Test
    fun `the view landlord record button links to the landlord details page`(page: Page) {
        val dashboard = navigator.goToLandlordDashboard()
        dashboard.viewLandlordRecordButton.clickAndWait()
        assertPageIs(page, LandlordDetailsPage::class)
    }

    @Test
    fun `the outstanding actions button links to the outstanding actions page`(page: Page) {
        val dashboard = navigator.goToLandlordDashboard()
        dashboard.outstandingActionsButton.clickAndWait()
        assertPageIs(page, OutstandingActionsPage::class)
    }

    // TODO PDJB-2006: Delete this test when the PROPERTY_REGISTRATION_PHASE_THREE flag is removed
    @Test
    fun `the compliance actions button links to the compliance actions page when PROPERTY_REGISTRATION_PHASE_THREE is disabled`(
        page: Page,
    ) {
        featureFlagManager.disableFeature(PROPERTY_REGISTRATION_PHASE_THREE)
        val dashboard = navigator.goToLandlordDashboard()
        dashboard.addComplianceInformationButton.clickAndWait()
        assertPageIs(page, ComplianceActionsPage::class)
    }

    @Nested
    inner class NotificationBanner {
        @Nested
        inner class LandlordWithoutIncompletePropertiesOrComplianceActions :
            NestedIntegrationTestWithImmutableData("data-mockuser-landlord-with-properties.sql") {
            @Test
            fun `the dashboard loads without a notification banner`() {
                val dashboard = navigator.goToLandlordDashboard()
                assertThat(dashboard.notificationBanner).isHidden()
            }
        }

        @Nested
        inner class WithOnlyIncompleteProperties :
            NestedIntegrationTestWithImmutableData("data-mockuser-landlord-with-one-incomplete-property.sql") {
            @Test
            fun `incomplete drafts alone do not show the notification banner`() {
                val dashboard = navigator.goToLandlordDashboard()
                assertThat(dashboard.notificationBanner).isHidden()
            }
        }

        @Nested
        inner class WithOnlyComplianceActions {
            @Nested
            inner class WithOne : NestedIntegrationTestWithImmutableData("data-mockuser-landlord-with-one-compliance-action.sql") {
                @Test
                fun `the notification banner loads with correct message for one outstanding action`() {
                    val dashboard = navigator.goToLandlordDashboard()
                    assertThat(dashboard.notificationBanner.content.heading)
                        .hasText("You have a property registration that still needs details or certificates. View outstanding actions.")
                    assertThat(dashboard.notificationBanner.outstandingActionsLink).isVisible()
                }
            }

            @Nested
            inner class WithMultiple : NestedIntegrationTestWithImmutableData("data-mockuser-landlord-with-compliance-actions.sql") {
                @Test
                fun `the notification banner loads with correct message for multiple outstanding actions`() {
                    val dashboard = navigator.goToLandlordDashboard()
                    assertThat(dashboard.notificationBanner.content.heading)
                        .hasText("You have 4 property registrations that still need details or certificates. View outstanding actions.")
                    assertThat(dashboard.notificationBanner.outstandingActionsLink).isVisible()
                }

                @Test
                fun `the view outstanding actions link redirects to the outstanding actions page`(page: Page) {
                    val dashboard = navigator.goToLandlordDashboard()
                    dashboard.notificationBanner.outstandingActionsLink.clickAndWait()
                    assertPageIs(page, OutstandingActionsPage::class)
                }
            }
        }

        @Nested
        inner class WithIncompletePropertiesAndComplianceActions :
            NestedIntegrationTestWithImmutableData("data-mockuser-landlord-with-incomplete-properties-and-compliance-actions.sql") {
            @Test
            fun `the notification banner excludes incomplete drafts from outstanding actions`() {
                val dashboard = navigator.goToLandlordDashboard()
                assertThat(dashboard.notificationBanner.content.heading)
                    .hasText("You have 2 property registrations that still need details or certificates. View outstanding actions.")
                // TODO PDJB-2006: Remove this assertion when the PROPERTY_REGISTRATION_PHASE_THREE flag is removed
                assertThat(dashboard.notificationBanner.incompletePropertiesLink).isHidden()
                assertThat(dashboard.notificationBanner.outstandingActionsLink).isVisible()
            }

            @Test
            fun `the view outstanding actions link redirects to the outstanding actions page`(page: Page) {
                val dashboard = navigator.goToLandlordDashboard()
                dashboard.notificationBanner.outstandingActionsLink.clickAndWait()
                assertPageIs(page, OutstandingActionsPage::class)
            }
        }

        // TODO PDJB-2006: Delete this nested class when the PROPERTY_REGISTRATION_PHASE_THREE flag is removed
        @Nested
        inner class BeforePdjb1606NotificationBanner {
            @BeforeEach
            fun disablePropertyRegistrationPhaseThree() {
                featureFlagManager.disableFeature(PROPERTY_REGISTRATION_PHASE_THREE)
            }

            @Nested
            inner class LandlordWithoutIncompletePropertiesOrComplianceActions :
                NestedIntegrationTestWithImmutableData("data-mockuser-landlord-with-properties.sql") {
                @Test
                fun `the dashboard loads without a notification banner`() {
                    val dashboard = navigator.goToLandlordDashboard()
                    assertThat(dashboard.notificationBanner).isHidden()
                }
            }

            @Nested
            inner class WithOneIncompleteProperty :
                NestedIntegrationTestWithImmutableData("data-mockuser-landlord-with-one-incomplete-property.sql") {
                @Test
                fun `the notification banner links to the incomplete properties page`(page: Page) {
                    val dashboard = navigator.goToLandlordDashboard()
                    assertThat(dashboard.notificationBanner.content.heading)
                        .hasText("You have 1 incomplete property: View incomplete property details")
                    dashboard.notificationBanner.incompletePropertiesLink.clickAndWait()
                    assertPageIs(page, LandlordIncompletePropertiesPage::class)
                }
            }

            @Nested
            inner class WithOneComplianceAction :
                NestedIntegrationTestWithImmutableData("data-mockuser-landlord-with-one-compliance-action.sql") {
                @Test
                fun `the notification banner links to the compliance actions page`(page: Page) {
                    val dashboard = navigator.goToLandlordDashboard()
                    assertThat(dashboard.notificationBanner.content.heading)
                        .hasText("You have 1 property awaiting compliance information: View compliance actions")
                    dashboard.notificationBanner.complianceActionsLink.clickAndWait()
                    assertPageIs(page, ComplianceActionsPage::class)
                }
            }

            @Nested
            inner class WithIncompletePropertiesAndComplianceActions :
                NestedIntegrationTestWithImmutableData("data-mockuser-landlord-with-incomplete-properties-and-compliance-actions.sql") {
                @Test
                fun `the notification banner shows both incomplete properties and compliance actions`() {
                    val dashboard = navigator.goToLandlordDashboard()
                    assertThat(dashboard.notificationBanner.content.heading).hasText("You have 4 outstanding property actions")
                    assertThat(dashboard.notificationBanner.content)
                        .containsText("You have 2 incomplete properties: View incomplete property details")
                    assertThat(dashboard.notificationBanner.content)
                        .containsText("You have 2 properties awaiting compliance information: View compliance actions")
                    assertThat(dashboard.notificationBanner.incompletePropertiesLink).isVisible()
                    assertThat(dashboard.notificationBanner.complianceActionsLink).isVisible()
                }
            }
        }
    }

    @Nested
    inner class InactiveLandlordNotificationBanner {
        // TODO PDJB-2149: Remove this setup when the ACTIVE_INACTIVE flag is removed
        @BeforeEach
        fun enableActiveInactiveFlag() {
            featureFlagManager.enableFeature(ACTIVE_INACTIVE)
        }

        @Nested
        inner class WithNoDeactivatedOrIncompleteProperties :
            NestedIntegrationTestWithImmutableData("data-mockuser-inactive-landlord.sql") {
            @Test
            fun `the banner shows the single sentence variant`() {
                val dashboard = navigator.goToLandlordDashboard()
                assertThat(dashboard.inactiveLandlordNotificationBanner.title).containsText("Important")
                assertThat(dashboard.inactiveLandlordNotificationBanner.content.heading)
                    .hasText("Your landlord account has been deactivated. To reactivate it, register a property.")
            }

            @Test
            fun `the register a property link goes to the property registration task list`(page: Page) {
                val dashboard = navigator.goToLandlordDashboard()
                dashboard.inactiveLandlordNotificationBanner.registerAPropertyLink.clickAndWait()
                assertPageIs(page, TaskListPagePropertyRegistration::class)
            }
        }

        @Nested
        inner class WithDeactivatedAndIncompleteProperties :
            NestedIntegrationTestWithImmutableData(
                listOf(
                    "data-mockuser-inactive-landlord.sql",
                    "data-overlay-inactive-landlord-has-deactivated-property.sql",
                    "data-overlay-inactive-landlord-has-incomplete-property.sql",
                ),
            ) {
            @Test
            fun `the banner shows all reactivation options instead of the outstanding actions banner`(page: Page) {
                val dashboard = navigator.goToLandlordDashboard()
                assertThat(dashboard.inactiveLandlordNotificationBanner.content.heading)
                    .hasText("Your landlord account has been deactivated.")
                assertThat(dashboard.inactiveLandlordNotificationBanner.content).containsText("To reactivate it:")
                assertThat(dashboard.inactiveLandlordNotificationBanner.reactivateAPropertyLink).isVisible()
                assertThat(dashboard.inactiveLandlordNotificationBanner.completeADraftLink).isVisible()
                assertThat(dashboard.inactiveLandlordNotificationBanner.registerAPropertyLink).isVisible()
                assertEquals(1, page.locator(".govuk-notification-banner").count())
            }

            @Test
            fun `the reactivate a property link goes to the landlord record properties tab`(page: Page) {
                val dashboard = navigator.goToLandlordDashboard()
                dashboard.inactiveLandlordNotificationBanner.reactivateAPropertyLink.clickAndWait()
                val detailsPage = assertPageIs(page, LandlordDetailsPage::class)
                assertEquals(DEACTIVATED_PROPERTIES_FRAGMENT, detailsPage.tabs.activeTabPanelId)
            }

            @Test
            fun `the complete a draft link goes to the incomplete properties page`(page: Page) {
                val dashboard = navigator.goToLandlordDashboard()
                dashboard.inactiveLandlordNotificationBanner.completeADraftLink.clickAndWait()
                assertPageIs(page, LandlordIncompletePropertiesPage::class)
            }
        }

        @Nested
        inner class WithOnlyIncompleteProperties :
            NestedIntegrationTestWithImmutableData(
                listOf("data-mockuser-inactive-landlord.sql", "data-overlay-inactive-landlord-has-incomplete-property.sql"),
            ) {
            @Test
            fun `the banner does not show the reactivate a property link`(page: Page) {
                val dashboard = navigator.goToLandlordDashboard()
                assertThat(dashboard.inactiveLandlordNotificationBanner.completeADraftLink).isVisible()
                assertThat(dashboard.inactiveLandlordNotificationBanner.registerAPropertyLink).isVisible()
                assertThat(dashboard.inactiveLandlordNotificationBanner.reactivateAPropertyLink).isHidden()
                assertEquals(1, page.locator(".govuk-notification-banner").count())
            }
        }

        @Nested
        inner class OrgLandlord : NestedIntegrationTestWithImmutableData("data-mockuser-inactive-org-landlord.sql") {
            @Test
            fun `the banner uses organisation copy`() {
                val dashboard = navigator.goToLandlordDashboard()
                assertThat(dashboard.inactiveLandlordNotificationBanner.content.heading)
                    .hasText("Your organisation’s landlord account has been deactivated. To reactivate it, register a property.")
            }
        }
    }
}

@WithOrgLandlordProfile
class OrgLandlordDashboardTests : IntegrationTestWithImmutableData("data-local.sql") {
    @Test
    fun `the dashboard loads displaying the organisation name and lrn`() {
        val dashboard = navigator.goToLandlordDashboard()
        assertThat(dashboard.dashboardBannerHeading).containsText("Local Organisation Landlord")
        assertThat(dashboard.dashboardBannerSubHeading).containsText("Landlord registration number")
        assertThat(dashboard.dashboardBannerSubHeading).containsText("L-CH5R-2T2J")
    }
}
