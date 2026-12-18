package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import uk.gov.communities.prsdb.webapp.constants.PEOPLE_RESPONSIBLE_FRAGMENT
import uk.gov.communities.prsdb.webapp.constants.enums.BillsIncluded
import uk.gov.communities.prsdb.webapp.constants.enums.FurnishedStatus
import uk.gov.communities.prsdb.webapp.constants.enums.LicensingType
import uk.gov.communities.prsdb.webapp.constants.enums.RentFrequency
import uk.gov.communities.prsdb.webapp.controllers.UpdateOccupancyController
import uk.gov.communities.prsdb.webapp.database.entity.LettingAgentAccess
import uk.gov.communities.prsdb.webapp.database.repository.LettingAgentAccessRepository
import uk.gov.communities.prsdb.webapp.database.repository.PropertyManagerRepository
import uk.gov.communities.prsdb.webapp.database.repository.PropertyOwnershipRepository
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BaseComponent.Companion.assertThat
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Form
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.SummaryList.SummaryListRow
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.PropertyDetailsPageLandlordView
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage.Companion.assertPageIs
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.BillsIncludedFormPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.CheckCorrespondenceAddressAnswersPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.CheckHouseholdsAnswersPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.CheckLicensingAnswersPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.CheckPropertyManagerPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.CheckRentFrequencyAndAmountAnswersPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.CheckRentIncludesBillsAnswersPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.CorrespondenceEmailCyaPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.CorrespondenceEmailFormPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.CorrespondenceLookupAddressFormPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.CorrespondenceManualAddressFormPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.CorrespondenceNoAddressFoundFormPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.CorrespondenceSelectAddressFormPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.FurnishedStatusFormPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.HmoAdditionalLicenceFormPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.HmoMandatoryLicenceFormPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.HouseholdsNumberOfPeopleFormPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.LicensingTypeFormPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.NumberOfBedroomsFormPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.NumberOfHouseholdsFormPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.OccupancyFormPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.OccupancyLettingAgentInterruptionPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.PropertyManagerDetailsFormPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.PropertyManagerFormPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.RemovePropertyManagerFormPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.RentAmountFormPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.RentFrequencyFormPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.RentIncludesBillsFormPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.SelectiveLicenceFormPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.UpdateOccupancyCheckYourAnswersPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDetailsUpdateJourneyPages.UpdatePropertyManagerCheckYourAnswersPagePropertyDetailsUpdate
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps.PropertyManagerStep
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.update.occupancy.OccupancyLettingAgentInterruptionStep
import java.util.UUID
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

class PropertyDetailsUpdateJourneyTests : IntegrationTestWithMutableData("data-local.sql") {
    @Autowired
    lateinit var lettingAgentAccessRepository: LettingAgentAccessRepository

    @Autowired
    lateinit var propertyOwnershipRepository: PropertyOwnershipRepository

    @Autowired
    lateinit var propertyManagerRepository: PropertyManagerRepository

    private val propertyOwnershipId = 1L
    private val urlArguments = mapOf("propertyOwnershipId" to propertyOwnershipId.toString())

    @Test
    fun `provide-later tenancy review and saved details show exact normalized values`(page: Page) {
        val propertyId = 39L
        navigator
            .goToPropertyDetailsLandlordView(propertyId)
            .propertyDetailsSummaryList.tenancyRow
            .clickFirstActionLinkAndWait()

        for ((field, value) in listOf(
            "numberOfHouseholds" to "2",
            "numberOfPeople" to "3",
            "rentIncludesBills" to "false",
            "furnishedStatus" to "PART_FURNISHED",
            "rentFrequency" to "WEEKLY",
            "rentAmount" to "200",
        )) {
            val input = page.locator("input[name='$field']")
            if (input.first().getAttribute("type") == "radio") {
                page.locator("input[name='$field'][value='$value']").check()
            } else {
                input.fill(value)
            }
            Form(page).submit()
        }

        for ((label, value) in mapOf(
            "Number of households" to "2",
            "Number of people" to "3",
            "Does the rent include bills?" to "No",
            "Furnishing type" to "Partly furnished",
            "Rent frequency" to "Weekly",
            "Rent amount" to "£200.00",
        )) {
            assertThat(SummaryListRow.byKey(page.locator("main"), label).value).hasText(value)
        }
        Form(page).submit()

        val propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(propertyId)
        assertThat(propertyDetailsPage.propertyDetailsSummaryList.numberOfHouseholdsRow.value).hasText("2")
        assertThat(propertyDetailsPage.propertyDetailsSummaryList.numberOfPeopleRow.value).hasText("3")
        assertThat(propertyDetailsPage.propertyDetailsSummaryList.rentIncludesBillsRow.value).hasText("No")
        assertThat(propertyDetailsPage.propertyDetailsSummaryList.furnishedStatusRow.value).hasText("Partly furnished")
        assertThat(propertyDetailsPage.propertyDetailsSummaryList.rentFrequencyRow.value).hasText("Weekly")
        assertThat(propertyDetailsPage.propertyDetailsSummaryList.rentAmountRow.value).hasText("£200.00")
    }

    @Nested
    inner class ResumingAbandonedUpdateAfterCompletingAnother {
        private val landlordAccountEmail = "alex.surname@example.com"

        @Test
        fun `Resuming an abandoned update after completing another update on the same property starts fresh without a conflict`(
            page: Page,
        ) {
            val newNumberOfBedrooms = 4

            // Start (but abandon) a bedrooms update - this stores the property's current last-modified date in the session
            var propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(propertyOwnershipId)
            propertyDetailsPage.propertyDetailsSummaryList.numberOfBedroomsRow.clickFirstActionLinkAndWait()
            assertPageIs(page, NumberOfBedroomsFormPagePropertyDetailsUpdate::class, urlArguments)

            // Complete a different update (correspondence email) on the same property, bumping its last-modified date
            completeCorrespondenceEmailUpdate(page)
            propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(propertyOwnershipId)

            // Re-enter the abandoned bedrooms update via the change link and submit it
            propertyDetailsPage.propertyDetailsSummaryList.numberOfBedroomsRow.clickFirstActionLinkAndWait()
            val updateNumberOfBedroomsPage =
                assertPageIs(page, NumberOfBedroomsFormPagePropertyDetailsUpdate::class, urlArguments)
            updateNumberOfBedroomsPage.submitNumOfBedrooms(newNumberOfBedrooms)

            // The update completes without an update-conflict error and the change is applied
            propertyDetailsPage = assertPageIs(page, PropertyDetailsPageLandlordView::class, urlArguments)
            assertThat(propertyDetailsPage.propertyDetailsSummaryList.numberOfBedroomsRow.value)
                .containsText(newNumberOfBedrooms.toString())
        }

        @Test
        fun `Resuming an abandoned multi-step update after completing another update discards the earlier progress`(page: Page) {
            // The correspondence email update below must change the data, otherwise the last-modified date is not bumped
            assertNotEquals(
                landlordAccountEmail,
                propertyOwnershipRepository.findByIdAndIsActiveTrue(propertyOwnershipId)!!.correspondenceEmail,
            )

            // Partially complete (but abandon) a multi-step households-and-tenants update - after submitting the first
            // step the second step is reachable and its URL is stored in the session
            val propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(propertyOwnershipId)
            propertyDetailsPage.propertyDetailsSummaryList.numberOfHouseholdsRow.clickFirstActionLinkAndWait()
            val numberOfHouseholdsPage =
                assertPageIs(page, NumberOfHouseholdsFormPagePropertyDetailsUpdate::class, urlArguments)
            numberOfHouseholdsPage.submitNumberOfHouseholds(1)
            assertPageIs(page, HouseholdsNumberOfPeopleFormPagePropertyDetailsUpdate::class, urlArguments)
            val numberOfPeopleStepUrl = page.url().substringBefore("?")

            // Complete a different update (correspondence email) on the same property, bumping its last-modified date
            completeCorrespondenceEmailUpdate(page)

            // Attempt to resume the abandoned households-and-tenants update at the number-of-people step. Because the
            // property has changed, the stale journey is discarded and restarted, so the number-of-people step is no
            // longer reachable and we are redirected out to the property details page - the earlier progress is gone.
            page.navigate(numberOfPeopleStepUrl)
            assertPageIs(page, PropertyDetailsPageLandlordView::class, urlArguments)
        }

        private fun completeCorrespondenceEmailUpdate(page: Page) {
            navigator
                .goToPropertyDetailsLandlordView(propertyOwnershipId)
                .apply { tabs.goToPeopleResponsible() }
                .contactDetailsSummaryList.contactEmailAddressRow
                .clickFirstActionLinkAndWait()
            val emailPage = assertPageIs(page, CorrespondenceEmailFormPagePropertyDetailsUpdate::class, urlArguments)
            emailPage.submitAccountEmail()
            val checkAnswersPage =
                assertPageIs(page, CorrespondenceEmailCyaPagePropertyDetailsUpdate::class, urlArguments)
            checkAnswersPage.confirm()
            assertPageIs(page, PropertyDetailsPageLandlordView::class, urlArguments)
        }
    }

    @Nested
    inner class CorrespondenceAddressUpdates {
        @Test
        fun `A property's correspondence address can be updated by selecting an address`(page: Page) {
            val propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(propertyOwnershipId)
            propertyDetailsPage.tabs.goToPeopleResponsible()
            propertyDetailsPage.contactDetailsSummaryList.contactPostalAddressRow.clickFirstActionLinkAndWait()
            val lookupAddressPage =
                assertPageIs(page, CorrespondenceLookupAddressFormPagePropertyDetailsUpdate::class, urlArguments)

            assertThat(lookupAddressPage.heading).containsText("Where the council should send post about this property")
            lookupAddressPage.submitPostcodeAndBuildingNameOrNumber("FA1 1AA", "1")
            val selectAddressPage =
                assertPageIs(page, CorrespondenceSelectAddressFormPagePropertyDetailsUpdate::class, urlArguments)

            selectAddressPage.selectAddressAndSubmit("1 Fictional Road, FA1 1AA")
            val checkAnswersPage =
                assertPageIs(page, CheckCorrespondenceAddressAnswersPagePropertyDetailsUpdate::class, urlArguments)

            assertContains(
                checkAnswersPage.summaryName.getText(),
                "You updated who the council should contact for this property",
            )
            assertThat(checkAnswersPage.summaryList.postalAddressRow.value).containsText("1 Fictional Road")
            assertThat(checkAnswersPage.summaryList.postalAddressRow.value).containsText("FA1 1AA")
            assertThat(checkAnswersPage.warning).isVisible()
            assertThat(checkAnswersPage.form.submitButton).containsText("Confirm and submit update")

            checkAnswersPage.confirm()
            assertPageIs(page, PropertyDetailsPageLandlordView::class, urlArguments)
            assertThat(page.locator(".govuk-notification-banner--success")).isHidden()
            assertEquals(
                "1 Fictional Road, FA1 1AA",
                propertyOwnershipRepository.findByIdAndIsActiveTrue(propertyOwnershipId)!!.correspondenceAddress!!.singleLineAddress,
            )
        }

        @Test
        fun `A property's correspondence address can be updated by manual address entry`(page: Page) {
            val registeredAddressBefore =
                propertyOwnershipRepository.findByIdAndIsActiveTrue(propertyOwnershipId)!!.address.singleLineAddress

            navigator
                .goToPropertyDetailsLandlordView(propertyOwnershipId)
                .apply { tabs.goToPeopleResponsible() }
                .contactDetailsSummaryList.contactPostalAddressRow
                .clickFirstActionLinkAndWait()
            val lookupAddressPage =
                assertPageIs(page, CorrespondenceLookupAddressFormPagePropertyDetailsUpdate::class, urlArguments)

            lookupAddressPage.submitPostcodeAndBuildingNameOrNumber("NOT A POSTCODE", "NOT A HOUSE NUMBER")
            val noAddressFoundPage =
                assertPageIs(page, CorrespondenceNoAddressFoundFormPagePropertyDetailsUpdate::class, urlArguments)
            assertThat(noAddressFoundPage.heading).containsText(
                "No matching address in England or Wales found for NOT A POSTCODE and NOT A HOUSE NUMBER",
            )

            noAddressFoundPage.form.submit()
            val manualAddressPage =
                assertPageIs(page, CorrespondenceManualAddressFormPagePropertyDetailsUpdate::class, urlArguments)

            manualAddressPage.submitAddress(
                addressLineOne = "24 Manual Street",
                townOrCity = "London",
                postcode = "SW1A 1AA",
            )
            val checkAnswersPage =
                assertPageIs(page, CheckCorrespondenceAddressAnswersPagePropertyDetailsUpdate::class, urlArguments)
            assertThat(checkAnswersPage.summaryList.postalAddressRow.value).containsText("24 Manual Street")
            assertThat(checkAnswersPage.summaryList.postalAddressRow.value).containsText("London")
            assertThat(checkAnswersPage.summaryList.postalAddressRow.value).containsText("SW1A 1AA")

            checkAnswersPage.confirm()
            assertPageIs(page, PropertyDetailsPageLandlordView::class, urlArguments)
            val propertyOwnership = propertyOwnershipRepository.findByIdAndIsActiveTrue(propertyOwnershipId)!!
            assertEquals("24 Manual Street, London, SW1A 1AA", propertyOwnership.correspondenceAddress!!.singleLineAddress)
            assertEquals(registeredAddressBefore, propertyOwnership.address.singleLineAddress)
        }

        @Test
        fun `A property's correspondence address can be changed from the CYA page before confirming`(page: Page) {
            navigator
                .goToPropertyDetailsLandlordView(propertyOwnershipId)
                .apply { tabs.goToPeopleResponsible() }
                .contactDetailsSummaryList.contactPostalAddressRow
                .clickFirstActionLinkAndWait()
            var lookupAddressPage =
                assertPageIs(page, CorrespondenceLookupAddressFormPagePropertyDetailsUpdate::class, urlArguments)

            lookupAddressPage.submitPostcodeAndBuildingNameOrNumber("FA1 1AA", "1")
            assertPageIs(page, CorrespondenceSelectAddressFormPagePropertyDetailsUpdate::class, urlArguments)
                .selectAddressAndSubmit("1 Fictional Road, FA1 1AA")
            val checkAnswersPage =
                assertPageIs(page, CheckCorrespondenceAddressAnswersPagePropertyDetailsUpdate::class, urlArguments)

            checkAnswersPage.summaryList.postalAddressRow.clickFirstActionLinkAndWait()
            lookupAddressPage =
                assertPageIs(page, CorrespondenceLookupAddressFormPagePropertyDetailsUpdate::class, urlArguments)
            lookupAddressPage.submitPostcodeAndBuildingNameOrNumber("EG1 2AA", "1")
            assertPageIs(page, CorrespondenceSelectAddressFormPagePropertyDetailsUpdate::class, urlArguments)
                .selectAddressAndSubmit("1 PRSDB Square, EG1 2AA")
            val updatedCheckAnswersPage =
                assertPageIs(page, CheckCorrespondenceAddressAnswersPagePropertyDetailsUpdate::class, urlArguments)

            assertThat(updatedCheckAnswersPage.summaryList.postalAddressRow.value).containsText("1 PRSDB Square")
            assertThat(updatedCheckAnswersPage.summaryList.postalAddressRow.value).containsText("EG1 2AA")
        }

        @Test
        fun `Updating a property's correspondence address returns to the people and contacts tab`(page: Page) {
            navigator
                .goToPropertyDetailsLandlordView(propertyOwnershipId)
                .apply { tabs.goToPeopleResponsible() }
                .contactDetailsSummaryList.contactPostalAddressRow
                .clickFirstActionLinkAndWait()
            assertPageIs(page, CorrespondenceLookupAddressFormPagePropertyDetailsUpdate::class, urlArguments)
                .submitPostcodeAndBuildingNameOrNumber("FA1 1AA", "1")
            assertPageIs(page, CorrespondenceSelectAddressFormPagePropertyDetailsUpdate::class, urlArguments)
                .selectAddressAndSubmit("1 Fictional Road, FA1 1AA")
            assertPageIs(page, CheckCorrespondenceAddressAnswersPagePropertyDetailsUpdate::class, urlArguments).confirm()

            val propertyDetailsPage = assertPageIs(page, PropertyDetailsPageLandlordView::class, urlArguments)
            assertEquals(PEOPLE_RESPONSIBLE_FRAGMENT, propertyDetailsPage.tabs.activeTabPanelId)
        }
    }

    @Nested
    inner class CorrespondenceEmailUpdates {
        @Test
        fun `A property's correspondence email can be updated to the landlord's account email`(page: Page) {
            navigator
                .goToPropertyDetailsLandlordView(propertyOwnershipId)
                .apply { tabs.goToPeopleResponsible() }
                .contactDetailsSummaryList.contactEmailAddressRow
                .clickFirstActionLinkAndWait()
            val emailPage = assertPageIs(page, CorrespondenceEmailFormPagePropertyDetailsUpdate::class, urlArguments)

            assertThat(emailPage.form.fieldsetHeading).containsText("Where should the council send emails?")
            assertThat(emailPage.form.sectionHeader).isHidden()
            assertThat(emailPage.form.submitButton).hasText("Continue")
            emailPage.submitAccountEmail()
            val checkAnswersPage =
                assertPageIs(page, CorrespondenceEmailCyaPagePropertyDetailsUpdate::class, urlArguments)

            assertThat(checkAnswersPage.summaryHeading).hasText("You updated who the council should contact for this property")
            assertThat(checkAnswersPage.summaryList.emailRow.value).hasText("alex.surname@example.com")
            assertThat(checkAnswersPage.form.submitButton).hasText("Confirm and submit update")

            checkAnswersPage.confirm()
            assertPageIs(page, PropertyDetailsPageLandlordView::class, urlArguments)
            assertEquals(
                "alex.surname@example.com",
                propertyOwnershipRepository.findByIdAndIsActiveTrue(propertyOwnershipId)!!.correspondenceEmail,
            )
        }

        @Test
        fun `A property's correspondence email can be updated to a different email address`(page: Page) {
            navigator
                .goToPropertyDetailsLandlordView(propertyOwnershipId)
                .apply { tabs.goToPeopleResponsible() }
                .contactDetailsSummaryList.contactEmailAddressRow
                .clickFirstActionLinkAndWait()
            val emailPage = assertPageIs(page, CorrespondenceEmailFormPagePropertyDetailsUpdate::class, urlArguments)

            emailPage.submitDifferentEmail("updated@example.com")
            val checkAnswersPage =
                assertPageIs(page, CorrespondenceEmailCyaPagePropertyDetailsUpdate::class, urlArguments)
            assertThat(checkAnswersPage.summaryList.emailRow.value).hasText("updated@example.com")

            checkAnswersPage.confirm()
            assertPageIs(page, PropertyDetailsPageLandlordView::class, urlArguments)
            assertEquals(
                "updated@example.com",
                propertyOwnershipRepository.findByIdAndIsActiveTrue(propertyOwnershipId)!!.correspondenceEmail,
            )
        }

        @Test
        fun `Updating a property's correspondence email returns to the people and contacts tab`(page: Page) {
            navigator
                .goToPropertyDetailsLandlordView(propertyOwnershipId)
                .apply { tabs.goToPeopleResponsible() }
                .contactDetailsSummaryList.contactEmailAddressRow
                .clickFirstActionLinkAndWait()
            assertPageIs(page, CorrespondenceEmailFormPagePropertyDetailsUpdate::class, urlArguments).submitAccountEmail()
            assertPageIs(page, CorrespondenceEmailCyaPagePropertyDetailsUpdate::class, urlArguments).confirm()

            val propertyDetailsPage = assertPageIs(page, PropertyDetailsPageLandlordView::class, urlArguments)
            assertEquals(PEOPLE_RESPONSIBLE_FRAGMENT, propertyDetailsPage.tabs.activeTabPanelId)
        }
    }

    @Nested
    inner class LicenceUpdates {
        // Property 1 is licensing-provide-later, so the standard layout shows a "Provide this later" row rather than an
        // editable "Licence type" row. These update-an-existing-licence tests use property 7, which has a real licence.
        private val propertyOwnershipId = 7L
        private val urlArguments = mapOf("propertyOwnershipId" to propertyOwnershipId.toString())

        @Test
        fun `The licence number change link starts the licensing update journey`(page: Page) {
            val propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(propertyOwnershipId)

            propertyDetailsPage.propertyDetailsSummaryList.licensingNumberRow.clickFirstActionLinkAndWait()

            assertPageIs(page, LicensingTypeFormPagePropertyDetailsUpdate::class, urlArguments)
        }

        @Test
        fun `A property can have its licensing updated to a selective licence`(page: Page) {
            val newLicenceNumber = "SL123"

            // Details page
            var propertyDetailsUpdatePage = navigator.goToPropertyDetailsLandlordView(propertyOwnershipId)
            propertyDetailsUpdatePage.propertyDetailsSummaryList.licensingTypeRow.clickFirstActionLinkAndWait()
            val updateLicensingTypePage =
                assertPageIs(page, LicensingTypeFormPagePropertyDetailsUpdate::class, urlArguments)

            // Update licence to selective
            updateLicensingTypePage.submitLicensingType(LicensingType.SELECTIVE_LICENCE)
            val updateLicenceNumberPage =
                assertPageIs(page, SelectiveLicenceFormPagePropertyDetailsUpdate::class, urlArguments)

            // Update licence number
            updateLicenceNumberPage.submitLicenseNumber(newLicenceNumber)
            val checkLicensingAnswersPage =
                assertPageIs(page, CheckLicensingAnswersPagePropertyDetailsUpdate::class, urlArguments)

            // Check licensing answers
            assertContains(checkLicensingAnswersPage.summaryName.getText(), "You have updated the property licence")
            assertThat(checkLicensingAnswersPage.summaryList.licensingTypeRow.value).containsText("Selective licence")
            assertThat(checkLicensingAnswersPage.summaryList.licensingNumberRow.value).containsText(newLicenceNumber)
            checkLicensingAnswersPage.confirm()
            propertyDetailsUpdatePage = assertPageIs(page, PropertyDetailsPageLandlordView::class, urlArguments)

            // Check changes have occurred
            assertThat(propertyDetailsUpdatePage.propertyDetailsSummaryList.licensingTypeRow.value).containsText("Selective licence")
            assertThat(propertyDetailsUpdatePage.propertyDetailsSummaryList.licensingNumberRow.value).containsText(
                newLicenceNumber,
            )
        }

        @Test
        fun `A property can have its licensing updated to a HMO Mandatory licence`(page: Page) {
            val newLicenceNumber = "MAND123"

            // Details page
            var propertyDetailsUpdatePage = navigator.goToPropertyDetailsLandlordView(propertyOwnershipId)
            propertyDetailsUpdatePage.propertyDetailsSummaryList.licensingTypeRow.clickFirstActionLinkAndWait()
            val updateLicensingTypePage =
                assertPageIs(page, LicensingTypeFormPagePropertyDetailsUpdate::class, urlArguments)

            // Update licence to HMO mandatory
            updateLicensingTypePage.submitLicensingType(LicensingType.HMO_MANDATORY_LICENCE)
            val updateLicenceNumberPage =
                assertPageIs(page, HmoMandatoryLicenceFormPagePropertyDetailsUpdate::class, urlArguments)

            // Update licence number
            updateLicenceNumberPage.submitLicenseNumber(newLicenceNumber)
            val checkLicensingAnswersPage =
                assertPageIs(page, CheckLicensingAnswersPagePropertyDetailsUpdate::class, urlArguments)

            // Check licensing answers
            assertContains(checkLicensingAnswersPage.summaryName.getText(), "You have updated the property licence")
            assertThat(checkLicensingAnswersPage.summaryList.licensingTypeRow.value).containsText("HMO mandatory licence")
            assertThat(checkLicensingAnswersPage.summaryList.licensingNumberRow.value).containsText(newLicenceNumber)
            checkLicensingAnswersPage.confirm()
            propertyDetailsUpdatePage = assertPageIs(page, PropertyDetailsPageLandlordView::class, urlArguments)

            // Check changes have occurred
            assertThat(
                propertyDetailsUpdatePage.propertyDetailsSummaryList.licensingTypeRow.value,
            ).containsText("HMO mandatory licence")
            assertThat(propertyDetailsUpdatePage.propertyDetailsSummaryList.licensingNumberRow.value).containsText(
                newLicenceNumber,
            )
        }

        @Test
        fun `A property can have its licensing updated to a HMO additional licence`(page: Page) {
            val newLicenceNumber = "ADD123"

            // Details page
            var propertyDetailsUpdatePage = navigator.goToPropertyDetailsLandlordView(propertyOwnershipId)
            propertyDetailsUpdatePage.propertyDetailsSummaryList.licensingTypeRow.clickFirstActionLinkAndWait()
            val updateLicensingTypePage =
                assertPageIs(page, LicensingTypeFormPagePropertyDetailsUpdate::class, urlArguments)

            // Update licence to HMO additional
            updateLicensingTypePage.submitLicensingType(LicensingType.HMO_ADDITIONAL_LICENCE)
            val updateLicenceNumberPage =
                assertPageIs(page, HmoAdditionalLicenceFormPagePropertyDetailsUpdate::class, urlArguments)

            // Update licence number
            updateLicenceNumberPage.submitLicenseNumber(newLicenceNumber)
            val checkLicensingAnswersPage =
                assertPageIs(page, CheckLicensingAnswersPagePropertyDetailsUpdate::class, urlArguments)

            // Check licensing answers
            assertContains(checkLicensingAnswersPage.summaryName.getText(), "You have updated the property licence")
            assertThat(checkLicensingAnswersPage.summaryList.licensingTypeRow.value).containsText("HMO additional licence")
            assertThat(checkLicensingAnswersPage.summaryList.licensingNumberRow.value).containsText(newLicenceNumber)
            checkLicensingAnswersPage.confirm()
            propertyDetailsUpdatePage = assertPageIs(page, PropertyDetailsPageLandlordView::class, urlArguments)

            // Check changes have occurred
            assertThat(
                propertyDetailsUpdatePage.propertyDetailsSummaryList.licensingTypeRow.value,
            ).containsText("HMO additional licence")
            assertThat(propertyDetailsUpdatePage.propertyDetailsSummaryList.licensingNumberRow.value).containsText(
                newLicenceNumber,
            )
        }

        @Test
        fun `A property can have its licensing removed`(page: Page) {
            // Details page
            var propertyDetailsUpdatePage = navigator.goToPropertyDetailsLandlordView(propertyOwnershipId)
            propertyDetailsUpdatePage.propertyDetailsSummaryList.licensingTypeRow.clickFirstActionLinkAndWait()
            val updateLicensingTypePage =
                assertPageIs(page, LicensingTypeFormPagePropertyDetailsUpdate::class, urlArguments)

            // Update licence to no licensing
            updateLicensingTypePage.submitLicensingType(LicensingType.NO_LICENSING)
            val checkLicensingAnswersPage =
                assertPageIs(page, CheckLicensingAnswersPagePropertyDetailsUpdate::class, urlArguments)

            // Check licensing answers
            assertContains(
                checkLicensingAnswersPage.summaryName.getText(),
                "You have removed this property’s licence",
            )
            assertThat(checkLicensingAnswersPage.summaryList.licensingTypeRow.value).containsText("This property does not need a licence")
            checkLicensingAnswersPage.confirm()
            propertyDetailsUpdatePage = assertPageIs(page, PropertyDetailsPageLandlordView::class, urlArguments)

            // Check changes have occurred
            assertThat(propertyDetailsUpdatePage.propertyDetailsSummaryList.licensingTypeRow.value)
                .containsText("This property does not need a licence")
        }

        @Test
        fun `Update licensing flow does not show provide this later action`(page: Page) {
            val propertyDetailsUpdatePage = navigator.goToPropertyDetailsLandlordView(propertyOwnershipId)
            propertyDetailsUpdatePage.propertyDetailsSummaryList.licensingTypeRow.clickFirstActionLinkAndWait()
            val updateLicensingTypePage = assertPageIs(page, LicensingTypeFormPagePropertyDetailsUpdate::class, urlArguments)

            assertThat(updateLicensingTypePage.provideThisLaterButton).isHidden()
        }

        @Test
        fun `A property can have its licensing number updated again from the check licensing answers page`(page: Page) {
            val firstNewLicenceNumber = "SL456"
            val secondNewLicenceNumber = "SL789"

            // Details page
            var propertyDetailsUpdatePage = navigator.goToPropertyDetailsLandlordView(propertyOwnershipId)
            propertyDetailsUpdatePage.propertyDetailsSummaryList.licensingTypeRow.clickFirstActionLinkAndWait()
            val updateLicensingTypePage =
                assertPageIs(page, LicensingTypeFormPagePropertyDetailsUpdate::class, urlArguments)

            // Update licence to selective
            updateLicensingTypePage.submitLicensingType(LicensingType.SELECTIVE_LICENCE)
            var updateLicenceNumberPage =
                assertPageIs(page, SelectiveLicenceFormPagePropertyDetailsUpdate::class, urlArguments)

            // Update licence number
            updateLicenceNumberPage.submitLicenseNumber(firstNewLicenceNumber)
            var checkLicensingAnswersPage =
                assertPageIs(page, CheckLicensingAnswersPagePropertyDetailsUpdate::class, urlArguments)

            // Click change link for Licensing Number
            checkLicensingAnswersPage.summaryList.licensingNumberRow
                .clickFirstActionLinkAndWait()
            updateLicenceNumberPage =
                assertPageIs(page, SelectiveLicenceFormPagePropertyDetailsUpdate::class, urlArguments)

            // Update licence number
            updateLicenceNumberPage.submitLicenseNumber(secondNewLicenceNumber)
            checkLicensingAnswersPage =
                assertPageIs(page, CheckLicensingAnswersPagePropertyDetailsUpdate::class, urlArguments)

            // Check licensing answers
            assertContains(checkLicensingAnswersPage.summaryName.getText(), "You have updated the property licence")
            assertThat(checkLicensingAnswersPage.summaryList.licensingTypeRow.value).containsText("Selective licence")
            assertThat(checkLicensingAnswersPage.summaryList.licensingNumberRow.value).containsText(
                secondNewLicenceNumber,
            )
            checkLicensingAnswersPage.confirm()
            propertyDetailsUpdatePage = assertPageIs(page, PropertyDetailsPageLandlordView::class, urlArguments)

            // Check changes have occurred
            assertThat(propertyDetailsUpdatePage.propertyDetailsSummaryList.licensingTypeRow.value).containsText("Selective licence")
            assertThat(
                propertyDetailsUpdatePage.propertyDetailsSummaryList.licensingNumberRow.value,
            ).containsText(secondNewLicenceNumber)
        }
    }

    @Nested
    inner class TenancyAndRentalInformation {
        private val occupiedPropertyOwnershipId = 1L
        private val occupiedPropertyUrlArguments =
            mapOf("propertyOwnershipId" to occupiedPropertyOwnershipId.toString())

        private val vacantPropertyOwnershipId = 7L
        private val vacantPropertyUrlArguments =
            mapOf("propertyOwnershipId" to vacantPropertyOwnershipId.toString())

        @Nested
        inner class OccupancyUpdates {
            private val undelegatedPropertyOwnershipId = 4L
            private val undelegatedPropertyUrlArguments =
                mapOf("propertyOwnershipId" to undelegatedPropertyOwnershipId.toString())

            @Test
            fun `Making a delegated property vacant shows the interruption and removes the delegation`(page: Page) {
                // The property starts occupied and delegated to a letting agent
                var propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(occupiedPropertyOwnershipId)
                assertThat(propertyDetailsPage.removeLettingAgentLink.locator).isVisible()
                propertyDetailsPage.propertyDetailsSummaryList.occupancyRow.clickFirstActionLinkAndWait()

                // Occupancy question page, then the interruption page and the check answers page (only shown
                // when delegation is enabled)
                val updateOccupancyPage =
                    assertPageIs(page, OccupancyFormPagePropertyDetailsUpdate::class, occupiedPropertyUrlArguments)
                updateOccupancyPage.submitIsVacant()
                val interruptionPage =
                    assertPageIs(
                        page,
                        OccupancyLettingAgentInterruptionPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )
                assertThat(interruptionPage.heading).containsText("Are you sure you want to change this?")
                assertThat(interruptionPage.body)
                    .containsText("your letting agent or property manager will be removed from this registration")

                interruptionPage.submit()
                val checkAnswersPage =
                    assertPageIs(
                        page,
                        UpdateOccupancyCheckYourAnswersPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )
                checkAnswersPage.confirm()

                // Back on the property record: occupancy is updated and the delegation has been removed
                propertyDetailsPage =
                    assertPageIs(page, PropertyDetailsPageLandlordView::class, occupiedPropertyUrlArguments)
                assertThat(propertyDetailsPage.propertyDetailsSummaryList.occupancyRow.value).containsText("No")
                // The property is now vacant, so neither the remove nor the delegate letting agent link is shown
                assertThat(propertyDetailsPage.removeLettingAgentLink.locator).hasCount(0)
                assertThat(propertyDetailsPage.delegateToLettingAgentLink.locator).hasCount(0)
            }

            @Test
            fun `Keeping a delegated property occupied shows the check answers page and retains the delegation`(page: Page) {
                var propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(occupiedPropertyOwnershipId)
                assertThat(propertyDetailsPage.removeLettingAgentLink.locator).isVisible()
                propertyDetailsPage.propertyDetailsSummaryList.occupancyRow.clickFirstActionLinkAndWait()

                val updateOccupancyPage =
                    assertPageIs(page, OccupancyFormPagePropertyDetailsUpdate::class, occupiedPropertyUrlArguments)
                updateOccupancyPage.submitIsOccupied()
                val checkAnswersPage =
                    assertPageIs(
                        page,
                        UpdateOccupancyCheckYourAnswersPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )
                checkAnswersPage.confirm()

                // The property is still occupied, so the delegation is retained
                propertyDetailsPage =
                    assertPageIs(page, PropertyDetailsPageLandlordView::class, occupiedPropertyUrlArguments)
                assertThat(propertyDetailsPage.propertyDetailsSummaryList.occupancyRow.value).containsText("Yes")
                assertThat(propertyDetailsPage.removeLettingAgentLink.locator).isVisible()
            }

            @Test
            fun `Going back from the interruption returns to the occupancy page without saving the change`(page: Page) {
                val propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(occupiedPropertyOwnershipId)
                propertyDetailsPage.propertyDetailsSummaryList.occupancyRow.clickFirstActionLinkAndWait()
                val updateOccupancyPage =
                    assertPageIs(page, OccupancyFormPagePropertyDetailsUpdate::class, occupiedPropertyUrlArguments)

                updateOccupancyPage.submitIsVacant()
                val interruptionPage =
                    assertPageIs(
                        page,
                        OccupancyLettingAgentInterruptionPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )

                interruptionPage.goBackLink.clickAndWait()
                assertPageIs(page, OccupancyFormPagePropertyDetailsUpdate::class, occupiedPropertyUrlArguments)

                // The change was never confirmed, so the property is still occupied and still delegated
                val unchangedPropertyDetailsPage = navigator.goToPropertyDetailsLandlordView(occupiedPropertyOwnershipId)
                assertThat(unchangedPropertyDetailsPage.propertyDetailsSummaryList.occupancyRow.value).containsText("Yes")
                assertThat(unchangedPropertyDetailsPage.removeLettingAgentLink.locator).isVisible()
            }

            @Test
            fun `Making an undelegated property vacant skips the interruption`(page: Page) {
                val propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(undelegatedPropertyOwnershipId)
                propertyDetailsPage.propertyDetailsSummaryList.occupancyRow.clickFirstActionLinkAndWait()
                val updateOccupancyPage =
                    assertPageIs(page, OccupancyFormPagePropertyDetailsUpdate::class, undelegatedPropertyUrlArguments)

                updateOccupancyPage.submitIsVacant()

                val checkAnswersPage =
                    assertPageIs(
                        page,
                        UpdateOccupancyCheckYourAnswersPagePropertyDetailsUpdate::class,
                        undelegatedPropertyUrlArguments,
                    )
                checkAnswersPage.confirm()

                val updatedPropertyDetailsPage =
                    assertPageIs(page, PropertyDetailsPageLandlordView::class, undelegatedPropertyUrlArguments)
                assertThat(updatedPropertyDetailsPage.propertyDetailsSummaryList.occupancyRow.value).containsText("No")
            }

            @Test
            fun `A vacant property can be updated to occupied and defaults to providing tenancy details later`(page: Page) {
                val propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(vacantPropertyOwnershipId)
                propertyDetailsPage.propertyDetailsSummaryList.occupancyRow.clickFirstActionLinkAndWait()
                val updateOccupancyPage =
                    assertPageIs(page, OccupancyFormPagePropertyDetailsUpdate::class, vacantPropertyUrlArguments)

                updateOccupancyPage.submitIsOccupied()

                val checkAnswersPage =
                    assertPageIs(
                        page,
                        UpdateOccupancyCheckYourAnswersPagePropertyDetailsUpdate::class,
                        vacantPropertyUrlArguments,
                    )
                checkAnswersPage.confirm()

                val updatedPropertyDetailsPage =
                    assertPageIs(page, PropertyDetailsPageLandlordView::class, vacantPropertyUrlArguments)
                assertThat(updatedPropertyDetailsPage.propertyDetailsSummaryList.occupancyRow.value).containsText("Yes")
                assertThat(updatedPropertyDetailsPage.propertyDetailsSummaryList.tenancyRow.value).containsText("Provide")
            }

            @Test
            fun `Navigating directly to the interruption for an undelegated property redirects to the property record`(page: Page) {
                navigator.navigate(
                    UpdateOccupancyController.getUpdateOccupancyRoute(undelegatedPropertyOwnershipId) +
                        "/${OccupancyLettingAgentInterruptionStep.ROUTE_SEGMENT}",
                )
                assertPageIs(page, PropertyDetailsPageLandlordView::class, undelegatedPropertyUrlArguments)
            }

            @Test
            fun `A property delegated after the journey started still shows the interruption`(page: Page) {
                // Start the journey while the property has no letting agent, so any cached delegation would be false
                val propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(undelegatedPropertyOwnershipId)
                propertyDetailsPage.propertyDetailsSummaryList.occupancyRow.clickFirstActionLinkAndWait()
                val updateOccupancyPage =
                    assertPageIs(page, OccupancyFormPagePropertyDetailsUpdate::class, undelegatedPropertyUrlArguments)

                // The property is delegated elsewhere while the journey is in flight
                delegatePropertyToLettingAgent(undelegatedPropertyOwnershipId)

                updateOccupancyPage.submitIsVacant()

                // The interruption is shown, because the delegation is read live rather than from the journey state
                assertPageIs(
                    page,
                    OccupancyLettingAgentInterruptionPagePropertyDetailsUpdate::class,
                    undelegatedPropertyUrlArguments,
                )
            }

            @Test
            fun `The occupancy answer can be changed from the check answers page`(page: Page) {
                // The property starts occupied and delegated; make it vacant to reach the check answers page
                navigator
                    .goToPropertyDetailsLandlordView(occupiedPropertyOwnershipId)
                    .propertyDetailsSummaryList.occupancyRow
                    .clickFirstActionLinkAndWait()

                assertPageIs(page, OccupancyFormPagePropertyDetailsUpdate::class, occupiedPropertyUrlArguments)
                    .submitIsVacant()
                // Making a delegated property vacant shows the interruption before the check answers page
                assertPageIs(
                    page,
                    OccupancyLettingAgentInterruptionPagePropertyDetailsUpdate::class,
                    occupiedPropertyUrlArguments,
                ).submit()
                val checkAnswersPage =
                    assertPageIs(
                        page,
                        UpdateOccupancyCheckYourAnswersPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )
                assertThat(checkAnswersPage.summaryList.occupancyRow.value).containsText("No")

                // Change the answer back to occupied; keeping it occupied does not show the interruption
                checkAnswersPage.clickChangeOccupancy()
                assertPageIs(page, OccupancyFormPagePropertyDetailsUpdate::class, occupiedPropertyUrlArguments)
                    .submitIsOccupied()
                val updatedCheckAnswersPage =
                    assertPageIs(
                        page,
                        UpdateOccupancyCheckYourAnswersPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )
                assertThat(updatedCheckAnswersPage.summaryList.occupancyRow.value).containsText("Yes")

                // Submitting keeps the property occupied and retains the delegation
                updatedCheckAnswersPage.confirm()
                val propertyDetailsPage =
                    assertPageIs(page, PropertyDetailsPageLandlordView::class, occupiedPropertyUrlArguments)
                assertThat(propertyDetailsPage.propertyDetailsSummaryList.occupancyRow.value).containsText("Yes")
                assertThat(propertyDetailsPage.removeLettingAgentLink.locator).isVisible()
            }

            private fun delegatePropertyToLettingAgent(propertyOwnershipId: Long) {
                val propertyOwnership = propertyOwnershipRepository.findById(propertyOwnershipId).get()
                lettingAgentAccessRepository.save(
                    LettingAgentAccess(UUID.randomUUID(), "letting.agent@example.com", propertyOwnership),
                )
            }
        }

        @Nested
        inner class HouseholdsAndTenantsUpdates {
            @Test
            fun `A property can have just their number of households and people updated`(page: Page) {
                // Details page
                var propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(occupiedPropertyOwnershipId)
                propertyDetailsPage.propertyDetailsSummaryList.numberOfHouseholdsRow.clickFirstActionLinkAndWait()
                val updateNumberOfHouseholdsPage =
                    assertPageIs(
                        page,
                        NumberOfHouseholdsFormPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )

                // Update number of households
                val newNumberOfHouseholds = 1
                assertThat(updateNumberOfHouseholdsPage.header).containsText("Number of households")
                updateNumberOfHouseholdsPage.submitNumberOfHouseholds(newNumberOfHouseholds)
                val updateNumberOfPeoplePage =
                    assertPageIs(
                        page,
                        HouseholdsNumberOfPeopleFormPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )

                // Update number of people
                val newNumberOfPeople = 3
                assertThat(updateNumberOfPeoplePage.header).containsText("How many people live here in total?")
                updateNumberOfPeoplePage.submitNumOfPeople(newNumberOfPeople)
                val checkOccupancyAnswersPage =
                    assertPageIs(
                        page,
                        CheckHouseholdsAnswersPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )

                // Check occupancy answers
                assertThat(checkOccupancyAnswersPage.summaryList.numberOfHouseholdsRow).containsText(
                    newNumberOfHouseholds.toString(),
                )
                assertThat(checkOccupancyAnswersPage.summaryList.numberOfPeopleRow).containsText(newNumberOfPeople.toString())
                checkOccupancyAnswersPage.confirm()
                propertyDetailsPage =
                    assertPageIs(page, PropertyDetailsPageLandlordView::class, occupiedPropertyUrlArguments)

                // Check changes have occurred
                assertThat(propertyDetailsPage.propertyDetailsSummaryList.numberOfHouseholdsRow.value)
                    .containsText(newNumberOfHouseholds.toString())
                assertThat(propertyDetailsPage.propertyDetailsSummaryList.numberOfPeopleRow.value)
                    .containsText(newNumberOfPeople.toString())
            }

            @Test
            fun `Leading zeros are stripped from households and people on the CYA page`(page: Page) {
                // Details page
                val propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(occupiedPropertyOwnershipId)
                propertyDetailsPage.propertyDetailsSummaryList.numberOfHouseholdsRow.clickFirstActionLinkAndWait()
                val updateNumberOfHouseholdsPage =
                    assertPageIs(
                        page,
                        NumberOfHouseholdsFormPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )

                // Submit number of households with leading zeros
                updateNumberOfHouseholdsPage.submitNumberOfHouseholds("003")
                val updateNumberOfPeoplePage =
                    assertPageIs(
                        page,
                        HouseholdsNumberOfPeopleFormPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )

                // Submit number of people with leading zeros
                updateNumberOfPeoplePage.submitNumOfPeople("007")
                val checkOccupancyAnswersPage =
                    assertPageIs(
                        page,
                        CheckHouseholdsAnswersPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )

                // Check CYA page displays values without leading zeros
                assertThat(checkOccupancyAnswersPage.summaryList.numberOfHouseholdsRow).containsText("3")
                assertThat(checkOccupancyAnswersPage.summaryList.numberOfPeopleRow).containsText("7")
            }
        }

        @Nested
        inner class NumberOfBedroomsUpdates {
            @Test
            fun `A property can have just its number of bedrooms updated`(page: Page) {
                val newNumberOfBedrooms = 4
                // Details page
                var propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(occupiedPropertyOwnershipId)
                // Assert initial number of bedrooms is not 4
                assertThat(propertyDetailsPage.propertyDetailsSummaryList.numberOfBedroomsRow.value)
                    .not()
                    .containsText(newNumberOfBedrooms.toString())
                propertyDetailsPage.propertyDetailsSummaryList.numberOfBedroomsRow.clickFirstActionLinkAndWait()
                val updateNumberOfBedroomsPage =
                    assertPageIs(
                        page,
                        NumberOfBedroomsFormPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )

                // Update number of bedrooms
                assertThat(updateNumberOfBedroomsPage.header).containsText("Number of bedrooms")
                updateNumberOfBedroomsPage.submitNumOfBedrooms(newNumberOfBedrooms)
                propertyDetailsPage =
                    assertPageIs(page, PropertyDetailsPageLandlordView::class, occupiedPropertyUrlArguments)

                // Check change has occurred
                assertThat(propertyDetailsPage.propertyDetailsSummaryList.numberOfBedroomsRow.value)
                    .containsText(newNumberOfBedrooms.toString())
            }

            @Test
            fun `An unoccupied property can have its number of bedrooms updated on the standalone page`(page: Page) {
                val newNumberOfBedrooms = 4

                // Details page
                var propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(vacantPropertyOwnershipId)
                assertThat(propertyDetailsPage.propertyDetailsSummaryList.numberOfBedroomsRow).isVisible()
                propertyDetailsPage.propertyDetailsSummaryList.numberOfBedroomsRow.clickFirstActionLinkAndWait()
                val updateNumberOfBedroomsPage =
                    assertPageIs(page, NumberOfBedroomsFormPagePropertyDetailsUpdate::class, vacantPropertyUrlArguments)

                // Update number of bedrooms
                assertThat(updateNumberOfBedroomsPage.header).containsText("Number of bedrooms")
                updateNumberOfBedroomsPage.submitNumOfBedrooms(newNumberOfBedrooms)
                propertyDetailsPage =
                    assertPageIs(page, PropertyDetailsPageLandlordView::class, vacantPropertyUrlArguments)

                // Check change has occurred
                assertThat(propertyDetailsPage.propertyDetailsSummaryList.numberOfBedroomsRow.value)
                    .containsText(newNumberOfBedrooms.toString())
            }
        }

        @Nested
        inner class RentIncludesBills {
            @Test
            fun `The bills included change link starts the rent includes bills update journey`(page: Page) {
                // Arrange: set the rent to include bills so the bills included row is shown
                navigator
                    .goToPropertyDetailsLandlordView(occupiedPropertyOwnershipId)
                    .propertyDetailsSummaryList.rentIncludesBillsRow
                    .clickFirstActionLinkAndWait()
                assertPageIs(page, RentIncludesBillsFormPagePropertyDetailsUpdate::class, occupiedPropertyUrlArguments)
                    .submitIsIncluded()
                val billsIncludedPage =
                    assertPageIs(page, BillsIncludedFormPagePropertyDetailsUpdate::class, occupiedPropertyUrlArguments)
                billsIncludedPage.selectGasElectricityWater()
                billsIncludedPage.form.submit()
                assertPageIs(page, CheckRentIncludesBillsAnswersPagePropertyDetailsUpdate::class, occupiedPropertyUrlArguments)
                    .confirm()
                val propertyDetailsPage =
                    assertPageIs(page, PropertyDetailsPageLandlordView::class, occupiedPropertyUrlArguments)

                // Act
                propertyDetailsPage.propertyDetailsSummaryList.billsIncludedRow.clickFirstActionLinkAndWait()

                // Assert
                assertPageIs(page, RentIncludesBillsFormPagePropertyDetailsUpdate::class, occupiedPropertyUrlArguments)
            }

            @Test
            fun `A property can have its rent includes bills status updated`(page: Page) {
                // Details page
                var propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(occupiedPropertyOwnershipId)
                // Assert initial rent includes bills status is not Yes
                assertThat(propertyDetailsPage.propertyDetailsSummaryList.rentIncludesBillsRow.value)
                    .not()
                    .containsText("Yes")
                propertyDetailsPage.propertyDetailsSummaryList.rentIncludesBillsRow.clickFirstActionLinkAndWait()
                val updateRentIncludesBillsPage =
                    assertPageIs(
                        page,
                        RentIncludesBillsFormPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )

                // Update rent includes bills to yes
                assertThat(updateRentIncludesBillsPage.form.fieldsetHeading).containsText("Does the rent include any bills?")
                updateRentIncludesBillsPage.submitIsIncluded()
                val billsIncludedPage =
                    assertPageIs(
                        page,
                        BillsIncludedFormPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )

                // Update bills included
                val expectedBillsIncluded = "Gas, Electricity, Water"
                assertThat(billsIncludedPage.form.fieldsetHeading).containsText("Which bills are included?")
                billsIncludedPage.selectGasElectricityWater()
                billsIncludedPage.form.submit()
                val checkYourAnswersPage =
                    assertPageIs(
                        page,
                        CheckRentIncludesBillsAnswersPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )

                // Check answers
                assertThat(checkYourAnswersPage.summaryList.rentIncludesBillsRow).containsText("Yes")
                assertThat(checkYourAnswersPage.summaryList.billsIncludedRow).containsText(expectedBillsIncluded)
                checkYourAnswersPage.confirm()
                propertyDetailsPage =
                    assertPageIs(page, PropertyDetailsPageLandlordView::class, occupiedPropertyUrlArguments)

                assertThat(propertyDetailsPage.propertyDetailsSummaryList.rentIncludesBillsRow.value)
                    .containsText("Yes")
                assertThat(propertyDetailsPage.propertyDetailsSummaryList.billsIncludedRow).containsText(
                    expectedBillsIncluded,
                )
            }

            @Test
            fun `Changing the rent includes bills status from the CYA page updates the property with the correct values`(page: Page) {
                // start update journey
                var propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(occupiedPropertyOwnershipId)
                propertyDetailsPage.propertyDetailsSummaryList.rentIncludesBillsRow.clickFirstActionLinkAndWait()
                var updateRentIncludesBillsPage =
                    assertPageIs(
                        page,
                        RentIncludesBillsFormPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )
                // Select yes for rent includes bills
                updateRentIncludesBillsPage.submitIsIncluded()
                val billsIncludedPage =
                    assertPageIs(
                        page,
                        BillsIncludedFormPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )
                // Select bills included and submit
                billsIncludedPage.selectGasElectricityWater()
                billsIncludedPage.form.submit()
                var checkYourAnswersPage =
                    assertPageIs(
                        page,
                        CheckRentIncludesBillsAnswersPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )

                // Change rent includes bills answer to no
                checkYourAnswersPage.summaryList.rentIncludesBillsRow.clickFirstActionLinkAndWait()
                updateRentIncludesBillsPage =
                    assertPageIs(
                        page,
                        RentIncludesBillsFormPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )
                updateRentIncludesBillsPage.submitIsNotIncluded()
                checkYourAnswersPage =
                    assertPageIs(
                        page,
                        CheckRentIncludesBillsAnswersPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )

                // Confirm answers
                assertThat(checkYourAnswersPage.summaryList.rentIncludesBillsRow).containsText("No")
                assertThat(checkYourAnswersPage.summaryList.billsIncludedRow).isHidden()
                checkYourAnswersPage.confirm()
                propertyDetailsPage =
                    assertPageIs(page, PropertyDetailsPageLandlordView::class, occupiedPropertyUrlArguments)

                // Check update is correct
                assertThat(propertyDetailsPage.propertyDetailsSummaryList.rentIncludesBillsRow.value)
                    .containsText("No")
                assertThat(propertyDetailsPage.propertyDetailsSummaryList.billsIncludedRow).isHidden()
            }

            @Test
            fun `Changing the bills included answer from the CYA page updates the property with the correct values`(page: Page) {
                // Start update journey and reach the CYA page with bills included set
                val propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(occupiedPropertyOwnershipId)
                propertyDetailsPage.propertyDetailsSummaryList.rentIncludesBillsRow.clickFirstActionLinkAndWait()
                val updateRentIncludesBillsPage =
                    assertPageIs(
                        page,
                        RentIncludesBillsFormPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )
                updateRentIncludesBillsPage.submitIsIncluded()
                val initialBillsIncludedPage =
                    assertPageIs(
                        page,
                        BillsIncludedFormPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )
                initialBillsIncludedPage.selectGasElectricityWater()
                initialBillsIncludedPage.form.submit()
                var checkYourAnswersPage =
                    assertPageIs(
                        page,
                        CheckRentIncludesBillsAnswersPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )

                // Click the change link on the bills included row
                checkYourAnswersPage.summaryList.billsIncludedRow.clickFirstActionLinkAndWait()
                val billsIncludedPage =
                    assertPageIs(
                        page,
                        BillsIncludedFormPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )

                // Change the selection and submit
                billsIncludedPage.form.billsIncludedCheckboxes.checkCheckbox(BillsIncluded.COUNCIL_TAX.toString())
                billsIncludedPage.form.submit()
                checkYourAnswersPage =
                    assertPageIs(
                        page,
                        CheckRentIncludesBillsAnswersPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )

                // Confirm new value shown on CYA and persisted to property details
                val expectedBillsIncluded = "Gas, Electricity, Water, Council Tax"
                assertThat(checkYourAnswersPage.summaryList.billsIncludedRow).containsText(expectedBillsIncluded)
                checkYourAnswersPage.confirm()
                val updatedPropertyDetailsPage =
                    assertPageIs(page, PropertyDetailsPageLandlordView::class, occupiedPropertyUrlArguments)
                assertThat(updatedPropertyDetailsPage.propertyDetailsSummaryList.billsIncludedRow)
                    .containsText(expectedBillsIncluded)
            }
        }

        @Nested
        inner class FurnishedStatusUpdates {
            @Test
            fun `A property can have just its furniture status updated`(page: Page) {
                val newFurnishedStatusValue = "Partly furnished"
                // Details page
                var propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(occupiedPropertyOwnershipId)
                // Assert initial furnished status is not FurnishedStatus.PART_FURNISHED
                assertThat(propertyDetailsPage.propertyDetailsSummaryList.furnishedStatusRow.value)
                    .not()
                    .containsText(newFurnishedStatusValue)
                propertyDetailsPage.propertyDetailsSummaryList.furnishedStatusRow.clickFirstActionLinkAndWait()
                val updateFurnishedStatusPage =
                    assertPageIs(
                        page,
                        FurnishedStatusFormPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )

                // Update furnished status
                val newFurnishedStatus = FurnishedStatus.PART_FURNISHED
                assertThat(updateFurnishedStatusPage.form.fieldsetHeading)
                    .containsText("How is the property furnished?")
                updateFurnishedStatusPage.submitFurnishedStatus(newFurnishedStatus)
                propertyDetailsPage =
                    assertPageIs(page, PropertyDetailsPageLandlordView::class, occupiedPropertyUrlArguments)

                // Check change has occurred
                assertThat(propertyDetailsPage.propertyDetailsSummaryList.furnishedStatusRow.value)
                    .containsText(newFurnishedStatusValue)
            }
        }

        @Nested
        inner class RentFrequencyAndAmountUpdates {
            @Test
            fun `The rent amount change link starts the rent frequency and amount update journey`(page: Page) {
                val propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(occupiedPropertyOwnershipId)

                propertyDetailsPage.propertyDetailsSummaryList.rentAmountRow.clickFirstActionLinkAndWait()

                assertPageIs(page, RentFrequencyFormPagePropertyDetailsUpdate::class, occupiedPropertyUrlArguments)
            }

            @Test
            fun `A property can have its rentFrequency and amount updated`(page: Page) {
                val newRentFrequency = RentFrequency.WEEKLY
                val newRentFrequencyDisplayName = "Weekly"
                val newRentAmount = "200"
                // Details page
                var propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(occupiedPropertyOwnershipId)
                // Assert initial rent frequency is not newRentFrequency
                assertThat(propertyDetailsPage.propertyDetailsSummaryList.rentFrequencyRow.value)
                    .not()
                    .containsText(newRentFrequencyDisplayName)
                // Assert initial rent amount is not newRentAmount
                assertThat(propertyDetailsPage.propertyDetailsSummaryList.rentAmountRow.value)
                    .not()
                    .containsText(newRentAmount)
                propertyDetailsPage.propertyDetailsSummaryList.rentFrequencyRow.clickFirstActionLinkAndWait()
                val rentFrequencyPage =
                    assertPageIs(
                        page,
                        RentFrequencyFormPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )

                // Update rent frequency
                assertThat(rentFrequencyPage.header).containsText("How often do you charge rent?")
                rentFrequencyPage.selectRentFrequency(newRentFrequency)
                rentFrequencyPage.form.submit()
                val rentAmountPage =
                    assertPageIs(page, RentAmountFormPagePropertyDetailsUpdate::class, occupiedPropertyUrlArguments)

                // Update rent amount
                assertThat(rentAmountPage.header).containsText("Rent charged each week")
                rentAmountPage.submitRentAmount(newRentAmount)
                val checkYourAnswersPage =
                    assertPageIs(
                        page,
                        CheckRentFrequencyAndAmountAnswersPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )

                // Check answers
                assertThat(checkYourAnswersPage.summaryList.rentFrequencyRow).containsText(
                    newRentFrequencyDisplayName,
                )
                assertThat(checkYourAnswersPage.summaryList.rentAmountRow.value).hasText("£200.00")
                checkYourAnswersPage.confirm()
                propertyDetailsPage =
                    assertPageIs(page, PropertyDetailsPageLandlordView::class, occupiedPropertyUrlArguments)

                assertThat(propertyDetailsPage.propertyDetailsSummaryList.rentFrequencyRow).containsText(
                    newRentFrequencyDisplayName,
                )
                assertThat(propertyDetailsPage.propertyDetailsSummaryList.rentAmountRow.value).hasText("£200.00")
            }

            @Test
            fun `Leading zeros are stripped from rent amount on the CYA page`(page: Page) {
                // Details page
                val propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(occupiedPropertyOwnershipId)
                propertyDetailsPage.propertyDetailsSummaryList.rentFrequencyRow.clickFirstActionLinkAndWait()
                val rentFrequencyPage =
                    assertPageIs(
                        page,
                        RentFrequencyFormPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )

                // Submit any rent frequency
                rentFrequencyPage.selectRentFrequency(RentFrequency.MONTHLY)
                rentFrequencyPage.form.submit()
                val rentAmountPage =
                    assertPageIs(page, RentAmountFormPagePropertyDetailsUpdate::class, occupiedPropertyUrlArguments)

                // Submit rent amount with leading zeros
                rentAmountPage.submitRentAmount("00500.50")
                val checkYourAnswersPage =
                    assertPageIs(
                        page,
                        CheckRentFrequencyAndAmountAnswersPagePropertyDetailsUpdate::class,
                        occupiedPropertyUrlArguments,
                    )

                // Check CYA page displays value without leading zeros
                assertThat(checkYourAnswersPage.summaryList.rentAmountRow).containsText("£500.50")
            }
        }
    }

    @Nested
    inner class PropertyManagerUpdates {
        private val propertyWithoutPropertyManagerId = 1L
        private val propertyWithoutPropertyManagerUrlArguments =
            mapOf("propertyOwnershipId" to propertyWithoutPropertyManagerId.toString())
        private val propertyWithPropertyManagerId = 37L
        private val propertyWithPropertyManagerUrlArguments =
            mapOf("propertyOwnershipId" to propertyWithPropertyManagerId.toString())

        @Test
        fun `a property manager can be added to a property without one`(page: Page) {
            navigator.navigateToUpdatePropertyManagerJourney(propertyWithoutPropertyManagerId)
            val propertyManagerPage =
                assertPageIs(page, PropertyManagerFormPagePropertyDetailsUpdate::class, propertyWithoutPropertyManagerUrlArguments)
            propertyManagerPage.submitYes()

            val detailsPage =
                assertPageIs(page, PropertyManagerDetailsFormPagePropertyDetailsUpdate::class, propertyWithoutPropertyManagerUrlArguments)
            detailsPage.submitDetails("New Agent", "new.agent@example.com")

            val checkPage =
                assertPageIs(page, CheckPropertyManagerPagePropertyDetailsUpdate::class, propertyWithoutPropertyManagerUrlArguments)
            assertThat(checkPage.propertyManagerCard.summaryList.emailAddressRow.value).containsText("new.agent@example.com")
            assertThat(checkPage.form.submitButton).hasText("Confirm and submit update")
            checkPage.confirm()

            val propertyDetailsPage =
                assertPageIs(page, PropertyDetailsPageLandlordView::class, propertyWithoutPropertyManagerUrlArguments)
            assertEquals(PEOPLE_RESPONSIBLE_FRAGMENT, propertyDetailsPage.tabs.activeTabPanelId)
            assertEquals("New Agent", propertyDetailsPage.propertyManagerCard.title.getText())
            assertThat(propertyDetailsPage.propertyManagerCard.summaryList.emailAddressRow.value).containsText("new.agent@example.com")
        }

        @Test
        fun `the back link on the first page returns to the people responsible tab when there is no property manager`(page: Page) {
            navigator.navigateToUpdatePropertyManagerJourney(propertyWithoutPropertyManagerId)
            val propertyManagerPage =
                assertPageIs(page, PropertyManagerFormPagePropertyDetailsUpdate::class, propertyWithoutPropertyManagerUrlArguments)

            propertyManagerPage.backLink.clickAndWait()

            val propertyDetailsPage =
                assertPageIs(page, PropertyDetailsPageLandlordView::class, propertyWithoutPropertyManagerUrlArguments)
            assertEquals(PEOPLE_RESPONSIBLE_FRAGMENT, propertyDetailsPage.tabs.activeTabPanelId)
        }

        @Test
        fun `an existing property manager's details can be changed`(page: Page) {
            val originalPropertyManager =
                propertyOwnershipRepository.findByIdAndIsActiveTrue(propertyWithPropertyManagerId)!!.propertyManager!!

            navigator.navigateToUpdatePropertyManagerJourney(propertyWithPropertyManagerId)
            val checkPage =
                assertPageIs(page, CheckPropertyManagerPagePropertyDetailsUpdate::class, propertyWithPropertyManagerUrlArguments)
            assertThat(checkPage.propertyManagerCard.summaryList.emailAddressRow.value).containsText(originalPropertyManager.email)
            checkPage.clickChangeAndWait()

            val detailsPage =
                assertPageIs(page, PropertyManagerDetailsFormPagePropertyDetailsUpdate::class, propertyWithPropertyManagerUrlArguments)
            assertThat(detailsPage.form.nameInput.locator).hasValue(originalPropertyManager.name)
            detailsPage.submitDetails("Changed Agent", "changed.agent@example.com")

            assertPageIs(page, CheckPropertyManagerPagePropertyDetailsUpdate::class, propertyWithPropertyManagerUrlArguments).confirm()

            val propertyDetailsPage =
                assertPageIs(page, PropertyDetailsPageLandlordView::class, propertyWithPropertyManagerUrlArguments)
            assertEquals(PEOPLE_RESPONSIBLE_FRAGMENT, propertyDetailsPage.tabs.activeTabPanelId)
            assertEquals("Changed Agent", propertyDetailsPage.propertyManagerCard.title.getText())
            assertThat(propertyDetailsPage.propertyManagerCard.summaryList.emailAddressRow.value).containsText("changed.agent@example.com")
            assertEquals(
                originalPropertyManager.id,
                propertyOwnershipRepository.findByIdAndIsActiveTrue(propertyWithPropertyManagerId)!!.propertyManager?.id,
            )
        }

        @Test
        fun `the back link on the check page goes to the details page when the property already has a property manager`(page: Page) {
            navigator.navigateToUpdatePropertyManagerJourney(propertyWithPropertyManagerId)
            val checkPage =
                assertPageIs(page, CheckPropertyManagerPagePropertyDetailsUpdate::class, propertyWithPropertyManagerUrlArguments)

            checkPage.backLink.clickAndWait()

            assertPageIs(page, PropertyManagerDetailsFormPagePropertyDetailsUpdate::class, propertyWithPropertyManagerUrlArguments)
        }

        @Test
        fun `the back link on the check page goes to the details page after adding a property manager`(page: Page) {
            navigator.navigateToUpdatePropertyManagerJourney(propertyWithoutPropertyManagerId)
            assertPageIs(page, PropertyManagerFormPagePropertyDetailsUpdate::class, propertyWithoutPropertyManagerUrlArguments).submitYes()
            assertPageIs(page, PropertyManagerDetailsFormPagePropertyDetailsUpdate::class, propertyWithoutPropertyManagerUrlArguments)
                .submitDetails("New Agent", "new.agent@example.com")
            val checkPage =
                assertPageIs(page, CheckPropertyManagerPagePropertyDetailsUpdate::class, propertyWithoutPropertyManagerUrlArguments)

            checkPage.backLink.clickAndWait()

            assertPageIs(page, PropertyManagerDetailsFormPagePropertyDetailsUpdate::class, propertyWithoutPropertyManagerUrlArguments)
        }

        @Test
        fun `an existing property manager can be removed`(page: Page) {
            val propertyManagerCount = propertyManagerRepository.count()

            navigator.navigateToUpdatePropertyManagerJourney(propertyWithPropertyManagerId)
            assertPageIs(page, CheckPropertyManagerPagePropertyDetailsUpdate::class, propertyWithPropertyManagerUrlArguments)
                .clickRemoveAndWait()
            assertPageIs(page, RemovePropertyManagerFormPagePropertyDetailsUpdate::class, propertyWithPropertyManagerUrlArguments)
                .submitYes()
            assertPageIs(page, PropertyManagerFormPagePropertyDetailsUpdate::class, propertyWithPropertyManagerUrlArguments).submitNo()

            val checkYourAnswersPage =
                assertPageIs(
                    page,
                    UpdatePropertyManagerCheckYourAnswersPagePropertyDetailsUpdate::class,
                    propertyWithPropertyManagerUrlArguments,
                )
            assertThat(checkYourAnswersPage.summaryList.usingPropertyManagerRow.value).containsText("No, I manage this property")
            assertThat(checkYourAnswersPage.form.submitButton).hasText("Confirm and submit update")
            checkYourAnswersPage.confirm()

            val propertyDetailsPage =
                assertPageIs(page, PropertyDetailsPageLandlordView::class, propertyWithPropertyManagerUrlArguments)
            assertEquals(PEOPLE_RESPONSIBLE_FRAGMENT, propertyDetailsPage.tabs.activeTabPanelId)
            assertThat(propertyDetailsPage.propertyManagerNotUsedSummaryList.usingPropertyManagerRow.value)
                .containsText("No, I manage this property")
            assertEquals(propertyManagerCount - 1, propertyManagerRepository.count())
        }

        @Test
        fun `answering no on a property without a property manager returns to the people responsible tab`(page: Page) {
            navigator.navigateToUpdatePropertyManagerJourney(propertyWithoutPropertyManagerId)
            assertPageIs(page, PropertyManagerFormPagePropertyDetailsUpdate::class, propertyWithoutPropertyManagerUrlArguments).submitNo()
            assertPageIs(
                page,
                UpdatePropertyManagerCheckYourAnswersPagePropertyDetailsUpdate::class,
                propertyWithoutPropertyManagerUrlArguments,
            ).confirm()

            val propertyDetailsPage =
                assertPageIs(page, PropertyDetailsPageLandlordView::class, propertyWithoutPropertyManagerUrlArguments)
            assertEquals(PEOPLE_RESPONSIBLE_FRAGMENT, propertyDetailsPage.tabs.activeTabPanelId)
        }

        @Test
        fun `the change link on the check your answers page returns to the property manager question`(page: Page) {
            navigator.navigateToUpdatePropertyManagerJourney(propertyWithoutPropertyManagerId)
            assertPageIs(page, PropertyManagerFormPagePropertyDetailsUpdate::class, propertyWithoutPropertyManagerUrlArguments).submitNo()

            assertPageIs(
                page,
                UpdatePropertyManagerCheckYourAnswersPagePropertyDetailsUpdate::class,
                propertyWithoutPropertyManagerUrlArguments,
            ).clickChangeAndWait()

            assertPageIs(page, PropertyManagerFormPagePropertyDetailsUpdate::class, propertyWithoutPropertyManagerUrlArguments)
        }

        @Test
        fun `entering the journey part-way through redirects to the people responsible tab`(page: Page) {
            navigator.navigateToUpdatePropertyManagerJourney(propertyWithPropertyManagerId, PropertyManagerStep.ROUTE_SEGMENT)

            val propertyDetailsPage =
                assertPageIs(page, PropertyDetailsPageLandlordView::class, propertyWithPropertyManagerUrlArguments)
            assertEquals(PEOPLE_RESPONSIBLE_FRAGMENT, propertyDetailsPage.tabs.activeTabPanelId)
        }
    }
}
