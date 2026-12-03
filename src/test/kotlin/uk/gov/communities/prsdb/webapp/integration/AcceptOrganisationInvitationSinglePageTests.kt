package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import uk.gov.communities.prsdb.webapp.constants.MULTI_USER_ORGANISATIONS
import uk.gov.communities.prsdb.webapp.integration.IntegrationTestWithImmutableData.NestedIntegrationTestWithImmutableData
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BaseComponent
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.acceptInvitationJourneyPages.EmailAddressPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.acceptInvitationJourneyPages.FullNamePage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.acceptInvitationJourneyPages.JoinOrganisationPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage.Companion.assertPageIs
import kotlin.test.assertEquals

class AcceptOrganisationInvitationSinglePageTests : IntegrationTestWithImmutableData("data-local.sql") {
    private val adminInvitationToken = "1234abcd-5678-abcd-1234-567abcd2222a"
    private val editorInvitationToken = "1234abcd-5678-abcd-1234-567abcd2222b"

    // TODO PDJB-1828: Delete enable feature flag when MULTI_USER_ORGANISATIONS is always enabled
    @BeforeEach
    fun enableFeatureFlag() {
        featureFlagManager.enable(MULTI_USER_ORGANISATIONS)
    }

    @Nested
    inner class AcceptOrganisationInvitationStepFullName {
        @Test
        fun `full name page shows the heading and button`() {
            // Arrange and Act
            val fullNamePage = navigator.goToAcceptOrganisationalLandlordInvitationFullNamePage()

            // Assert
            assertEquals("What is your full name?", fullNamePage.heading.getText().trim())
            BaseComponent.assertThat(fullNamePage.form.submitButton).isVisible()
        }

        @Test
        fun `the full name input has the name autocomplete attribute`() {
            val fullNamePage = navigator.goToAcceptOrganisationalLandlordInvitationFullNamePage()
            assertThat(fullNamePage.form.nameInput.locator).hasAttribute("autocomplete", "name")
        }

        @Test
        fun `submitting an empty full name returns an error`(page: Page) {
            // Arrange
            val fullNamePage = navigator.goToAcceptOrganisationalLandlordInvitationFullNamePage()

            // Act
            fullNamePage.form.submit()

            // Assert
            assertThat(fullNamePage.form.getErrorMessage()).containsText("You must enter your full name")
            assertPageIs(page, FullNamePage::class)
        }

        @ParameterizedTest
        @ValueSource(strings = ["", "   ", "\t"])
        fun `submitting null or whitespace full name returns an error`(
            blankFullName: String,
            page: Page,
        ) {
            // Arrange
            val fullNamePage = navigator.goToAcceptOrganisationalLandlordInvitationFullNamePage()

            // Act
            fullNamePage.submitName(blankFullName)

            // Assert
            assertThat(fullNamePage.form.getErrorMessage()).containsText("You must enter your full name")
            assertPageIs(page, FullNamePage::class)
        }

        @Test
        fun `full name page back link returns to join organisation page`(page: Page) {
            // Arrange
            val fullNamePage = navigator.goToAcceptOrganisationalLandlordInvitationFullNamePage()

            // Act
            fullNamePage.backLink.clickAndWait()

            // Assert
            assertPageIs(page, JoinOrganisationPage::class)
        }
    }

    @Nested
    inner class AcceptOrganisationInvitationStepEmailAddress {
        @Test
        fun `email address page shows the heading and button`() {
            // Arrange and Act
            val emailAddressPage = navigator.goToAcceptOrganisationalLandlordInvitationEmailAddressPage()

            // Assert
            assertEquals("What is your email address?", emailAddressPage.heading.getText().trim())
            BaseComponent.assertThat(emailAddressPage.form.submitButton).isVisible()
        }

        @Test
        fun `submitting an empty email address returns an error`(page: Page) {
            // Arrange
            val emailAddressPage = navigator.goToAcceptOrganisationalLandlordInvitationEmailAddressPage()

            // Act
            emailAddressPage.submitEmail("")

            // Assert
            val emailPage = assertPageIs(page, EmailAddressPage::class)
            assertThat(emailPage.form.getErrorMessage())
                .containsText("Enter your email address")
        }

        @ParameterizedTest
        @ValueSource(strings = ["", "   ", "\t"])
        fun `submitting empty or whitespace email address returns an error`(
            blankEmail: String,
            page: Page,
        ) {
            // Arrange
            val emailAddressPage = navigator.goToAcceptOrganisationalLandlordInvitationEmailAddressPage()

            // Act
            emailAddressPage.submitEmail(blankEmail)

            // Assert
            assertThat(emailAddressPage.form.getErrorMessage()).containsText("Enter your email address")
            assertPageIs(page, EmailAddressPage::class)
        }

        @Test
        fun `submitting an invalid email address returns an error`(page: Page) {
            // Arrange
            val emailAddressPage = navigator.goToAcceptOrganisationalLandlordInvitationEmailAddressPage()

            // Act
            emailAddressPage.submitEmail("notAnEmail")

            // Assert
            val emailPage = assertPageIs(page, EmailAddressPage::class)
            assertThat(emailPage.form.getErrorMessage())
                .containsText("Enter an email address in the correct format, like name@example.com")
        }

        @Test
        fun `email address page back link returns to full name page`(page: Page) {
            // Arrange
            val emailAddressPage = navigator.goToAcceptOrganisationalLandlordInvitationEmailAddressPage()

            // Act
            emailAddressPage.backLink.clickAndWait()

            // Assert
            assertPageIs(page, FullNamePage::class)
        }
    }

    @Nested
    inner class AcceptOrganisationInvitationEmailAddressHint :
        NestedIntegrationTestWithImmutableData(
            listOf("data-local.sql", "data-overlay-mockuser-is-not-a-landlord.sql"),
        ) {
        @Test
        fun `email address page hint mentions administrator for an administrator invitation`(page: Page) {
            // Arrange and Act
            val emailAddressPage = goToEmailAddressPageWithToken(page, adminInvitationToken)

            // Assert
            assertThat(emailAddressPage.hint).containsText("As an administrator")
        }

        @Test
        fun `email address page hint mentions editor for an editor invitation`(page: Page) {
            // Arrange and Act
            val emailAddressPage = goToEmailAddressPageWithToken(page, editorInvitationToken)

            // Assert
            assertThat(emailAddressPage.hint).containsText("As an editor")
        }

        private fun goToEmailAddressPageWithToken(
            page: Page,
            token: String,
        ): EmailAddressPage {
            navigator.goToAcceptOrganisationalLandlordInvitationJourneyWithValidToken(token).form.submit()
            assertPageIs(page, FullNamePage::class).submitName("Jane Smith")
            return assertPageIs(page, EmailAddressPage::class)
        }
    }

    @Nested
    inner class AcceptOrganisationInvitationCheckAnswersStep {
        @Test
        fun `check answers displays the organisation and invitee details with only name and email editable`(page: Page) {
            // Arrange
            val checkAnswersPage = navigator.goToAcceptOrganisationalLandlordInvitationCheckAnswersPage()

            // Assert
            assertThat(checkAnswersPage.summaryList.organisationRow.value).containsText("Local Organisation Landlord")
            BaseComponent.assertThat(checkAnswersPage.summaryList.organisationRow.actions.firstActionLink).isHidden()
            assertThat(checkAnswersPage.summaryList.nameRow.value).containsText("Jane Smith")
            BaseComponent.assertThat(checkAnswersPage.summaryList.nameRow.actions.firstActionLink).isVisible()
            assertThat(checkAnswersPage.summaryList.emailRow.value).containsText("invitee@example.com")
            BaseComponent.assertThat(checkAnswersPage.summaryList.emailRow.actions.firstActionLink).isVisible()
        }

        @Test
        fun `name change link opens full name page with saved value`(page: Page) {
            // Arrange
            val checkAnswersPage = navigator.goToAcceptOrganisationalLandlordInvitationCheckAnswersPage()

            // Act
            checkAnswersPage.summaryList.nameRow.clickFirstActionLinkAndWait()

            // Assert
            val fullNamePage = assertPageIs(page, FullNamePage::class)
            assertThat(fullNamePage.form.nameInput.locator).hasValue("Jane Smith")
        }

        @Test
        fun `email change link opens email page with saved value`(page: Page) {
            // Arrange
            val checkAnswersPage = navigator.goToAcceptOrganisationalLandlordInvitationCheckAnswersPage()

            // Act
            checkAnswersPage.summaryList.emailRow.clickFirstActionLinkAndWait()

            // Assert
            val emailAddressPage = assertPageIs(page, EmailAddressPage::class)
            assertThat(emailAddressPage.emailInput.locator).hasValue("invitee@example.com")
        }

        @Test
        fun `check answers back link returns to email address page`(page: Page) {
            // Arrange
            val checkAnswersPage = navigator.goToAcceptOrganisationalLandlordInvitationCheckAnswersPage()

            // Act
            checkAnswersPage.backLink.clickAndWait()

            // Assert
            assertPageIs(page, EmailAddressPage::class)
        }
    }
}
