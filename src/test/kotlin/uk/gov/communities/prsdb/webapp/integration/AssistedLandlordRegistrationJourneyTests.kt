package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.bean.override.mockito.MockitoBean
import uk.gov.communities.prsdb.webapp.database.repository.IndividualLandlordRepository
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BaseComponent.Companion.assertThat
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.SystemOperatorDashboardPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage.Companion.assertPageIs
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.AddressInUkFormPageAssistedLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.CheckAnswersPageAssistedLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.ConfirmationPageAssistedLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.DateOfBirthFormPageAssistedLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.LookupAddressFormPageAssistedLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.NameFormPageAssistedLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.PhoneNumberFormPageAssistedLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.PrivacyNoticePageAssistedLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.SelectAddressFormPageAssistedLandlordRegistration
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.LandlordRegistrationConfirmationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.AssistedLandlordRegistrationConfirmationLetter
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplateModel
import uk.gov.communities.prsdb.webapp.services.EmailNotificationService
import uk.gov.communities.prsdb.webapp.services.LetterNotificationService

class AssistedLandlordRegistrationJourneyTests : IntegrationTestWithMutableData(listOf("data-mockuser-system-operator.sql")) {
    @Autowired
    private lateinit var landlordRepository: IndividualLandlordRepository

    @MockitoBean
    private lateinit var confirmationEmailSender: EmailNotificationService<LandlordRegistrationConfirmationEmail>

    @MockitoBean
    private lateinit var letterNotificationService: LetterNotificationService<LetterTemplateModel>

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
        assertPageIs(page, SelectAddressFormPageAssistedLandlordRegistration::class).form.apply {
            addressRadios.selectValue("1 PRSDB Square, EG1 2AA")
            submit()
        }

        // CYA
        var cya = assertPageIs(page, CheckAnswersPageAssistedLandlordRegistration::class)
        assertThat(cya.summaryList.homeAddressRow.valueLines)
            .hasText(arrayOf("1 PRSDB Square", "EG1 2AA", "England"))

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

        verify(confirmationEmailSender, never()).sendEmail(any(), any())
        val letter = argumentCaptor<AssistedLandlordRegistrationConfirmationLetter>()
        verify(letterNotificationService).sendLetter(any(), letter.capture())
        assertEquals(lrn, letter.firstValue.lrn)
        assertEquals(
            listOf(
                "Name: Updated landlord",
                "Date of birth: 2 January 1980",
                "Phone number: 07123456789",
                "Home address:",
                "1 PRSDB Square",
                "EG1 2AA",
                "England",
            ).joinToString("\n"),
            letter.firstValue.registrationDetails,
        )
    }
}
