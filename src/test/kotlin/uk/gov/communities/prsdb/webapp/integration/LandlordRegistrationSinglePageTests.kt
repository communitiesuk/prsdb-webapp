package uk.gov.communities.prsdb.webapp.integration

import com.google.i18n.phonenumbers.PhoneNumberUtil
import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import uk.gov.communities.prsdb.webapp.config.interceptors.RobotsTagInterceptor.Companion.X_ROBOTS_TAG_HEADER
import uk.gov.communities.prsdb.webapp.config.interceptors.RobotsTagInterceptor.Companion.X_ROBOTS_TAG_VALUE
import uk.gov.communities.prsdb.webapp.constants.LANDLORD_PRIVACY_NOTICE_URL
import uk.gov.communities.prsdb.webapp.controllers.RegisterLandlordController.Companion.LANDLORD_REGISTRATION_START_PAGE_ROUTE
import uk.gov.communities.prsdb.webapp.helpers.DateTimeHelper
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BaseComponent
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.ErrorPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.LandlordDashboardPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage.Companion.assertPageIs
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.CheckAnswersPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.EmailFormPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.LandlordTypeFormPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.LookupAddressFormPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.ManualAddressFormPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.NoAddressFoundFormPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.NonUkAddressFormPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.ServiceInformationStartPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.testHelpers.extensions.getFormattedInternationalPhoneNumber
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LandlordRegistrationSinglePageTests : IntegrationTestWithImmutableData("data-mockuser-not-landlord.sql") {
    private val phoneNumberUtil = PhoneNumberUtil.getInstance()

    @Nested
    inner class LandlordRegistrationServiceInformationStartPage {
        @Test
        fun `registerAsALandlord renders`() {
            val landlordRegistrationServiceInformationPage = navigator.goToLandlordRegistrationServiceInformationStartPage()
            BaseComponent
                .assertThat(
                    landlordRegistrationServiceInformationPage.heading,
                ).containsText("Register your rental property: private beta")
        }

        // This checks the X-Robots-Tag header on a general public page, not anything specific to landlord registration.
        // If this test is ever deleted, add an equivalent integration test for another public page.
        @Test
        fun `registerAsALandlord tells search engines not to index the page`(page: Page) {
            val response = navigator.navigate(LANDLORD_REGISTRATION_START_PAGE_ROUTE)

            assertEquals(X_ROBOTS_TAG_VALUE, response?.headerValue(X_ROBOTS_TAG_HEADER))
            assertPageIs(page, ServiceInformationStartPageLandlordRegistration::class)
        }
    }

    @Nested
    inner class AlreadyRegistered : NestedIntegrationTestWithImmutableData("data-local.sql") {
        @Test
        fun `the 'Start' button directs a registered landlord to the landlord dashboard page`(page: Page) {
            val startPage = navigator.goToLandlordRegistrationServiceInformationStartPage()
            startPage.startButton.clickAndWait()
            val dashboardPage = assertPageIs(page, LandlordDashboardPage::class)
            BaseComponent.assertThat(dashboardPage.dashboardBannerHeading).containsText("Alexander Smith")
        }

        @Test
        fun `navigating to the Privacy Notice page directs a registered landlord to the landlord dashboard page`(page: Page) {
            navigator.navigateToLandlordRegistrationPrivacyNoticePage()
            val dashboardPage = assertPageIs(page, LandlordDashboardPage::class)
            BaseComponent.assertThat(dashboardPage.dashboardBannerHeading).containsText("Alexander Smith")
        }

        @Test
        fun `navigating to a later registration step directs a registered landlord to the landlord dashboard page`(page: Page) {
            navigator.navigateToLandlordRegistrationLandlordTypePage()
            val dashboardPage = assertPageIs(page, LandlordDashboardPage::class)
            BaseComponent.assertThat(dashboardPage.dashboardBannerHeading).containsText("Alexander Smith")
        }
    }

    @Nested
    inner class LandlordRegistrationStepPrivacyNotice {
        @Test
        fun `Submitting without agreeing to privacy notice returns an error`() {
            val privacyNoticePage = navigator.goToLandlordRegistrationPrivacyNoticePage()
            privacyNoticePage.submitWithoutAgreeing()
            assertThat(
                privacyNoticePage.form.getErrorMessage(),
            ).containsText("You must confirm you have read the privacy notice to continue")
        }

        @Test
        fun `The privacy notice link goes to the GOV UK landlord privacy notice`() {
            val privacyNoticePage = navigator.goToLandlordRegistrationPrivacyNoticePage()
            BaseComponent.assertThat(privacyNoticePage.privacyNoticeLink).hasAttribute("href", LANDLORD_PRIVACY_NOTICE_URL)
        }
    }

    @Nested
    inner class LandlordRegistrationStepName {
        @Test
        fun `The name input has the name autocomplete attribute`() {
            val namePage = navigator.skipToLandlordRegistrationNamePage()
            assertThat(namePage.form.nameInput.locator).hasAttribute("autocomplete", "name")
        }

        @Test
        fun `Submitting an empty name returns an error`() {
            val namePage = navigator.skipToLandlordRegistrationNamePage()
            namePage.submitName("")
            assertThat(namePage.form.getErrorMessage()).containsText("You must enter your full name")
        }
    }

    @Nested
    inner class LandlordRegistrationStepDateOfBirth {
        @Test
        fun `The date inputs have the date of birth autocomplete attributes`() {
            val dateOfBirthPage = navigator.skipToLandlordRegistrationDateOfBirthPage()
            assertThat(dateOfBirthPage.form.dayInput.locator).hasAttribute("autocomplete", "bday-day")
            assertThat(dateOfBirthPage.form.monthInput.locator).hasAttribute("autocomplete", "bday-month")
            assertThat(dateOfBirthPage.form.yearInput.locator).hasAttribute("autocomplete", "bday-year")
        }

        @ParameterizedTest
        @CsvSource(
            "'','','',Enter a date",
            "'',11,1990,You must include a day",
            "12,'',1990,You must include a month",
            "12,11,'',You must include a year",
            "'','',1990,You must include a day and a month",
            "12,'','',You must include a month and a year",
            "'',11,'',You must include a day and a year",
            "'',0,190,You must include a day",
            "0,'',190,You must include a month",
            "0,0,'',You must include a year",
            "'','',190,You must include a day and a month",
            "0,'','',You must include a month and a year",
        )
        fun `Submitting any empty fields returns an error`(
            day: String,
            month: String,
            year: String,
            expectedErrorMessage: String,
        ) {
            val dateOfBirthPage = navigator.skipToLandlordRegistrationDateOfBirthPage()
            dateOfBirthPage.submitDate(day, month, year)
            assertThat(dateOfBirthPage.form.getErrorMessage()).containsText(expectedErrorMessage)
        }

        @ParameterizedTest
        @CsvSource(
            "32,11,1990,Day must be a whole number between 1 and 31",
            "0,11,1990,Day must be a whole number between 1 and 31",
            "ABC,11,1990,Day must be a whole number between 1 and 31",
            "12,13,1990,Month must be a whole number between 1 and 12",
            "12,0,1990,Month must be a whole number between 1 and 12",
            "12,ABC,1990,Month must be a whole number between 1 and 12",
            "12,11,190,Year must be a whole number greater than 1899",
            "12,11,ABC,Year must be a whole number greater than 1899",
            "0,0,1990,Day must be a whole number between 1 and 31. Month must be a whole number between 1 and 12",
            "0,11,190,Day must be a whole number between 1 and 31. Year must be a whole number greater than 1899",
            "1,0,190,Month must be a whole number between 1 and 12. Year must be a whole number greater than 1899",
            "0,0,190,Day must be a whole number between 1 and 31. Month must be a whole number between 1 and 12. " +
                "Year must be a whole number greater than 1899",
        )
        fun `Submitting invalid day, month, or year returns an error`(
            day: String,
            month: String,
            year: String,
            expectedErrorMessage: String,
        ) {
            val dateOfBirthPage = navigator.skipToLandlordRegistrationDateOfBirthPage()
            dateOfBirthPage.submitDate(day, month, year)
            assertThat(dateOfBirthPage.form.getErrorMessage()).containsText(expectedErrorMessage)
        }

        // This tests the shared date input template fragment used by date form pages, rather than anything specific to this page.
        // If it fails, check that fragment's error message markup.
        // If this test is removed, add an equivalent to another page that uses the same fragment.
        @Test
        fun `Date error message includes a visually hidden error prefix`() {
            val dateOfBirthPage = navigator.skipToLandlordRegistrationDateOfBirthPage()
            dateOfBirthPage.submitDate("", "", "")
            assertThat(dateOfBirthPage.form.getErrorMessage().locator(".govuk-visually-hidden")).containsText("Error:")
        }

        @Nested
        inner class AgeValidation {
            private val dateTimeHelper = DateTimeHelper()

            private val currentDate = dateTimeHelper.getCurrentDateInUK()

            @Test
            fun `Submitting a valid date of birth for the minimum age redirects to the next page`(page: Page) {
                val date = currentDate.minus(DatePeriod(years = 18))
                val dateOfBirthPage = navigator.skipToLandlordRegistrationDateOfBirthPage()
                dateOfBirthPage.submitDate(date)
                assertPageIs(page, EmailFormPageLandlordRegistration::class)
            }

            @Test
            fun `Submitting a valid date of birth for the maximum age redirects to the next page`(page: Page) {
                val date = currentDate.minus(DatePeriod(years = 121)).plus(DatePeriod(days = 1))
                val dateOfBirthPage = navigator.skipToLandlordRegistrationDateOfBirthPage()
                dateOfBirthPage.submitDate(date)
                assertPageIs(page, EmailFormPageLandlordRegistration::class)
            }

            @Test
            fun `Submitting any invalid date for the minimum age returns an error`() {
                val date = currentDate.minus(DatePeriod(years = 18)).plus(DatePeriod(days = 1))
                val dateOfBirthPage = navigator.skipToLandlordRegistrationDateOfBirthPage()
                dateOfBirthPage.submitDate(date)
                assertThat(dateOfBirthPage.form.getErrorMessage()).containsText("The minimum age to register as a landlord is 18")
            }

            @Test
            fun `Submitting any invalid date for the maximum age returns an error`() {
                val date = currentDate.minus(DatePeriod(years = 121))
                val dateOfBirthPage = navigator.skipToLandlordRegistrationDateOfBirthPage()
                dateOfBirthPage.submitDate(date)
                assertThat(dateOfBirthPage.form.getErrorMessage()).containsText("You must enter a valid date of birth")
            }
        }
    }

    @Nested
    inner class LandlordRegistrationStepEmail {
        @Test
        fun `Submitting an empty e-mail address returns an error`() {
            val emailPage = navigator.skipToLandlordRegistrationEmailPage()
            emailPage.submitEmail("")
            assertThat(emailPage.form.getErrorMessage())
                .containsText("Enter a valid email address to continue. An email is required for contact purposes.")
        }

        @Test
        fun `Submitting an invalid e-mail address returns an error`() {
            val emailPage = navigator.skipToLandlordRegistrationEmailPage()
            emailPage.submitEmail("")
            assertThat(emailPage.form.getErrorMessage())
                .containsText("Enter a valid email address to continue. An email is required for contact purposes.")
        }
    }

    @Nested
    inner class LandlordRegistrationStepPhoneNumber {
        @ParameterizedTest
        @ValueSource(
            strings = ["GB", "US", "ES", "SN", "AU", "VG"],
        )
        fun `Submitting correct UK and international numbers with country codes redirects to the next step`(
            regionCode: String,
            page: Page,
        ) {
            val phoneNumPage = navigator.skipToLandlordRegistrationPhoneNumberPage()
            phoneNumPage.submitPhoneNumber(phoneNumberUtil.getFormattedInternationalPhoneNumber(regionCode))
            assertPageIs(page, LandlordTypeFormPageLandlordRegistration::class)
        }

        @Test
        fun `Submitting an empty phone number returns an error`() {
            val phoneNumPage = navigator.skipToLandlordRegistrationPhoneNumberPage()
            phoneNumPage.submitPhoneNumber("")
            assertThat(phoneNumPage.form.getErrorMessage()).containsText("Enter a phone number")
        }

        @ParameterizedTest
        @ValueSource(
            strings = [
                "notaphonenumber",
                "0",
                // International phone number without a country code
                "0355501234",
            ],
        )
        fun `Submitting an invalid phone number returns an error`(invalidPhoneNumber: String) {
            val phoneNumPage = navigator.skipToLandlordRegistrationPhoneNumberPage()
            phoneNumPage.submitPhoneNumber(invalidPhoneNumber)
            assertThat(phoneNumPage.form.getErrorMessage())
                .containsText("Enter a phone number including the country code for international numbers")
        }
    }

    @Nested
    inner class LandlordRegistrationStepAddressInUk {
        @Test
        fun `Submitting with no option selected returns an error`() {
            val addressInUkPage = navigator.skipToLandlordRegistrationAddressInUkPage()
            addressInUkPage.form.submit()
            assertThat(addressInUkPage.form.getErrorMessage()).containsText("Select if you live in the UK")
        }

        @Test
        fun `Submitting the yes radio redirects to the lookup address page`(page: Page) {
            val addressInUkPage = navigator.skipToLandlordRegistrationAddressInUkPage()
            addressInUkPage.submitYes()
            assertPageIs(page, LookupAddressFormPageLandlordRegistration::class)
        }

        @Test
        fun `Submitting the no radio redirects to the non-UK address page`(page: Page) {
            val addressInUkPage = navigator.skipToLandlordRegistrationAddressInUkPage()
            addressInUkPage.submitNo()
            assertPageIs(page, NonUkAddressFormPageLandlordRegistration::class)
        }
    }

    @Nested
    inner class LandlordRegistrationStepLookupAddressAndNoAddressFound {
        // This tests the shared lookup address template's autocomplete behaviour through LandlordAddressTask. If that
        // task is removed, move this test to another task that collects the user's own address.
        @Test
        fun `The postcode input has the postal code autocomplete attribute`() {
            val lookupAddressPage = navigator.skipToLandlordRegistrationLookupAddressPage()
            assertThat(lookupAddressPage.form.postcodeInput.locator).hasAttribute("autocomplete", "postal-code")
            assertNull(lookupAddressPage.form.houseNameOrNumberInput.locator.getAttribute("autocomplete"))
        }

        @Test
        fun `Submitting with empty data fields returns an error`() {
            val lookupAddressPage = navigator.skipToLandlordRegistrationLookupAddressPage()
            lookupAddressPage.form.submit()
            assertThat(lookupAddressPage.form.getErrorMessage("postcode")).containsText("Enter a postcode")
            assertThat(lookupAddressPage.form.getErrorMessage("houseNameOrNumber")).containsText("Enter a house name or number")
        }

        @Test
        fun `If no addresses are returned, user can search again or enter address manually via the No Address Found step`(page: Page) {
            // Lookup address finds no results
            val houseNumber = "NOT A HOUSE NUMBER"
            val postcode = "NOT A POSTCODE"
            var lookupAddressPage = navigator.skipToLandlordRegistrationLookupAddressPage()
            lookupAddressPage.submitPostcodeAndBuildingNameOrNumber(postcode, houseNumber)

            // redirect to noAddressFoundPage
            var noAddressFoundPage = assertPageIs(page, NoAddressFoundFormPageLandlordRegistration::class)
            BaseComponent
                .assertThat(noAddressFoundPage.heading)
                .containsText("No matching address in the UK found for $postcode and $houseNumber")

            // Search Again
            noAddressFoundPage.searchAgain.clickAndWait()
            lookupAddressPage = assertPageIs(page, LookupAddressFormPageLandlordRegistration::class)
            lookupAddressPage.submitPostcodeAndBuildingNameOrNumber(postcode, houseNumber)

            // Submit no address found page
            noAddressFoundPage = assertPageIs(page, NoAddressFoundFormPageLandlordRegistration::class)
            noAddressFoundPage.form.submit()
            assertPageIs(page, ManualAddressFormPageLandlordRegistration::class)
        }
    }

    @Nested
    inner class LandlordRegistrationStepSelectAddress {
        @Test
        fun `Submitting with no option selected returns an error`() {
            val selectAddressPage = navigator.skipToLandlordRegistrationSelectAddressPage()
            selectAddressPage.form.submit()
            assertThat(selectAddressPage.form.getErrorMessage()).containsText("Select an address")
        }

        @Test
        fun `Clicking Search Again navigates to the previous step`(page: Page) {
            val selectAddressPage = navigator.skipToLandlordRegistrationSelectAddressPage()
            selectAddressPage.searchAgain.clickAndWait()
            assertPageIs(page, LookupAddressFormPageLandlordRegistration::class)
        }
    }

    @Nested
    inner class LandlordRegistrationStepManualAddress {
        // This tests the shared manual address template's autocomplete behaviour through LandlordAddressTask. If that
        // task is removed, move this test to another task that collects the user's own address.
        @Test
        fun `The address inputs have the address autocomplete attributes`() {
            val manualAddressPage = navigator.skipToLandlordRegistrationManualAddressPage()
            assertThat(manualAddressPage.form.addressLineOneInput.locator).hasAttribute("autocomplete", "address-line1")
            assertThat(manualAddressPage.form.addressLineTwoInput.locator).hasAttribute("autocomplete", "address-line2")
            assertThat(manualAddressPage.form.townOrCityInput.locator).hasAttribute("autocomplete", "address-level2")
            assertNull(manualAddressPage.form.countyInput.locator.getAttribute("autocomplete"))
            assertThat(manualAddressPage.form.postcodeInput.locator).hasAttribute("autocomplete", "postal-code")
        }

        @Test
        fun `Submitting empty data fields returns errors`() {
            val manualAddressPage = navigator.skipToLandlordRegistrationManualAddressPage()
            manualAddressPage.form.submit()
            assertThat(manualAddressPage.form.getErrorMessage("addressLineOne"))
                .containsText("Enter the first line of an address, typically the building and street")
            assertThat(manualAddressPage.form.getErrorMessage("townOrCity")).containsText("Enter town or city")
            assertThat(
                manualAddressPage.form.getErrorMessage("postcode"),
            ).containsText("Enter postcode — if your address does not have a postcode, enter ‘none’")
        }
    }

    @Nested
    inner class LandlordRegistrationStepNonUkManualAddress {
        // This tests the shared manual address template's autocomplete behaviour for non-UK addresses through
        // LandlordAddressTask. If that task is removed, move this test to another task that collects the user's own
        // address.
        @Test
        fun `The address inputs have the address autocomplete attributes, including country`() {
            val nonUkManualAddressPage = navigator.skipToLandlordRegistrationNonUkManualAddressPage()
            assertThat(nonUkManualAddressPage.form.addressLineOneInput.locator).hasAttribute("autocomplete", "address-line1")
            assertThat(nonUkManualAddressPage.form.addressLineTwoInput.locator).hasAttribute("autocomplete", "address-line2")
            assertThat(nonUkManualAddressPage.form.townOrCityInput.locator).hasAttribute("autocomplete", "address-level2")
            assertNull(nonUkManualAddressPage.form.countyInput.locator.getAttribute("autocomplete"))
            assertThat(nonUkManualAddressPage.form.postcodeInput.locator).hasAttribute("autocomplete", "postal-code")
            assertThat(nonUkManualAddressPage.form.countryInput.locator).hasAttribute("autocomplete", "country-name")
        }

        @Test
        fun `Submitting empty data fields returns errors`() {
            val nonUkManualAddressPage = navigator.skipToLandlordRegistrationNonUkManualAddressPage()
            nonUkManualAddressPage.submitAddress(country = "")
            assertThat(nonUkManualAddressPage.form.getErrorMessage("addressLineOne"))
                .containsText("Enter the first line of an address, typically the building and street")
            assertThat(nonUkManualAddressPage.form.getErrorMessage("townOrCity")).containsText("Enter town or city")
            assertThat(
                nonUkManualAddressPage.form.getErrorMessage("postcode"),
            ).containsText("Enter postcode — if your address does not have a postcode, enter ‘none’")
            assertThat(nonUkManualAddressPage.form.getErrorMessage("country")).containsText("Enter country")
        }
    }

    @Nested
    inner class LandlordRegistrationConfirmation {
        @Test
        fun `Navigating here without a registered landlord returns a 403 error page`(page: Page) {
            navigator.navigateToLandlordRegistrationConfirmationPage()
            val errorPage = assertPageIs(page, ErrorPage::class)
            BaseComponent.assertThat(errorPage.heading).containsText("You do not have permission to access this page")
        }
    }

    @Nested
    inner class LandlordRegistrationStepCheckAnswers {
        @Test
        fun `After changing an answer, submitting or going back returns to the CYA page`(page: Page) {
            var checkAnswersPage = navigator.skipToLandlordRegistrationCheckAnswersPage()
            checkAnswersPage.summaryList.emailRow.actions.firstActionLink
                .clickAndWait()
            var emailPage = assertPageIs(page, EmailFormPageLandlordRegistration::class)

            emailPage.submitEmail("New@email.com")
            checkAnswersPage = assertPageIs(page, CheckAnswersPageLandlordRegistration::class)

            checkAnswersPage.summaryList.emailRow.actions.firstActionLink
                .clickAndWait()
            emailPage = assertPageIs(page, EmailFormPageLandlordRegistration::class)

            emailPage.backLink.clickAndWait()
            assertPageIs(page, CheckAnswersPageLandlordRegistration::class)
        }
    }
}
