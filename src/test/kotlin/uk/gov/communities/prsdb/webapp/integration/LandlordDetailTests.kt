package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import uk.gov.communities.prsdb.webapp.constants.ACTIVE_INACTIVE
import uk.gov.communities.prsdb.webapp.constants.ACTIVE_PROPERTIES_FRAGMENT
import uk.gov.communities.prsdb.webapp.constants.DEACTIVATED_PROPERTIES_FRAGMENT
import uk.gov.communities.prsdb.webapp.constants.PERSONAL_DETAILS_FRAGMENT
import uk.gov.communities.prsdb.webapp.constants.REGISTERED_PROPERTIES_FRAGMENT
import uk.gov.communities.prsdb.webapp.controllers.PropertyDetailsController
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BaseComponent.Companion.assertThat
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.LandlordDetailsPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.LandlordIncompletePropertiesPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.LocalCouncilViewLandlordDetailsPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.PropertyDetailsPageLandlordView
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.PropertyDetailsPageLocalCouncilView
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.PropertyDetailsPageSystemOperatorView
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.SystemOperatorDashboardPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.SystemOperatorViewLandlordDetailsPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage.Companion.assertPageIs
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyRegistrationJourneyPages.TaskListPagePropertyRegistration
import kotlin.test.assertEquals

class LandlordDetailTests : IntegrationTestWithImmutableData("data-local.sql") {
    @Nested
    inner class LandlordDetailsView {
        @Test
        fun `the landlord details page loads with the landlords personal details tab selected by default`() {
            val detailsPage = navigator.goToLandlordDetails()

            assertEquals(detailsPage.tabs.activeTabPanelId, PERSONAL_DETAILS_FRAGMENT)
        }

        // TODO PDJB-2149: Delete this test when the ACTIVE_INACTIVE feature flag is removed
        @Test
        fun `the registered properties tab contains the registered properties table when the landlord has properties`() {
            featureFlagManager.disableFeature(ACTIVE_INACTIVE)
            val detailsPage = navigator.goToLandlordDetails()

            detailsPage.tabs.goToRegisteredProperties()

            assertEquals(detailsPage.tabs.activeTabPanelId, REGISTERED_PROPERTIES_FRAGMENT)
            assertThat(detailsPage.registeredPropertiesTable.headerRow.getCell(0)).containsText("Property address")
            assertThat(detailsPage.registeredPropertiesTable.headerRow.getCell(1)).containsText("Property Registration Number")
            assertThat(detailsPage.noRegisteredPropertiesMessage).isHidden()
        }

        // TODO PDJB-2149: Delete this test when the ACTIVE_INACTIVE feature flag is removed
        @Test
        fun `in the registered properties table the property address link goes to the landlord view of the property's details`(page: Page) {
            featureFlagManager.disableFeature(ACTIVE_INACTIVE)
            val propertyOwnershipId = 1
            val detailsPage = navigator.goToLandlordDetails()
            detailsPage.tabs.goToRegisteredProperties()

            detailsPage.getPropertyAddressLink("1, Example Road, EG").clickAndWait()

            val propertyDetailsView =
                assertPageIs(
                    page,
                    PropertyDetailsPageLandlordView::class,
                    mapOf("propertyOwnershipId" to propertyOwnershipId.toString()),
                )

            propertyDetailsView.backLink.clickAndWait()
            val detailsPageAfterBack = assertPageIs(page, LandlordDetailsPage::class)
            assertEquals(REGISTERED_PROPERTIES_FRAGMENT, detailsPageAfterBack.tabs.activeTabPanelId)
        }

        @Test
        fun `the personal details tab shows the landlord type row`() {
            val detailsPage = navigator.goToLandlordDetails()

            assertThat(detailsPage.personalDetailsSummaryList.landlordTypeRow).isVisible()
            assertThat(detailsPage.personalDetailsSummaryList.landlordTypeRow).containsText("Individual")
        }

        @Nested
        inner class LandlordWithoutEmail :
            NestedIntegrationTestWithImmutableData(listOf("data-local.sql", "data-overlay-mockuser-landlord-no-email.sql")) {
            @Test
            fun `the landlord record shows not provided when email is missing`() {
                val detailsPage = navigator.goToLandlordDetails()
                val emailRow = detailsPage.personalDetailsSummaryList.emailRow

                assertThat(emailRow.value).hasText("Not provided")
            }
        }

        @Nested
        inner class LandlordWithoutProperties : NestedIntegrationTestWithImmutableData("data-mockuser-landlord-with-no-properties.sql") {
            // TODO PDJB-2149: Delete this test when the ACTIVE_INACTIVE feature flag is removed
            @Test
            fun `the registered properties table doesn't appear if the landlord has no properties`(page: Page) {
                featureFlagManager.disableFeature(ACTIVE_INACTIVE)
                val detailsPage = navigator.goToLandlordDetails()

                detailsPage.tabs.goToRegisteredProperties()

                assertEquals(detailsPage.tabs.activeTabPanelId, REGISTERED_PROPERTIES_FRAGMENT)
                assertThat(detailsPage.registeredPropertiesTable).isHidden()
                assertThat(detailsPage.noRegisteredPropertiesMessage).containsText("No registered properties.")

                detailsPage.registerPropertyLink.clickAndWait()
                assertPageIs(page, TaskListPagePropertyRegistration::class)
            }

            // TODO PDJB-2149: Delete this test when the ACTIVE_INACTIVE feature flag is removed
            @Test
            fun `clicking back from register a property link returns to landlord details registered properties tab`(page: Page) {
                featureFlagManager.disableFeature(ACTIVE_INACTIVE)
                val detailsPage = navigator.goToLandlordDetails()
                detailsPage.tabs.goToRegisteredProperties()
                detailsPage.registerPropertyLink.clickAndWait()
                val startPage = assertPageIs(page, TaskListPagePropertyRegistration::class)
                startPage.backLink.clickAndWait()
                val returnedDetailsPage = assertPageIs(page, LandlordDetailsPage::class)
                assertEquals(REGISTERED_PROPERTIES_FRAGMENT, returnedDetailsPage.tabs.activeTabPanelId)
            }
        }
    }

    @Nested
    inner class LandlordDetailsPropertiesTabs : NestedIntegrationTestWithImmutableData("data-local.sql") {
        @Test
        fun `the deactivated properties tab links to deactivated property records and back returns to it`(page: Page) {
            val detailsPage = navigator.goToLandlordDetails()

            assertThat(detailsPage.tabs.deactivatedPropertiesTab).containsText("Deactivated properties (4)")
            detailsPage.tabs.goToDeactivatedProperties()

            assertEquals(DEACTIVATED_PROPERTIES_FRAGMENT, detailsPage.tabs.activeTabPanelId)
            assertThat(detailsPage.deactivatedPropertiesTable.headerRow.getCell(0)).containsText("Property address")
            assertThat(detailsPage.deactivatedPropertiesTable.headerRow.getCell(1)).containsText("Property Registration Number")
            assertThat(detailsPage.deactivatedPropertiesTable).containsText("6 Mythical Place")
            assertThat(detailsPage.deactivatedPropertiesTable).containsText("Inactive House, PRSDB Road, IN1 1AA")
            assertThat(detailsPage.deactivatedPropertiesTable).containsText("3 Fake Way")
            assertThat(detailsPage.deactivatedPropertiesTable).containsText("Expired House, Renewal Road, EX1 1AA")
            assertThat(detailsPage.deactivatedPropertiesLinks).hasCount(4)
            assertThat(detailsPage.noDeactivatedPropertiesMessage).isHidden()

            detailsPage.getPropertyAddressLink("Inactive House, PRSDB Road, IN1 1AA").clickAndWait()
            val propertyDetailsView =
                assertPageIs(page, PropertyDetailsPageLandlordView::class, mapOf("propertyOwnershipId" to "52"))
            assertThat(propertyDetailsView.caption).hasText("Deactivated property")

            propertyDetailsView.backLink.clickAndWait()
            val detailsPageAfterBack = assertPageIs(page, LandlordDetailsPage::class)
            assertEquals(DEACTIVATED_PROPERTIES_FRAGMENT, detailsPageAfterBack.tabs.activeTabPanelId)
        }

        @Test
        fun `the active properties tab shows active properties and back returns to it`(page: Page) {
            val detailsPage = navigator.goToLandlordDetails()
            detailsPage.tabs.goToActiveProperties()

            assertEquals(ACTIVE_PROPERTIES_FRAGMENT, detailsPage.tabs.activeTabPanelId)
            assertThat(detailsPage.activePropertiesTable.getCell(0, 0)).isVisible()
            assertThat(detailsPage.noActivePropertiesMessage).isHidden()

            detailsPage.getPropertyAddressLink("1, Example Road, EG").clickAndWait()
            val propertyDetailsView =
                assertPageIs(page, PropertyDetailsPageLandlordView::class, mapOf("propertyOwnershipId" to "1"))

            propertyDetailsView.backLink.clickAndWait()
            val detailsPageAfterBack = assertPageIs(page, LandlordDetailsPage::class)
            assertEquals(ACTIVE_PROPERTIES_FRAGMENT, detailsPageAfterBack.tabs.activeTabPanelId)
        }

        @Nested
        inner class LandlordWithoutProperties :
            NestedIntegrationTestWithImmutableData("data-mockuser-landlord-with-no-properties.sql") {
            @Test
            fun `both property tabs show their zero-properties variants`(page: Page) {
                val detailsPage = navigator.goToLandlordDetails()

                assertThat(detailsPage.tabs.activePropertiesTab).containsText("Active properties (0)")
                assertThat(detailsPage.tabs.deactivatedPropertiesTab).containsText("Deactivated properties (0)")

                detailsPage.tabs.goToDeactivatedProperties()
                assertThat(detailsPage.deactivatedPropertiesTable).isHidden()
                assertThat(detailsPage.noDeactivatedPropertiesMessage).containsText("You have no deactivated properties.")

                detailsPage.tabs.goToActiveProperties()
                assertThat(detailsPage.activePropertiesTable).isHidden()
                assertThat(detailsPage.noActivePropertiesMessage).containsText("You have no active properties.")

                detailsPage.registerPropertyLink.clickAndWait()
                val startPage = assertPageIs(page, TaskListPagePropertyRegistration::class)
                startPage.backLink.clickAndWait()
                val returnedDetailsPage = assertPageIs(page, LandlordDetailsPage::class)
                assertEquals(ACTIVE_PROPERTIES_FRAGMENT, returnedDetailsPage.tabs.activeTabPanelId)
            }
        }
    }

    @Nested
    inner class LandlordDetailsLocalCouncilView : NestedIntegrationTestWithImmutableData("data-local.sql") {
        @Test
        fun `the landlord details page loads with the landlords personal details tab selected by default`() {
            val detailsPage = navigator.goToLandlordDetailsAsALocalCouncilUser(1)

            assertEquals(detailsPage.tabs.activeTabPanelId, PERSONAL_DETAILS_FRAGMENT)
        }

        @Test
        fun `the registered properties tab shows the landlord's registered properties table if they have properties`() {
            val detailsPage = navigator.goToLandlordDetailsAsALocalCouncilUser(1)

            detailsPage.tabs.goToRegisteredProperties()

            assertEquals(detailsPage.tabs.activeTabPanelId, REGISTERED_PROPERTIES_FRAGMENT)
            assertThat(detailsPage.registeredPropertiesTable.headerRow.getCell(0)).containsText("Property address")
            assertThat(detailsPage.registeredPropertiesTable.headerRow.getCell(1)).containsText("Registration number")
            assertThat(detailsPage.registeredPropertiesTable.headerRow.getCell(2)).containsText("Local council")
            assertThat(detailsPage.registeredPropertiesTable.headerRow.getCell(3)).containsText("Licensing type")
            assertThat(detailsPage.registeredPropertiesTable.headerRow.getCell(4)).containsText("Tenanted")
            assertThat(detailsPage.noRegisteredPropertiesMessage).isHidden()
        }

        @Test
        fun `the registered properties table doesn't appear if the landlord has no properties`() {
            val detailsPage = navigator.goToLandlordDetailsAsALocalCouncilUser(3)

            detailsPage.tabs.goToRegisteredProperties()

            assertEquals(detailsPage.tabs.activeTabPanelId, REGISTERED_PROPERTIES_FRAGMENT)
            assertThat(detailsPage.registeredPropertiesTable).isHidden()
            assertThat(detailsPage.noRegisteredPropertiesMessage).containsText("No registered properties.")
            assertThat(detailsPage.registerPropertyLink).isHidden()
        }

        @Test
        fun `loading the landlord details page shows the last time the landlords record was updated`() {
            val detailsPage = navigator.goToLandlordDetailsAsALocalCouncilUser(1)

            assertThat(detailsPage.insetText).containsText("updated these details on")
        }

        @Test
        fun `in the registered properties table the property address link goes to the LA view of the property's details`(page: Page) {
            val propertyOwnershipId = 1
            val detailsPage = navigator.goToLandlordDetailsAsALocalCouncilUser(propertyOwnershipId.toLong())
            detailsPage.tabs.goToRegisteredProperties()

            detailsPage.getPropertyAddressLink("1, Example Road, EG").clickAndWait()

            val propertyDetailsView =
                assertPageIs(
                    page,
                    PropertyDetailsPageLocalCouncilView::class,
                    mapOf("propertyOwnershipId" to propertyOwnershipId.toString()),
                )

            propertyDetailsView.backLink.clickAndWait()
            val detailsPageAfterBack =
                assertPageIs(page, LocalCouncilViewLandlordDetailsPage::class, mapOf("id" to propertyOwnershipId.toString()))
            assertEquals(REGISTERED_PROPERTIES_FRAGMENT, detailsPageAfterBack.tabs.activeTabPanelId)
        }
    }

    @Nested
    inner class OrgLandlordDetailsLocalCouncilView : NestedIntegrationTestWithImmutableData("data-local.sql") {
        private val orgLandlordId = 36L

        @Test
        fun `the org landlord details page loads with the organisation details tab selected and no delete link`() {
            val detailsPage = navigator.goToOrgLandlordDetailsAsALocalCouncilUser(orgLandlordId)

            assertEquals("organisation-details", detailsPage.tabs.activeTabPanelId)
            assertThat(detailsPage.deleteOrganisationLink).isHidden()
        }

        @Test
        fun `the organisation details tab shows the organisation's details with no change links`() {
            val detailsPage = navigator.goToOrgLandlordDetailsAsALocalCouncilUser(orgLandlordId)
            val summaryList = detailsPage.organisationDetailsSummaryList

            assertThat(summaryList.landlordTypeRow).containsText("Organisation")
            assertThat(summaryList.nameRow).containsText("Local Organisation Landlord")
            assertThat(summaryList.emailRow).containsText("local-org-landlord@example.com")
            assertThat(summaryList.phoneRow).containsText("07111111111")
            assertThat(summaryList.companyNumberRow).containsText("12345678")

            assertThat(summaryList.nameRow.actions).isHidden()
            assertThat(summaryList.emailRow.actions).isHidden()
            assertThat(summaryList.phoneRow.actions).isHidden()
            assertThat(summaryList.organisationTypeRow.actions).isHidden()
            assertThat(summaryList.registeredCharityRow.actions).isHidden()
            assertThat(summaryList.registeredWithCompaniesHouseRow.actions).isHidden()
        }

        @Test
        fun `the organisation contacts tab shows the contact cards with no change actions`() {
            val detailsPage = navigator.goToOrgLandlordDetailsAsALocalCouncilUser(orgLandlordId)
            detailsPage.tabs.goToOrganisationContacts()

            assertThat(detailsPage.mainContactCard.title).containsText("Local Main Contact")
            assertThat(detailsPage.registrationContactCard.title).containsText("Local Registrant")
            assertThat(detailsPage.mainContactCard.getAction("Change")).isHidden()
            assertThat(detailsPage.governingBodyMembersLink).isHidden()
        }

        @Test
        fun `the registered properties tab shows the local council properties table`() {
            val detailsPage = navigator.goToOrgLandlordDetailsAsALocalCouncilUser(orgLandlordId)
            detailsPage.tabs.goToRegisteredProperties()

            assertEquals(REGISTERED_PROPERTIES_FRAGMENT, detailsPage.tabs.activeTabPanelId)
            assertThat(detailsPage.registeredPropertiesTable.headerRow.getCell(0)).containsText("Property address")
            assertThat(detailsPage.registeredPropertiesTable.headerRow.getCell(1)).containsText("Registration number")
            assertThat(detailsPage.registeredPropertiesTable.headerRow.getCell(2)).containsText("Local council")
            assertThat(detailsPage.registeredPropertiesTable.headerRow.getCell(3)).containsText("Licensing type")
            assertThat(detailsPage.registeredPropertiesTable.headerRow.getCell(4)).containsText("Tenanted")
        }
    }

    @Nested
    inner class OrgLandlordDetailsLocalCouncilViewForTrust : NestedIntegrationTestWithImmutableData(
        listOf("data-mockuser-org-landlord-trust.sql", "data-mockuser-local-council-user-not-admin.sql"),
    ) {
        private val trustOrgLandlordId = 1L

        @Test
        fun `the organisation contacts tab titles the lead trustee and governing body member cards with their names`() {
            val detailsPage = navigator.goToOrgLandlordDetailsAsALocalCouncilUser(trustOrgLandlordId)
            detailsPage.tabs.goToOrganisationContacts()

            assertThat(detailsPage.leadTrusteeCard.title).containsText("Anita Locke")
            assertEquals(2, detailsPage.governingBodyMemberCardCount())
            val director = detailsPage.governingBodyMemberCard("David Director")
            assertThat(director.summaryList.roleRow).containsText("Director")
            val partner = detailsPage.governingBodyMemberCard("Omar Hassan")
            assertThat(partner.summaryList.roleRow).containsText("Partner")
        }

        @Test
        fun `the organisation contacts tab shows no change links for the lead trustee or governing body`() {
            val detailsPage = navigator.goToOrgLandlordDetailsAsALocalCouncilUser(trustOrgLandlordId)
            detailsPage.tabs.goToOrganisationContacts()

            assertThat(detailsPage.governingBodyMembersLink).isHidden()
            assertThat(detailsPage.leadTrusteeCard.getAction("Change")).isHidden()
        }
    }

    @Nested
    inner class LandlordDetailsSystemOperatorView : NestedIntegrationTestWithImmutableData("data-local.sql") {
        @Test
        fun `in the registered properties table the property address link goes to the system operator view of the property's details`(
            page: Page,
        ) {
            val propertyOwnershipId = 1
            val detailsPage = navigator.goToLandlordDetailsAsASystemOperator(1)
            detailsPage.tabs.goToRegisteredProperties()

            detailsPage.getPropertyAddressLink("1, Example Road, EG").clickAndWait()

            val propertyDetailsView =
                assertPageIs(
                    page,
                    PropertyDetailsPageSystemOperatorView::class,
                    mapOf("propertyOwnershipId" to propertyOwnershipId.toString()),
                )

            propertyDetailsView.backLink.clickAndWait()
            val detailsPageAfterBack = assertPageIs(page, SystemOperatorViewLandlordDetailsPage::class, mapOf("id" to "1"))
            assertEquals(REGISTERED_PROPERTIES_FRAGMENT, detailsPageAfterBack.tabs.activeTabPanelId)
        }

        @Test
        fun `the registered properties table includes deactivated properties linking to the system operator property view`(page: Page) {
            val deactivatedPropertyOwnershipId = 6L
            val detailsPage = navigator.goToLandlordDetailsAsASystemOperator(1)
            detailsPage.tabs.goToRegisteredProperties()

            val deactivatedPropertyLink =
                page.locator(
                    "a[href^='${PropertyDetailsController.getPropertyDetailsForSystemOperatorPath(deactivatedPropertyOwnershipId)}?']",
                )
            assertThat(deactivatedPropertyLink).hasCount(1)
        }

        @Test
        fun `the back link goes to the system operator dashboard`(page: Page) {
            val detailsPage = navigator.goToLandlordDetailsAsASystemOperator(1)

            detailsPage.backLink.clickAndWait()

            assertPageIs(page, SystemOperatorDashboardPage::class)
        }

        @Test
        fun `the act as this landlord button is not shown on the system operator's own landlord record`() {
            // The signed-in mock user is landlord 1 and a system operator
            val detailsPage = navigator.goToLandlordDetailsAsASystemOperator(1)

            assertThat(detailsPage.actAsLandlordButton).isHidden()
        }
    }

    @Nested
    inner class InactiveLandlordRecord {
        // TODO PDJB-2149: Remove this setup when the ACTIVE_INACTIVE flag is removed
        @BeforeEach
        fun enableActiveInactiveFlag() {
            featureFlagManager.enableFeature(ACTIVE_INACTIVE)
        }

        @Nested
        inner class WithNoDeactivatedOrIncompleteProperties :
            NestedIntegrationTestWithImmutableData("data-mockuser-inactive-landlord.sql") {
            @Test
            fun `the record shows the single sentence inactive banner and no change links`() {
                val detailsPage = navigator.goToLandlordDetails()

                assertThat(detailsPage.inactiveLandlordNotificationBanner.title).containsText("Important")
                assertThat(detailsPage.inactiveLandlordNotificationBanner.content.heading)
                    .hasText("Your landlord account has been deactivated. To reactivate it, register a property.")
                assertThat(detailsPage.personalDetailsSummaryList.emailRow.actions.firstActionLink).isHidden()
                assertThat(detailsPage.personalDetailsSummaryList.phoneNumberRow.actions.firstActionLink).isHidden()
                assertThat(detailsPage.personalDetailsSummaryList.addressRow.actions.firstActionLink).isHidden()
            }

            @Test
            fun `the banner register a property link goes to the property registration task list`(page: Page) {
                val detailsPage = navigator.goToLandlordDetails()

                detailsPage.inactiveLandlordNotificationBanner.registerAPropertyLink.clickAndWait()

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
            fun `the record shows the inactive banner with all reactivation options`() {
                val detailsPage = navigator.goToLandlordDetails()

                assertThat(detailsPage.inactiveLandlordNotificationBanner.content.heading)
                    .hasText("Your landlord account has been deactivated.")
                assertThat(detailsPage.inactiveLandlordNotificationBanner.content).containsText("To reactivate it:")
                assertThat(detailsPage.inactiveLandlordNotificationBanner.reactivateAPropertyLink).isVisible()
                assertThat(detailsPage.inactiveLandlordNotificationBanner.completeADraftLink).isVisible()
                assertThat(detailsPage.inactiveLandlordNotificationBanner.registerAPropertyLink).isVisible()
            }

            @Test
            fun `the reactivate a property link opens the deactivated properties tab`(page: Page) {
                val detailsPage = navigator.goToLandlordDetails()

                detailsPage.inactiveLandlordNotificationBanner.reactivateAPropertyLink.clickAndWait()

                assertThat(page.locator("#$DEACTIVATED_PROPERTIES_FRAGMENT")).isVisible()
                assertEquals(DEACTIVATED_PROPERTIES_FRAGMENT, detailsPage.tabs.activeTabPanelId)
            }

            @Test
            fun `the complete a draft link goes to the incomplete properties page`(page: Page) {
                val detailsPage = navigator.goToLandlordDetails()

                detailsPage.inactiveLandlordNotificationBanner.completeADraftLink.clickAndWait()

                assertPageIs(page, LandlordIncompletePropertiesPage::class)
            }
        }
    }
}
