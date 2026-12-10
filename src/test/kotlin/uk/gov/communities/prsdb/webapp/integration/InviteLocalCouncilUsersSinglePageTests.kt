package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import com.microsoft.playwright.options.FormData
import com.microsoft.playwright.options.RequestOptions
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.ManageLocalCouncilUsersPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage.Companion.assertPageIs
import kotlin.test.assertEquals

class InviteLocalCouncilUsersSinglePageTests : IntegrationTestWithImmutableData("data-invite-local-council-users.sql") {
    @Test
    fun `inviting a new LocalCouncil user shows validation errors if the email addresses don't match`() {
        val invitePage = navigator.goToInviteNewLocalCouncilUser(1)
        invitePage.submitMismatchedEmails("test@example.com", "different@example.com")
        assertThat(invitePage.form.getErrorMessage()).containsText("Both email addresses should match")
    }

    @Test
    fun `the invite a new LocalCouncil user page back link returns to the manage users page`(page: Page) {
        val invitePage = navigator.goToInviteNewLocalCouncilUser(1)
        invitePage.backLink.clickAndWait()
        assertPageIs(page, ManageLocalCouncilUsersPage::class)
    }

    @ParameterizedTest
    @ValueSource(strings = ["email[0]", "email[key]"])
    fun `submitting with an indexed or keyed field name returns 400`(
        fieldName: String,
        page: Page,
    ) {
        val invitePage = navigator.goToInviteNewLocalCouncilUser(1)
        val response =
            page.request().post(
                page.url(),
                RequestOptions.create().setForm(
                    FormData.create().set("_csrf", invitePage.form.csrfToken).set(fieldName, "test@example.com"),
                ),
            )
        assertEquals(400, response.status())
        response.dispose()
    }
}
