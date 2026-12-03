package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.minus
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import uk.gov.communities.prsdb.webapp.constants.enums.CharityRegulator
import uk.gov.communities.prsdb.webapp.constants.enums.GoverningBodyMemberType
import uk.gov.communities.prsdb.webapp.constants.enums.OrgType
import uk.gov.communities.prsdb.webapp.helpers.DateTimeHelper
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BaseComponent.Companion.assertThat
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage.Companion.assertPageIs
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.LandlordTypeFormPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.LeadTrusteeAddressFormPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.LeadTrusteeAddressInUkFormPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.LeadTrusteeEmailFormPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.OrgEmailFormPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.OrgGovBodyMemberAddressInUkFormPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.OrgGovBodyMemberLookupAddressFormPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.OrgGovBodyMemberNonUkAddressFormPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.OrgGovBodyMustProvideInfoFormPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.OrgGovBodyWhoToProvideFormPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.OrgIsRegisteredCompanyFormPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.OrgSelectAddressFormPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.landlordRegistrationJourneyPages.OrgTypeFormPageLandlordRegistration
import uk.gov.communities.prsdb.webapp.models.dataModels.AddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.GoverningBodyMemberDataModel
import uk.gov.communities.prsdb.webapp.testHelpers.builders.LandlordStateSessionBuilder
import kotlin.test.assertNull

class OrganisationLandlordRegistrationSinglePageTests : IntegrationTestWithImmutableData("data-mockuser-not-landlord.sql") {
    @Nested
    inner class LandlordTypeStep {
        @Test
        fun `the landlord type page renders the caption, heading, partnership details and radio options`() {
            val landlordTypePage = navigator.skipToLandlordRegistrationLandlordTypePage()

            assertThat(landlordTypePage.page.locator("#section-header")).containsText("Register as a landlord")
            assertThat(landlordTypePage.page.locator("h1"))
                .containsText("Are you registering as an individual or an organisation?")
            assertThat(landlordTypePage.page.locator(".govuk-details__summary-text"))
                .containsText("Help with registering a partnership")
            assertThat(landlordTypePage.page.locator("label[for='landlordType']")).hasText("Individual")
            assertThat(landlordTypePage.page.locator("#landlordType-INDIVIDUAL-hint"))
                .containsText("Individuals, sole traders and joint landlords")
            assertThat(landlordTypePage.page.locator("label[for='landlordType-ORGANISATION']")).hasText("Organisation")
            assertThat(landlordTypePage.page.locator("#landlordType-ORGANISATION-hint"))
                .containsText("Companies, charities and trusts")
        }

        @Test
        fun `the question heading is rendered as the fieldset legend`() {
            val landlordTypePage = navigator.skipToLandlordRegistrationLandlordTypePage()

            assertThat(landlordTypePage.page.locator(".govuk-fieldset__legend h1"))
                .containsText("Are you registering as an individual or an organisation?")
            assertThat(landlordTypePage.page.locator(".govuk-error-message")).hasCount(0)
        }

        @Test
        fun `submitting with no landlord type selected returns an error`() {
            val landlordTypePage = navigator.skipToLandlordRegistrationLandlordTypePage()

            landlordTypePage.form.submit()

            assertThat(landlordTypePage.form.getErrorMessage())
                .containsText("Select if you are registering as an individual or an organisation")
        }
    }

    @Nested
    inner class OrgNameStep {
        @Test
        fun `submitting an empty organisation name returns an error`() {
            val orgNamePage = navigator.skipToOrgLandlordRegistrationOrgNamePage()
            orgNamePage.submitName("")
            assertThat(orgNamePage.form.getErrorMessage()).containsText("Enter an organisation name")
        }
    }

    @Nested
    inner class OrgAddressStep {
        @Test
        fun `the organisation address lookup page renders the heading`() {
            val orgAddressPage = navigator.skipToOrgLandlordRegistrationOrgAddressPage()

            assertThat(orgAddressPage.form.fieldsetHeading).containsText("What is your organisation’s address?")
        }

        @Test
        fun `submitting without a postcode returns the missing postcode error`() {
            val orgAddressPage = navigator.skipToOrgLandlordRegistrationOrgAddressPage()

            orgAddressPage.submitPostcodeAndBuildingNameOrNumber("", "1")

            assertThat(orgAddressPage.form.getErrorMessage("postcode")).containsText("Enter a postcode")
        }

        @Test
        fun `submitting without a house name or number returns the missing error`() {
            val orgAddressPage = navigator.skipToOrgLandlordRegistrationOrgAddressPage()

            orgAddressPage.submitPostcodeAndBuildingNameOrNumber("EG1 2AB", "")

            assertThat(orgAddressPage.form.getErrorMessage("houseNameOrNumber")).containsText("Enter a house name or number")
        }

        @Test
        fun `submitting valid lookup inputs advances to the select address page`(page: Page) {
            val orgAddressPage = navigator.skipToOrgLandlordRegistrationOrgAddressPage()

            orgAddressPage.submitPostcodeAndBuildingNameOrNumber("EG1 2AA", "1")
            assertPageIs(page, OrgSelectAddressFormPageLandlordRegistration::class)
        }

        @Test
        fun `selecting an organisation address advances to the organisation email page`(page: Page) {
            val orgAddressPage = navigator.skipToOrgLandlordRegistrationOrgAddressPage()
            orgAddressPage.submitPostcodeAndBuildingNameOrNumber("EG1 2AA", "1")
            val orgSelectAddressPage = assertPageIs(page, OrgSelectAddressFormPageLandlordRegistration::class)
            orgSelectAddressPage.selectAddressAndSubmit("1 PRSDB Square, EG1 2AA")

            assertPageIs(page, OrgEmailFormPageLandlordRegistration::class)
        }
    }

    @Nested
    inner class OrgManualAddressStep {
        @Test
        fun `submitting without an address line 1 returns the missing address line 1 error`() {
            val manualAddressPage = navigator.skipToOrgLandlordRegistrationManualAddressPage()

            manualAddressPage.submitAddress(townOrCity = "Exampleton", postcode = "EG1 2AB")

            assertThat(manualAddressPage.form.getErrorMessage("addressLineOne"))
                .containsText("Enter the first line of an address, typically the building and street")
        }

        @Test
        fun `submitting without a town or city returns the missing town or city error`() {
            val manualAddressPage = navigator.skipToOrgLandlordRegistrationManualAddressPage()

            manualAddressPage.submitAddress(addressLineOne = "1 Example Street", postcode = "EG1 2AB")

            assertThat(manualAddressPage.form.getErrorMessage("townOrCity")).containsText("Enter town or city")
        }

        @Test
        fun `submitting without a postcode returns the missing postcode error`() {
            val manualAddressPage = navigator.skipToOrgLandlordRegistrationManualAddressPage()

            manualAddressPage.submitAddress(addressLineOne = "1 Example Street", townOrCity = "Exampleton")

            assertThat(
                manualAddressPage.form.getErrorMessage("postcode"),
            ).containsText("Enter postcode — if your address does not have a postcode, enter ‘none’")
        }

        @Test
        fun `submitting all required fields empty returns all three missing errors`() {
            val manualAddressPage = navigator.skipToOrgLandlordRegistrationManualAddressPage()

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
    inner class OrgMainContactStep {
        @Test
        fun `the main contact page renders the heading and the three field labels`() {
            val mainContactPage = navigator.skipToOrgLandlordRegistrationMainContactPage()

            assertThat(mainContactPage.pageHeader).containsText("Who is the main contact for your organisation?")
            assertThat(mainContactPage.pageText).containsText("Full name")
            assertThat(mainContactPage.pageEmail).containsText("Email address")
            assertThat(mainContactPage.pagePhoneNumber).containsText("Phone number")
        }

        @Test
        fun `submitting all fields empty returns missing errors for each field`() {
            val mainContactPage = navigator.skipToOrgLandlordRegistrationMainContactPage()

            mainContactPage.submit(name = "", email = "", phoneNumber = "")

            val errorSummary = mainContactPage.page.locator(".govuk-error-summary")
            assertThat(errorSummary).containsText("Enter a full name")
            assertThat(errorSummary).containsText("Enter an email address")
            assertThat(errorSummary).containsText("Enter a phone number")
        }

        @Test
        fun `submitting an invalid email returns an email format error`() {
            val mainContactPage = navigator.skipToOrgLandlordRegistrationMainContactPage()

            mainContactPage.submit(name = "Jane Doe", email = "not-an-email", phoneNumber = "07123456789")

            assertThat(mainContactPage.page.locator(".govuk-error-summary"))
                .containsText("Enter an email address in the right format")
        }

        @Test
        fun `submitting an invalid phone number returns a phone format error`() {
            val mainContactPage = navigator.skipToOrgLandlordRegistrationMainContactPage()

            mainContactPage.submit(name = "Jane Doe", email = "jane@example.com", phoneNumber = "not-a-phone")

            assertThat(mainContactPage.page.locator(".govuk-error-summary"))
                .containsText("Enter a phone number including the country code")
        }

        @Test
        fun `submitting valid details advances past the main contact step`() {
            val mainContactPage = navigator.skipToOrgLandlordRegistrationMainContactPage()

            mainContactPage.submit(name = "Jane Doe", email = "jane@example.com", phoneNumber = "07123456789")

            assertThat(mainContactPage.page.locator("h1"))
                .not()
                .containsText("Who is the main contact for your organisation?")
        }
    }

    @Nested
    inner class OrgGovBodyMustProvideInfoStep {
        @Test
        fun `the page renders the heading`() {
            val mustProvidePage = navigator.skipToOrgLandlordRegistrationMustProvideInfoPage()

            assertThat(mustProvidePage.heading).containsText("You need to provide more information to register")
        }

        @Test
        fun `the enter organisation details link navigates back to the org type page`(page: Page) {
            val mustProvidePage = navigator.skipToOrgLandlordRegistrationMustProvideInfoPage()

            mustProvidePage.enterOrgDetailsLink.clickAndWait()

            assertPageIs(page, OrgTypeFormPageLandlordRegistration::class)
        }

        @Test
        fun `the register as an individual link navigates back to the landlord type page`(page: Page) {
            val mustProvidePage = navigator.skipToOrgLandlordRegistrationMustProvideInfoPage()

            mustProvidePage.registerAsIndividualLink.clickAndWait()

            assertPageIs(page, LandlordTypeFormPageLandlordRegistration::class)
        }
    }

    @Nested
    inner class OrgEmailStep {
        @Test
        fun `the org email page renders the heading as a label`() {
            val orgEmailPage = navigator.skipToOrgLandlordRegistrationEmailPage()

            assertThat(orgEmailPage.page.locator("h1 label")).containsText("What is your organisation’s email address?")
        }

        @Test
        fun `submitting an empty email address returns an error`() {
            val orgEmailPage = navigator.skipToOrgLandlordRegistrationEmailPage()
            orgEmailPage.submitEmail("")
            assertThat(orgEmailPage.form.getErrorMessage())
                .containsText("Enter a valid email address to continue")
        }

        @Test
        fun `submitting an invalid email address returns an error`() {
            val orgEmailPage = navigator.skipToOrgLandlordRegistrationEmailPage()
            orgEmailPage.submitEmail("not-an-email")
            assertThat(orgEmailPage.form.getErrorMessage())
                .containsText("Enter an email address in the right format")
        }
    }

    @Nested
    inner class OrgPhoneNumberStep {
        @Test
        fun `the org phone number page renders the heading as a label`() {
            val orgPhoneNumberPage = navigator.skipToOrgLandlordRegistrationPhoneNumberPage()

            assertThat(orgPhoneNumberPage.page.locator("h1 label")).containsText("What is your organisation’s phone number?")
        }

        @Test
        fun `submitting an empty phone number returns an error`() {
            val orgPhoneNumberPage = navigator.skipToOrgLandlordRegistrationPhoneNumberPage()
            orgPhoneNumberPage.submitPhoneNumber("")
            assertThat(orgPhoneNumberPage.form.getErrorMessage())
                .containsText("Enter a phone number including the country code for international numbers")
        }

        @Test
        fun `submitting an invalid phone number returns an error`() {
            val orgPhoneNumberPage = navigator.skipToOrgLandlordRegistrationPhoneNumberPage()
            orgPhoneNumberPage.submitPhoneNumber("0")
            assertThat(orgPhoneNumberPage.form.getErrorMessage())
                .containsText("Enter a phone number including the country code for international numbers")
        }
    }

    @Nested
    inner class LeadTrusteeEmailStep {
        @Test
        fun `the lead trustee email page renders the heading as a label`() {
            val leadTrusteeEmailPage = navigator.skipToOrgLandlordRegistrationLeadTrusteeEmailPage()

            assertThat(leadTrusteeEmailPage.page.locator("h1 label"))
                .containsText("What is the lead trustee’s email address?")
        }

        @Test
        fun `submitting an empty email address returns an error`() {
            val leadTrusteeEmailPage = navigator.skipToOrgLandlordRegistrationLeadTrusteeEmailPage()
            leadTrusteeEmailPage.submitEmail("")

            assertThat(leadTrusteeEmailPage.form.getErrorMessage())
                .containsText("Enter email address")
        }

        @Test
        fun `submitting an invalid email address returns an error`() {
            val leadTrusteeEmailPage = navigator.skipToOrgLandlordRegistrationLeadTrusteeEmailPage()
            leadTrusteeEmailPage.submitEmail("not-an-email")

            assertThat(leadTrusteeEmailPage.form.getErrorMessage())
                .containsText("Enter an email address in the right format")
        }
    }

    @Nested
    inner class LeadTrusteePhoneStep {
        @Test
        fun `the lead trustee phone number page renders the heading as a label`() {
            val leadTrusteePhonePage = navigator.skipToOrgLandlordRegistrationLeadTrusteePhonePage()

            assertThat(leadTrusteePhonePage.pageHeading).containsText("What is the lead trustee’s phone number?")
        }

        @Test
        fun `submitting an empty lead trustee phone number returns an error`() {
            val leadTrusteePhonePage = navigator.skipToOrgLandlordRegistrationLeadTrusteePhonePage()
            leadTrusteePhonePage.submitPhoneNumber("")
            assertThat(leadTrusteePhonePage.form.getErrorMessage())
                .containsText("Enter a phone number including the country code for international numbers")
        }

        @Test
        fun `submitting an invalid lead trustee phone number returns an error`() {
            val leadTrusteePhonePage = navigator.skipToOrgLandlordRegistrationLeadTrusteePhonePage()
            leadTrusteePhonePage.submitPhoneNumber("07189")
            assertThat(leadTrusteePhonePage.form.getErrorMessage())
                .containsText("Enter a phone number including the country code for international numbers")
        }

        @Test
        fun `submitting a valid lead trustee phone number advances to the lead trustee address step`(page: Page) {
            val leadTrusteePhonePage = navigator.skipToOrgLandlordRegistrationLeadTrusteePhonePage()
            leadTrusteePhonePage.submitPhoneNumber("07123456789")
            assertPageIs(page, LeadTrusteeAddressInUkFormPageLandlordRegistration::class)
        }
    }

    @Nested
    inner class LeadTrusteeDobStep {
        @Test
        fun `the lead trustee date of birth page renders the heading`() {
            val leadTrusteeDobPage = navigator.skipToOrgLandlordRegistrationLeadTrusteeDobPage()

            assertThat(leadTrusteeDobPage.page.locator("h1")).containsText("What is the lead trustee’s date of birth?")
        }

        @Test
        fun `submitting an empty date returns an error`() {
            val leadTrusteeDobPage = navigator.skipToOrgLandlordRegistrationLeadTrusteeDobPage()
            leadTrusteeDobPage.submitDate("", "", "")
            assertThat(leadTrusteeDobPage.form.getErrorMessage()).containsText("Enter a date")
        }

        @Test
        fun `submitting a date of birth under the minimum age returns an error`() {
            val leadTrusteeDobPage = navigator.skipToOrgLandlordRegistrationLeadTrusteeDobPage()
            val underageDate = DateTimeHelper().getCurrentDateInUK().minus(DatePeriod(years = 5))
            leadTrusteeDobPage.submitDate(underageDate)
            assertThat(leadTrusteeDobPage.form.getErrorMessage())
                .containsText("The minimum age of a lead trustee is 16")
        }

        @Test
        fun `submitting a valid date of birth advances to the lead trustee email step`(page: Page) {
            val leadTrusteeDobPage = navigator.skipToOrgLandlordRegistrationLeadTrusteeDobPage()
            leadTrusteeDobPage.submitDate("15", "6", "1980")
            assertPageIs(page, LeadTrusteeEmailFormPageLandlordRegistration::class)
        }

        @Test
        fun `submitting a valid date of birth with leading zeros advances to the lead trustee email step`(page: Page) {
            val leadTrusteeDobPage = navigator.skipToOrgLandlordRegistrationLeadTrusteeDobPage()
            leadTrusteeDobPage.submitDate("05", "06", "1980")
            assertPageIs(page, LeadTrusteeEmailFormPageLandlordRegistration::class)
        }
    }

    @Nested
    inner class LeadTrusteeAddressTaskRoute {
        @Test
        fun `navigating to the bare lead trustee address task route redirects to the task's first step`() {
            val leadTrusteeAddressInUkPage = navigator.skipToOrgLandlordRegistrationLeadTrusteeAddressTaskRoute()

            assertThat(
                leadTrusteeAddressInUkPage.page.locator("h1"),
            ).containsText("Does the lead trustee have a contact address in the UK?")
        }

        @Test
        fun `submitting without selecting an option on the lead trustee address in the UK page returns an error`() {
            val leadTrusteeAddressInUkPage = navigator.skipToOrgLandlordRegistrationLeadTrusteeAddressTaskRoute()
            leadTrusteeAddressInUkPage.form.submit()

            assertThat(leadTrusteeAddressInUkPage.form.getErrorMessage())
                .containsText("Select if the lead trustee’s contact address is in the UK")
        }
    }

    // These check the shared name, date and address templates don't add autocomplete attributes by default, as they're
    // also used for other people's details. If the lead trustee steps are removed, move these to other steps that
    // collect someone else's details.
    @Nested
    inner class LeadTrusteeDetailsAutocomplete {
        @Test
        fun `the lead trustee name input has no autocomplete attribute`() {
            val leadTrusteeNamePage = navigator.skipToOrgLandlordRegistrationLeadTrusteeNamePage()
            assertNull(leadTrusteeNamePage.form.nameInput.locator.getAttribute("autocomplete"))
        }

        @Test
        fun `the lead trustee date of birth inputs have no autocomplete attributes`() {
            val leadTrusteeDobPage = navigator.skipToOrgLandlordRegistrationLeadTrusteeDobPage()
            assertNull(leadTrusteeDobPage.form.dayInput.locator.getAttribute("autocomplete"))
            assertNull(leadTrusteeDobPage.form.monthInput.locator.getAttribute("autocomplete"))
            assertNull(leadTrusteeDobPage.form.yearInput.locator.getAttribute("autocomplete"))
        }

        @Test
        fun `the lead trustee lookup address inputs have no autocomplete attributes`(page: Page) {
            navigator.skipToOrgLandlordRegistrationLeadTrusteeAddressTaskRoute().submitYes()
            val leadTrusteeLookupAddressPage = assertPageIs(page, LeadTrusteeAddressFormPageLandlordRegistration::class)
            assertNull(leadTrusteeLookupAddressPage.form.postcodeInput.locator.getAttribute("autocomplete"))
            assertNull(leadTrusteeLookupAddressPage.form.houseNameOrNumberInput.locator.getAttribute("autocomplete"))
        }
    }

    @Nested
    inner class OrgTypeStep {
        @Test
        fun `submitting with nothing selected returns an error`() {
            val orgTypePage = navigator.skipToLandlordRegistrationOrganisationTypePage()

            orgTypePage.form.submit()

            assertThat(orgTypePage.form.getErrorMessage())
                .containsText("Select the types of organisation that apply, or select ‘None of these’")
        }

        @Test
        fun `error summary link targets the first checkbox when a divider is in the list`() {
            val orgTypePage = navigator.skipToLandlordRegistrationOrganisationTypePage()

            orgTypePage.form.submit()

            assertThat(orgTypePage.page.locator(".govuk-error-summary a[href='#orgTypes']")).hasCount(1)
            assertThat(orgTypePage.page.locator("#orgTypes")).hasAttribute("type", "checkbox")
        }

        @Test
        fun `submitting None with another option returns an error`() {
            val orgTypePage = navigator.skipToLandlordRegistrationOrganisationTypePage()

            orgTypePage.selectCompany()
            orgTypePage.selectNoneOfThese()
            orgTypePage.form.submit()

            assertThat(orgTypePage.form.getErrorMessage())
                .containsText("Select the types of organisation that apply, or select ‘None of these’")
        }
    }

    @Nested
    inner class OrgIsRegisteredCompanyStep {
        @Test
        fun `the companies house page renders the heading and yes no radio options`() {
            val companiesHousePage = navigator.skipToOrgLandlordRegistrationIsRegisteredCompanyPage()

            assertThat(companiesHousePage.form.fieldsetHeading)
                .containsText("Is your organisation registered with Companies House?")
            assertThat(companiesHousePage.form.yesLabel).containsText("Yes")
            assertThat(companiesHousePage.form.noLabel).containsText("No")
        }

        @Test
        fun `submitting with no option selected returns a validation error`() {
            val companiesHousePage = navigator.skipToOrgLandlordRegistrationIsRegisteredCompanyPage()

            companiesHousePage.form.submit()

            assertThat(companiesHousePage.form.getErrorMessage())
                .containsText("Select yes if your organisation is registered with Companies House")
        }
    }

    @Nested
    inner class OrgCompanyNumberStep {
        @Test
        fun `the company number page renders the heading, hint, details and input`() {
            val companyNumberPage = navigator.skipToLandlordRegistrationOrgCompanyNumberPage()

            assertThat(companyNumberPage.form.sectionHeader).containsText("Register as a landlord")
            assertThat(companyNumberPage.heading)
                .containsText("What is your organisation’s company number?")
            assertThat(companyNumberPage.hint)
                .containsText("Enter the number as shown on the Companies House register")
            assertThat(companyNumberPage.detailsHeading)
                .containsText("Where do I find the company number")
            assertThat(companyNumberPage.form.companyNumberInput.locator).isVisible()
        }

        @Test
        fun `submitting with no company number returns a missing error`() {
            val companyNumberPage = navigator.skipToLandlordRegistrationOrgCompanyNumberPage()

            companyNumberPage.form.submit()

            assertThat(companyNumberPage.form.getErrorMessage())
                .containsText("Enter a company number, like 12345678 or 00123456")
        }

        @Test
        fun `submitting a company number with fewer than 8 characters returns a length error`() {
            val companyNumberPage = navigator.skipToLandlordRegistrationOrgCompanyNumberPage()

            companyNumberPage.submitCompanyNumber("1234567")

            assertThat(companyNumberPage.form.getErrorMessage())
                .containsText("Company number must be 8 characters, like 12345678 or 00123456")
        }

        @Test
        fun `submitting a company number with more than 8 characters returns a length error`() {
            val companyNumberPage = navigator.skipToLandlordRegistrationOrgCompanyNumberPage()

            companyNumberPage.submitCompanyNumber("123456789")

            assertThat(companyNumberPage.form.getErrorMessage())
                .containsText("Company number must be 8 characters, like 12345678 or 00123456")
        }

        @Test
        fun `submitting a company number with invalid characters returns an invalid characters error`() {
            val companyNumberPage = navigator.skipToLandlordRegistrationOrgCompanyNumberPage()

            companyNumberPage.submitCompanyNumber("SC12/*1+")

            assertThat(companyNumberPage.form.getErrorMessage())
                .containsText("Company number must only include numbers and letters A to Z")
        }
    }

    @Nested
    inner class LeadTrusteeNameStep {
        @Test
        fun `the lead trustee name page renders the heading as a label`() {
            val leadTrusteeNamePage = navigator.skipToOrgLandlordRegistrationLeadTrusteeNamePage()

            assertThat(leadTrusteeNamePage.page.locator("h1 label"))
                .containsText("What is the lead trustee’s full name?")
        }

        @Test
        fun `submitting an empty lead trustee name returns an error`() {
            val leadTrusteeNamePage = navigator.skipToOrgLandlordRegistrationLeadTrusteeNamePage()
            leadTrusteeNamePage.submitName("")

            assertThat(leadTrusteeNamePage.form.getErrorMessage())
                .containsText("Enter the lead trustee’s full name")
        }
    }

    @Nested
    inner class OrgIsRegisteredCharityStep {
        @Test
        fun `the org charity page renders the caption, heading, hint and radio options`() {
            val orgIsRegisteredCharityPage = navigator.skipToOrgLandlordRegistrationIsRegisteredCharityPage()

            assertThat(orgIsRegisteredCharityPage.page.locator("#section-header")).containsText("Register as a landlord")
            assertThat(orgIsRegisteredCharityPage.page.locator("h1")).containsText("Is your organisation a registered charity?")
            assertThat(orgIsRegisteredCharityPage.page.locator("#charity-hint"))
                .containsText(
                    "This includes the Charity Commission of England and Wales, " +
                        "Charity Commission of Northern Ireland and Scottish Charity Regulator",
                )
            assertThat(orgIsRegisteredCharityPage.page.locator("label[for='charity']")).containsText("Yes")
            assertThat(orgIsRegisteredCharityPage.page.locator("label[for='charity-no']")).containsText("No")
        }

        @Test
        fun `submitting with no option selected returns an error`() {
            val orgIsRegisteredCharityPage = navigator.skipToOrgLandlordRegistrationIsRegisteredCharityPage()

            orgIsRegisteredCharityPage.form.submit()

            assertThat(orgIsRegisteredCharityPage.form.getErrorMessage())
                .containsText("Select yes if your organisation is a registered charity")
        }
    }

    @Nested
    inner class OrgCharityRegisteredWithStep {
        @Test
        fun `the charity registered with page renders the heading`() {
            val charityRegisteredWithPage = navigator.skipToOrgLandlordRegistrationCharityRegisteredWithPage()

            assertThat(charityRegisteredWithPage.heading)
                .containsText("Who is your charity registered with?")
        }

        @Test
        fun `submitting with no option selected returns an error`() {
            val charityRegisteredWithPage = navigator.skipToOrgLandlordRegistrationCharityRegisteredWithPage()

            charityRegisteredWithPage.form.submit()

            assertThat(charityRegisteredWithPage.form.getErrorMessage())
                .containsText("Select the charity commission your organisation is registered with or")
        }
    }

    @Nested
    inner class OrgCharityNumberEnglandAndWalesTests {
        @Test
        fun `the charity number page renders the England & Wales charity register link`() {
            val charityNumberPage = navigator.skipToOrgLandlordRegistrationCharityNumberEnglandAndWalesPage()

            assertThat(charityNumberPage.heading).containsText("What is your organisation’s charity number?")
            assertThat(
                charityNumberPage.bodyLink,
            ).hasAttribute("href", "https://register-of-charities.charitycommission.gov.uk/charity-search")
        }

        @Test
        fun `submitting an empty charity number returns an error`() {
            val charityNumberPage = navigator.skipToOrgLandlordRegistrationCharityNumberEnglandAndWalesPage()
            charityNumberPage.submitCharityNumber("")
            assertThat(charityNumberPage.form.getErrorMessage()).containsText("Enter a charity number")
        }

        @Test
        fun `submitting a non-numeric charity number returns an error`() {
            val charityNumberPage = navigator.skipToOrgLandlordRegistrationCharityNumberEnglandAndWalesPage()
            charityNumberPage.submitCharityNumber("abc*/-d+")
            assertThat(charityNumberPage.form.getErrorMessage()).containsText("Charity number must only include numbers")
        }

        @Test
        fun `submitting a charity number with wrong length returns an error`() {
            val charityNumberPage = navigator.skipToOrgLandlordRegistrationCharityNumberEnglandAndWalesPage()
            charityNumberPage.submitCharityNumber("12345")
            assertThat(charityNumberPage.form.getErrorMessage()).containsText("Enter a 6, 7 or 8 digit number")
        }

        @Test
        fun `submitting a nine digit charity number returns an error`() {
            val charityNumberPage = navigator.skipToOrgLandlordRegistrationCharityNumberEnglandAndWalesPage()
            charityNumberPage.submitCharityNumber("123456789")
            assertThat(charityNumberPage.form.getErrorMessage()).containsText("Enter a 6, 7 or 8 digit number")
        }

        @Test
        fun `submitting a six digit charity number advances to the organisation company registration page`(page: Page) {
            val charityNumberPage = navigator.skipToOrgLandlordRegistrationCharityNumberEnglandAndWalesPage()
            charityNumberPage.submitCharityNumber("123456")

            assertPageIs(page, OrgIsRegisteredCompanyFormPageLandlordRegistration::class)
        }
    }

    @Nested
    inner class OrgCharityNumberNorthernIrelandTests {
        @Test
        fun `the charity number page renders with the Northern Ireland charity register link`() {
            val charityNumberPage = navigator.skipToOrgLandlordRegistrationCharityNumberNorthernIrelandPage()

            assertThat(charityNumberPage.heading).containsText("What is your organisation’s charity number?")
            assertThat(charityNumberPage.bodyLink).hasAttribute("href", "https://www.charitycommissionni.org.uk/")
        }

        @Test
        fun `submitting an empty charity number returns an error`() {
            val charityNumberPage = navigator.skipToOrgLandlordRegistrationCharityNumberNorthernIrelandPage()
            charityNumberPage.submitCharityNumber("")
            assertThat(charityNumberPage.form.getErrorMessage()).containsText("Enter a charity number")
        }

        @Test
        fun `submitting a non-numeric charity number returns an error`() {
            val charityNumberPage = navigator.skipToOrgLandlordRegistrationCharityNumberNorthernIrelandPage()
            charityNumberPage.submitCharityNumber("abcdef")
            assertThat(charityNumberPage.form.getErrorMessage()).containsText("Charity number must only include numbers")
        }

        @Test
        fun `submitting a charity number with wrong length returns an error`() {
            val charityNumberPage = navigator.skipToOrgLandlordRegistrationCharityNumberNorthernIrelandPage()
            charityNumberPage.submitCharityNumber("12345")
            assertThat(charityNumberPage.form.getErrorMessage()).containsText("Enter a 6 digit charity number")
        }
    }

    @Nested
    inner class OrgCharityNumberScotlandTests {
        @Test
        fun `the charity number page renders with the Scottish charity register link`() {
            val charityNumberPage = navigator.skipToOrgLandlordRegistrationCharityNumberScotlandPage()

            assertThat(charityNumberPage.heading).containsText("What is your organisation’s charity number?")
            assertThat(charityNumberPage.bodyLink).hasAttribute("href", "https://www.oscr.org.uk/")
        }

        @Test
        fun `submitting an empty charity number returns an error`() {
            val charityNumberPage = navigator.skipToOrgLandlordRegistrationCharityNumberScotlandPage()
            charityNumberPage.submitCharityNumber("")
            assertThat(charityNumberPage.form.getErrorMessage()).containsText("Enter a charity number")
        }

        @Test
        fun `submitting a charity number with wrong length returns an error`() {
            val charityNumberPage = navigator.skipToOrgLandlordRegistrationCharityNumberScotlandPage()
            charityNumberPage.submitCharityNumber("1234567")
            assertThat(charityNumberPage.form.getErrorMessage()).containsText("Enter an 8 character charity number, like SC001234")
        }

        @Test
        fun `submitting a charity number with invalid characters returns an error`() {
            val charityNumberPage = navigator.skipToOrgLandlordRegistrationCharityNumberScotlandPage()
            charityNumberPage.submitCharityNumber("SC-0123!")
            assertThat(charityNumberPage.form.getErrorMessage()).containsText("Charity number must only include numbers and letters A to Z")
        }
    }

    @Nested
    inner class OrgGovBodyDetailsStep {
        @Test
        fun `org governing body details page renders the expected content`() {
            val govBodyDetailsPage = navigator.skipToOrgLandlordRegistrationGovBodyDetailsPage()

            assertThat(govBodyDetailsPage.heading)
                .containsText("Providing details about your organisation’s governing body")
        }

        @Test
        fun `org governing body details page Continue button navigates to the who to provide step`(page: Page) {
            val govBodyDetailsPage = navigator.skipToOrgLandlordRegistrationGovBodyDetailsPage()

            govBodyDetailsPage.submitHasDetails()

            assertPageIs(page, OrgGovBodyWhoToProvideFormPageLandlordRegistration::class)
        }

        @Test
        fun `org governing body details page secondary button navigates to the must provide info step`(page: Page) {
            val govBodyDetailsPage = navigator.skipToOrgLandlordRegistrationGovBodyDetailsPage()

            govBodyDetailsPage.submitNoDetails()

            assertPageIs(page, OrgGovBodyMustProvideInfoFormPageLandlordRegistration::class)
        }
    }

    @Nested
    inner class OrgGovBodyWhoToProvideStep {
        @Test
        fun `the who to provide page renders the heading`() {
            val whoToProvidePage = navigator.skipToOrgLandlordRegistrationGovBodyWhoToProvidePage()

            assertThat(whoToProvidePage.form.fieldsetHeading)
                .containsText("Who do you want to provide details for?")
        }

        @Test
        fun `submitting with no option selected returns a validation error`() {
            val whoToProvidePage = navigator.skipToOrgLandlordRegistrationGovBodyWhoToProvidePage()

            whoToProvidePage.form.submit()

            assertThat(whoToProvidePage.form.getErrorMessage())
                .containsText("Select who you are providing details for")
        }
    }

    @Nested
    inner class GovBodyMemberNameStep {
        @Test
        fun `the governing body member name page renders the caption and heading`() {
            val govBodyMemberNamePage = navigator.skipToOrgLandlordRegistrationGovBodyMemberNamePage()

            assertThat(govBodyMemberNamePage.header).containsText("What is their full name?")
        }

        @Test
        fun `submitting an empty governing body member name returns an error`() {
            val govBodyMemberNamePage = navigator.skipToOrgLandlordRegistrationGovBodyMemberNamePage()

            govBodyMemberNamePage.submitName("")

            assertThat(govBodyMemberNamePage.form.getErrorMessage()).containsText("Enter a full name")
        }
    }

    @Nested
    inner class GovBodyMemberAddressInUkStep {
        @Test
        fun `the governing body member address in UK page renders the heading`() {
            val addressInUkPage = navigator.skipToOrgLandlordRegistrationGovBodyMemberAddressInUkPage()

            assertThat(addressInUkPage.form.fieldsetHeading).containsText("Do they have a contact address in the UK?")
        }

        @Test
        fun `submitting without an answer returns the missing answer error`() {
            val addressInUkPage = navigator.skipToOrgLandlordRegistrationGovBodyMemberAddressInUkPage()

            addressInUkPage.form.submit()

            assertThat(addressInUkPage.form.getErrorMessage()).containsText("Select if their contact address is in the UK")
        }

        @Test
        fun `selecting yes advances to the governing body member lookup address page`(page: Page) {
            val addressInUkPage = navigator.skipToOrgLandlordRegistrationGovBodyMemberAddressInUkPage()

            addressInUkPage.submitYes()

            assertPageIs(page, OrgGovBodyMemberLookupAddressFormPageLandlordRegistration::class)
        }

        @Test
        fun `selecting no advances to the governing body member non-UK address page`(page: Page) {
            val addressInUkPage = navigator.skipToOrgLandlordRegistrationGovBodyMemberAddressInUkPage()

            addressInUkPage.submitNo()

            val nonUkAddressPage = assertPageIs(page, OrgGovBodyMemberNonUkAddressFormPageLandlordRegistration::class)
            assertThat(nonUkAddressPage.heading).containsText("What is their contact address?")
        }
    }

    @Nested
    inner class GovBodyMemberLookupAddressStep {
        @Test
        fun `the governing body member lookup address page renders the correct heading`() {
            val lookupAddressPage = navigator.skipToOrgLandlordRegistrationGovBodyMemberLookupAddressPage()

            assertThat(lookupAddressPage.heading).containsText("What is their contact address?")
        }
    }

    @Nested
    inner class GovBodyMemberSelectAddressStep {
        @Test
        fun `the governing body member select address page renders the correct heading`() {
            val selectAddressPage = navigator.skipToOrgLandlordRegistrationGovBodyMemberSelectAddressPage()

            assertThat(selectAddressPage.heading).containsText("Select their contact address")
        }
    }

    @Nested
    inner class OrgGovBodyMemberDobStep {
        @Test
        fun `the governing body member date of birth page renders the heading`() {
            val govBodyMemberDobPage = navigator.skipToOrgLandlordRegistrationGovBodyMemberDobPage()

            assertThat(govBodyMemberDobPage.heading).containsText("What is their date of birth?")
        }

        @Test
        fun `submitting an empty date returns an error`() {
            val govBodyMemberDobPage = navigator.skipToOrgLandlordRegistrationGovBodyMemberDobPage()
            govBodyMemberDobPage.submitDate("", "", "")
            assertThat(govBodyMemberDobPage.form.getErrorMessage()).containsText("Enter a date")
        }

        @Test
        fun `submitting a date of birth under the minimum age returns an error`() {
            val govBodyMemberDobPage = navigator.skipToOrgLandlordRegistrationGovBodyMemberDobPage()
            val underageDate = DateTimeHelper().getCurrentDateInUK().minus(DatePeriod(years = 5))
            govBodyMemberDobPage.submitDate(underageDate)
            assertThat(govBodyMemberDobPage.form.getErrorMessage())
                .containsText("The minimum age is 16")
        }

        @Test
        fun `submitting a valid date of birth advances to the governing body member address step`(page: Page) {
            val govBodyMemberDobPage = navigator.skipToOrgLandlordRegistrationGovBodyMemberDobPage()
            govBodyMemberDobPage.submitDate("15", "6", "1980")
            assertPageIs(page, OrgGovBodyMemberAddressInUkFormPageLandlordRegistration::class)
        }

        @Test
        fun `submitting a valid date of birth with leading zeros advances to the governing body member address step`(page: Page) {
            val govBodyMemberDobPage = navigator.skipToOrgLandlordRegistrationGovBodyMemberDobPage()
            govBodyMemberDobPage.submitDate("05", "06", "1980")
            assertPageIs(page, OrgGovBodyMemberAddressInUkFormPageLandlordRegistration::class)
        }
    }

    @Nested
    inner class GovBodyMemberListStep {
        @Test
        fun `the member list page shows the correct heading for one member`() {
            val memberListPage =
                navigator.skipToOrgLandlordRegistrationGovBodyMemberListPage(
                    mapOf(1 to createTestMember("Alice Smith")),
                )

            assertThat(memberListPage.heading).containsText("added 1 person")
        }

        @Test
        fun `the member list page shows the correct heading for multiple members`() {
            val memberListPage =
                navigator.skipToOrgLandlordRegistrationGovBodyMemberListPage(
                    mapOf(
                        1 to createTestMember("Alice Smith"),
                        2 to createTestMember("Bob Jones"),
                    ),
                )

            assertThat(memberListPage.heading).containsText("added 2 people")
        }

        @Test
        fun `the member list page shows member names in the summary list`() {
            val memberListPage =
                navigator.skipToOrgLandlordRegistrationGovBodyMemberListPage(
                    mapOf(
                        1 to createTestMember("Alice Smith"),
                        2 to createTestMember("Bob Jones"),
                    ),
                )

            assertThat(memberListPage.summaryList.getRowByIndex(0).value).containsText("Alice Smith")
            assertThat(memberListPage.summaryList.getRowByIndex(1).value).containsText("Bob Jones")
        }

        private fun createTestMember(name: String) =
            GoverningBodyMemberDataModel(
                name = name,
                type = GoverningBodyMemberType.DIRECTOR,
                dateOfBirth = kotlinx.datetime.LocalDate(1970, 1, 1),
                address = AddressDataModel(singleLineAddress = "Test Address"),
            )
    }

    @Nested
    inner class CheckAnswersStep {
        @Test
        fun `the check answers page renders every card for a trust organisation`() {
            val checkAnswersPage = navigator.skipToOrgLandlordRegistrationCheckAnswersPage()

            assertThat(checkAnswersPage.sectionHeader).containsText("Register as a landlord")
            assertThat(checkAnswersPage.yourDetailsCard.title).hasText("Your details")
            assertThat(checkAnswersPage.yourDetailsCard).containsText("email@test.com")
            assertThat(checkAnswersPage.yourDetailsCard).containsText("01234567890")
            assertThat(checkAnswersPage.leadTrusteeCard.title).hasText("Lead trustee")
            assertThat(checkAnswersPage.governingBodyMemberCard.title).hasText("1. Director")
            assertThat(checkAnswersPage.mainContactCard.title).hasText("Main contact")
        }

        @Test
        fun `the landlord details card shows the organisation's answers`() {
            val checkAnswersPage = navigator.skipToOrgLandlordRegistrationCheckAnswersPage()

            assertThat(checkAnswersPage.landlordDetails.landlordTypeRow.value).containsText("Organisation")
            assertThat(checkAnswersPage.landlordDetails.organisationNameRow.value).containsText("Test Organisation Name")
            assertThat(checkAnswersPage.landlordDetails.organisationEmailRow.value).containsText("org@test.com")
            assertThat(checkAnswersPage.landlordDetails.organisationPhoneRow.value).containsText("07123456789")
            assertThat(checkAnswersPage.landlordDetails.organisationTypeRow.value).containsText("Trust")
            assertThat(checkAnswersPage.landlordDetails.registeredCharityRow.value).containsText("No")
            assertThat(checkAnswersPage.landlordDetails.registeredWithCompaniesHouseRow.value).containsText("No")
        }

        @Test
        fun `the main contact card shows the submitted main contact details`() {
            val checkAnswersPage = navigator.skipToOrgLandlordRegistrationCheckAnswersPage()

            assertThat(checkAnswersPage.mainContactCard).containsText("Jane Doe")
            assertThat(checkAnswersPage.mainContactCard).containsText("jane@example.com")
        }

        @Test
        fun `the lead trustee card is not shown for a non-trust organisation`() {
            val checkAnswersPage =
                navigator.skipToOrgLandlordRegistrationCheckAnswersPage(
                    LandlordStateSessionBuilder.beforeOrgCheckAnswers().withOrgType(listOf(OrgType.COMPANY)),
                )

            assertThat(checkAnswersPage.landlordDetails.organisationTypeRow.value).containsText("Company")
            assertThat(checkAnswersPage.leadTrusteeCard).hasCount(0)
        }

        @Test
        fun `the organisation type row shows Other when no organisation types are selected`() {
            val checkAnswersPage =
                navigator.skipToOrgLandlordRegistrationCheckAnswersPage(
                    LandlordStateSessionBuilder.beforeOrgCheckAnswers().withOrgType(listOf(OrgType.NONE)),
                )

            assertThat(checkAnswersPage.landlordDetails.organisationTypeRow.value).hasText("Other")
        }

        @Test
        fun `the charity and companies house detail rows are hidden for a non-charity organisation not registered with companies house`() {
            val checkAnswersPage = navigator.skipToOrgLandlordRegistrationCheckAnswersPage()

            assertThat(checkAnswersPage.landlordDetails.charityCommissionRow.value).hasCount(0)
            assertThat(checkAnswersPage.landlordDetails.charityNumberRow.value).hasCount(0)
            assertThat(checkAnswersPage.landlordDetails.companiesHouseNumberRow.value).hasCount(0)
        }

        @Test
        fun `the charity commission and number rows are shown for a charity registered with a regulator`() {
            val checkAnswersPage =
                navigator.skipToOrgLandlordRegistrationCheckAnswersPage(
                    LandlordStateSessionBuilder
                        .beforeOrgCheckAnswers()
                        .withOrgIsRegisteredCharity(true)
                        .withCharityRegisteredWith(CharityRegulator.ENGLAND_AND_WALES)
                        .withOrgCharityNumberEnglandAndWales("1234567"),
                )

            assertThat(checkAnswersPage.landlordDetails.registeredCharityRow.value).containsText("Yes")
            assertThat(checkAnswersPage.landlordDetails.charityCommissionRow.value)
                .containsText("Charities Commission of England and Wales")
            assertThat(checkAnswersPage.landlordDetails.charityNumberRow.value).containsText("1234567")
        }

        @Test
        fun `the charity commission row is shown but the number row is hidden for a charity not registered with a regulator`() {
            val checkAnswersPage =
                navigator.skipToOrgLandlordRegistrationCheckAnswersPage(
                    LandlordStateSessionBuilder
                        .beforeOrgCheckAnswers()
                        .withOrgIsRegisteredCharity(true)
                        .withCharityRegisteredWith(CharityRegulator.NONE),
                )

            assertThat(checkAnswersPage.landlordDetails.registeredCharityRow.value).containsText("Yes")
            assertThat(checkAnswersPage.landlordDetails.charityCommissionRow.value).containsText("Other")
            assertThat(checkAnswersPage.landlordDetails.charityNumberRow.value).hasCount(0)
        }

        @Test
        fun `the companies house number row is shown when registered with companies house`() {
            val checkAnswersPage =
                navigator.skipToOrgLandlordRegistrationCheckAnswersPage(
                    LandlordStateSessionBuilder
                        .beforeOrgCheckAnswers()
                        .withOrgIsRegisteredCompany(true)
                        .withOrgCompanyNumber("12345678"),
                )

            assertThat(checkAnswersPage.landlordDetails.registeredWithCompaniesHouseRow.value).containsText("Yes")
            assertThat(checkAnswersPage.landlordDetails.companiesHouseNumberRow.value).containsText("12345678")
        }
    }
}
