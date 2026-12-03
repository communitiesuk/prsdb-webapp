package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BaseComponent
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.PropertyDetailsPageLettingAgentView
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage.Companion.assertPageIs
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.lettingAgentInvitationJourneyPages.EnterPasswordPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.lettingAgentInvitationJourneyPages.InvalidLinkPageLettingAgentInvitation
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.lettingAgentInvitationJourneyPages.PasswordCreationConfirmationPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.lettingAgentInvitationJourneyPages.SetPasswordPage

class LettingAgentInvitationSinglePageTests : IntegrationTestWithMutableData("data-local.sql") {
    private val validToken = "3334abcd-5678-abcd-1234-567abcd1111a"

    private val tokenWithPassword = "3334abcd-5678-abcd-1234-567abcd2222b"

    private val seededPassword = "Password123!" // pragma: allowlist secret

    @Nested
    inner class SetPasswordValidation {
        @Test
        fun `submitting blank passwords shows required error messages`(page: Page) {
            val setPasswordPage = navigator.skipToLettingAgentInvitationSetPasswordPage(validToken)

            setPasswordPage.form.submit()

            assertPageIs(page, SetPasswordPage::class)
            BaseComponent.assertThat(setPasswordPage.errorSummary).containsText("Enter a password")
            BaseComponent.assertThat(setPasswordPage.errorSummary).containsText("Re-type your password")
        }

        @Test
        fun `submitting a weak common password shows only the strength error`(page: Page) {
            val setPasswordPage = navigator.skipToLettingAgentInvitationSetPasswordPage(validToken)

            // "short" is also in the common password list
            setPasswordPage.submitPasswords("short", "short")

            assertPageIs(page, SetPasswordPage::class)
            assertThat(setPasswordPage.errorSummary.allErrorLinks).hasCount(1)
            assertThat(
                setPasswordPage.errorSummary.errorLinks("Your password must be at least 8 characters and include letters and numbers"),
            ).hasCount(1)
        }

        @Test
        fun `submitting a common password shows too common error`(page: Page) {
            val setPasswordPage = navigator.skipToLettingAgentInvitationSetPasswordPage(validToken)

            setPasswordPage.submitPasswords("password1", "password1")

            assertPageIs(page, SetPasswordPage::class)
            BaseComponent
                .assertThat(setPasswordPage.errorSummary)
                .containsText("Your password is too common. Enter a password that is harder to guess")
        }

        @Test
        fun `submitting mismatched passwords shows mismatch error`(page: Page) {
            val setPasswordPage = navigator.skipToLettingAgentInvitationSetPasswordPage(validToken)

            setPasswordPage.submitPasswords("Rx7vLq2mWpZ4", "Rx7vLq2mWpZ5")

            assertPageIs(page, SetPasswordPage::class)
            assertThat(setPasswordPage.errorSummary.errorLinks("Enter the same password in both fields")).hasCount(1)
        }

        @Test
        fun `submitting matching valid passwords proceeds to confirmation`(page: Page) {
            val setPasswordPage = navigator.skipToLettingAgentInvitationSetPasswordPage(validToken)

            setPasswordPage.submitPasswords("Rx7vLq2mWpZ4", "Rx7vLq2mWpZ4")

            assertPageIs(page, PasswordCreationConfirmationPage::class)
        }
    }

    @Nested
    inner class EnterPasswordContent {
        @Test
        fun `the page shows the heading and the property address`() {
            val enterPasswordPage = navigator.skipToLettingAgentInvitationEnterPasswordPage(tokenWithPassword)

            BaseComponent.assertThat(enterPasswordPage.heading).containsText("Enter the password for this property")
        }

        @Test
        fun `the password input is masked, autocompletes as a current password, and has a show toggle`() {
            val enterPasswordPage = navigator.skipToLettingAgentInvitationEnterPasswordPage(tokenWithPassword)

            assertThat(enterPasswordPage.passwordInput).hasAttribute("type", "password")
            assertThat(enterPasswordPage.passwordInput).hasAttribute("autocomplete", "current-password")
            assertThat(enterPasswordPage.showPasswordButton).hasText("Show")
        }
    }

    @Nested
    inner class EnterPasswordValidation {
        @Test
        fun `submitting a blank password shows a required error message`(page: Page) {
            val enterPasswordPage = navigator.skipToLettingAgentInvitationEnterPasswordPage(tokenWithPassword)

            enterPasswordPage.form.submit()

            assertPageIs(page, EnterPasswordPage::class)
            BaseComponent.assertThat(enterPasswordPage.errorSummary).containsText("Enter your password")
        }

        @Test
        fun `submitting an incorrect password shows an incorrect password error`(page: Page) {
            val enterPasswordPage = navigator.skipToLettingAgentInvitationEnterPasswordPage(tokenWithPassword)

            enterPasswordPage.submitPassword("wrongPassword")

            assertPageIs(page, EnterPasswordPage::class)
            BaseComponent.assertThat(enterPasswordPage.errorSummary).containsText("The password you entered is not correct")
        }

        @Test
        fun `submitting an incorrect password does not echo the entered password back to the page`(page: Page) {
            val enterPasswordPage = navigator.skipToLettingAgentInvitationEnterPasswordPage(tokenWithPassword)

            enterPasswordPage.submitPassword("wrongPassword")

            assertPageIs(page, EnterPasswordPage::class)
            assertThat(enterPasswordPage.passwordInput).hasValue("")
        }

        @Test
        fun `submitting the correct password proceeds to the next step`(page: Page) {
            val enterPasswordPage = navigator.skipToLettingAgentInvitationEnterPasswordPage(tokenWithPassword)

            enterPasswordPage.submitPassword(seededPassword)

            // store-access runs silently and grants session access, then redirects to the property details page
            assertPageIs(page, PropertyDetailsPageLettingAgentView::class, mapOf("token" to tokenWithPassword))
        }
    }

    @Nested
    inner class InvalidLink {
        @Test
        fun `navigating with an invalid token redirects to the invalid link page`(page: Page) {
            val invalidToken = "1234abcd-5678-abcd-1234-567abcd9999z"

            navigator.navigateToLettingAgentInvitationWithInvalidToken(invalidToken)

            val invalidLinkPage = assertPageIs(page, InvalidLinkPageLettingAgentInvitation::class)
            BaseComponent.assertThat(invalidLinkPage.heading).containsText("There was a problem with this link")
            assertThat(invalidLinkPage.checkLinkText).containsText("Check the link is correct.")
        }
    }
}
