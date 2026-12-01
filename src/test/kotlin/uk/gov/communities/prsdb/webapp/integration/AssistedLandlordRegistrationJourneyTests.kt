package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.Mockito.verifyNoInteractions
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.bean.override.mockito.MockitoBean
import uk.gov.communities.prsdb.webapp.constants.ACT_AS_LANDLORD
import uk.gov.communities.prsdb.webapp.database.repository.IndividualLandlordRepository
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BaseComponent.Companion.assertThat
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.SystemOperatorDashboardPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage.Companion.assertPageIs
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.AssistedAddressInUkFormPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.AssistedCheckAnswersPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.AssistedConfirmationPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.AssistedDateOfBirthFormPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.AssistedLookupAddressFormPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.AssistedNameFormPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.AssistedPhoneNumberFormPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.AssistedPrivacyNoticePageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.AssistedSelectAddressFormPageLandlordRegistration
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
        assertPageIs(page, AssistedPrivacyNoticePageLandlordRegistration::class).agreeAndSubmit()

        // Identity
        assertPageIs(page, AssistedNameFormPageLandlordRegistration::class).form.apply {
            nameInput.fill("Landlord")
            submit()
        }
        assertPageIs(page, AssistedDateOfBirthFormPageLandlordRegistration::class).form.apply {
            dayInput.fill("2")
            monthInput.fill("1")
            yearInput.fill("1980")
            submit()
        }

        // Phone number
        assertPageIs(page, AssistedPhoneNumberFormPageLandlordRegistration::class).form.apply {
            phoneNumberInput.fill("07123456789")
            submit()
        }

        // Location
        assertPageIs(page, AssistedAddressInUkFormPageLandlordRegistration::class).submitYes()
        assertPageIs(page, AssistedLookupAddressFormPageLandlordRegistration::class).form.apply {
            postcodeInput.fill("EG1 2AA")
            houseNameOrNumberInput.fill("1")
            submit()
        }
        assertPageIs(page, AssistedSelectAddressFormPageLandlordRegistration::class).form.apply {
            addressRadios.selectValue("1 PRSDB Square, EG1 2AA")
            submit()
        }

        // CYA
        var cya = assertPageIs(page, AssistedCheckAnswersPageLandlordRegistration::class)

        // Steps that are not part of the assisted journey should not be present in the summary list
        assertThat(cya.summaryList.landlordTypeRow).hasCount(0)
        assertThat(cya.summaryList.emailRow).hasCount(0)

        // Changing answers should work for fields in the summary list
        cya.summaryList.nameRow.clickFirstActionLinkAndWait()
        assertPageIs(page, AssistedNameFormPageLandlordRegistration::class).form.apply {
            nameInput.fill("Updated landlord")
            submit()
        }
        cya = assertPageIs(page, AssistedCheckAnswersPageLandlordRegistration::class)
        assertThat(cya.summaryList.nameRow.value).containsText("Updated landlord")
        cya.confirmAndSubmit()

        // Confirmation
        val landlord = landlordRepository.findAll().single { it.name == "Updated landlord" }
        val lrn = RegistrationNumberDataModel.fromRegistrationNumber(landlord.registrationNumber).toString()
        val confirmationPage = assertPageIs(page, AssistedConfirmationPageLandlordRegistration::class)
        assertEquals(lrn, confirmationPage.confirmationBanner.registrationNumberText)
        confirmationPage.goToDashboardLink.clickAndWait()
        assertPageIs(page, SystemOperatorDashboardPage::class)

        verifyNoInteractions(confirmationEmailSender)
    }
}
