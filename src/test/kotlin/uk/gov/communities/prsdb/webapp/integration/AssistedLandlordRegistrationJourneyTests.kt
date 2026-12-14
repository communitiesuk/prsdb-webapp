package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.verify
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.bean.override.mockito.MockitoBean
import uk.gov.communities.prsdb.webapp.constants.ACT_AS_LANDLORD
import uk.gov.communities.prsdb.webapp.constants.ADS_USER_SENTINEL_EMAIL_ADDRESS
import uk.gov.communities.prsdb.webapp.constants.MANUAL_ADDRESS_CHOSEN
import uk.gov.communities.prsdb.webapp.database.repository.IndividualLandlordRepository
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BaseComponent.Companion.assertThat
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.SystemOperatorDashboardPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage.Companion.assertPageIs
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.AddressInUkFormPageAssistedLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.CheckAnswersPageAssistedLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.ConfirmationPageAssistedLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.DateOfBirthFormPageAssistedLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.LookupAddressFormPageAssistedLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.ManualAddressFormPageAssistedLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.NameFormPageAssistedLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.PhoneNumberFormPageAssistedLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.PrivacyNoticePageAssistedLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.SelectAddressFormPageAssistedLandlordRegistration
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.LandlordRegistrationConfirmationEmail
import uk.gov.communities.prsdb.webapp.services.EmailNotificationService

class AssistedLandlordRegistrationJourneyTests : IntegrationTestWithMutableData(listOf("data-mockuser-system-operator.sql")) {
    @Autowired
    private lateinit var landlordRepository: IndividualLandlordRepository

    @MockitoBean
    private lateinit var confirmationEmailSender: EmailNotificationService<LandlordRegistrationConfirmationEmail>

    @BeforeEach
    fun enableAssistedRegistration() {
        featureFlagManager.enableFeature(ACT_AS_LANDLORD)
    }

    @Test
    fun `operator can register an individual landlord`(page: Page) {
        navigator.navigateToAssistedLandlordRegistration()

        // Privacy notice
        assertPageIs(page, PrivacyNoticePageAssistedLandlordRegistration::class).agreeAndSubmit()

        // Identity
        assertPageIs(page, NameFormPageAssistedLandlordRegistration::class).form.apply {
            nameInput.fill("Landlord")
            submit()
        }
        assertPageIs(page, DateOfBirthFormPageAssistedLandlordRegistration::class).form.apply {
            dayInput.fill("2")
            monthInput.fill("1")
            yearInput.fill("1980")
            submit()
        }

        // Phone number
        assertPageIs(page, PhoneNumberFormPageAssistedLandlordRegistration::class).form.apply {
            phoneNumberInput.fill("07123456789")
            submit()
        }

        // Location
        assertPageIs(page, AddressInUkFormPageAssistedLandlordRegistration::class).submitYes()
        assertPageIs(page, LookupAddressFormPageAssistedLandlordRegistration::class).form.apply {
            postcodeInput.fill("EG1 2AA")
            houseNameOrNumberInput.fill("1")
            submit()
        }
        assertPageIs(page, SelectAddressFormPageAssistedLandlordRegistration::class).selectAddressAndSubmit(MANUAL_ADDRESS_CHOSEN)
        assertPageIs(page, ManualAddressFormPageAssistedLandlordRegistration::class).submitAddress(
            addressLineOne = "1 Example Road",
            addressLineTwo = "Example Estate",
            townOrCity = "Townville",
            county = "Exampleshire",
            postcode = "EG1 2AA",
        )

        // CYA
        var cya = assertPageIs(page, CheckAnswersPageAssistedLandlordRegistration::class)
        assertThat(cya.summaryList.homeAddressRow.valueLines)
            .hasText(arrayOf("1 Example Road", "Example Estate", "Townville", "Exampleshire", "EG1 2AA", "England"))

        // Steps that are not part of the assisted journey should not be present in the summary list
        assertThat(cya.summaryList.landlordTypeRow).hasCount(0)
        assertThat(cya.summaryList.emailRow).hasCount(0)

        // Changing answers should work for fields in the summary list
        cya.summaryList.nameRow.clickFirstActionLinkAndWait()
        assertPageIs(page, NameFormPageAssistedLandlordRegistration::class).form.apply {
            nameInput.fill("Updated landlord")
            submit()
        }
        cya = assertPageIs(page, CheckAnswersPageAssistedLandlordRegistration::class)
        assertThat(cya.summaryList.nameRow.value).containsText("Updated landlord")
        cya.confirmAndSubmit()

        // Confirmation
        val landlord = landlordRepository.findAll().single { it.name == "Updated landlord" }
        val lrn = RegistrationNumberDataModel.fromRegistrationNumber(landlord.registrationNumber).toString()
        val confirmationPage = assertPageIs(page, ConfirmationPageAssistedLandlordRegistration::class)
        assertEquals(lrn, confirmationPage.confirmationBanner.registrationNumberText)
        confirmationPage.goToDashboardButton.clickAndWait()
        assertPageIs(page, SystemOperatorDashboardPage::class)

        verify(confirmationEmailSender).sendEmail(eq(ADS_USER_SENTINEL_EMAIL_ADDRESS), any())
    }
}
