package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import org.junit.jupiter.api.Disabled
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import uk.gov.communities.prsdb.webapp.integration.IntegrationTestWithImmutableData.NestedIntegrationTestWithImmutableData
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BaseComponent.Companion.assertThat
import kotlin.test.assertEquals

@WithOrgLandlordProfile
class LandlordDetailsOrganisationContactsPageTests : IntegrationTest() {
    @Nested
    inner class BasicOrgLandlord : NestedIntegrationTestWithImmutableData("data-local.sql") {
        @Test
        @Disabled("PDJB-NONE: date of birth temporarily removed from details pages")
        fun `organisation contacts cards show only the main and registration contacts for a basic org landlord`() {
            val detailsPage = navigator.goToOrgLandlordDetails()
            detailsPage.tabs.goToOrganisationContacts()

            val mainContact = detailsPage.mainContactCard
            assertThat(mainContact.title).containsText("Local Main Contact")
            assertThat(mainContact.summaryList.emailRow.value).containsText("local-main-contact@example.com")
            assertThat(mainContact.summaryList.phoneNumberRow.value).containsText("07111111113")

            val registrationContact = detailsPage.registrationContactCard
            assertThat(registrationContact.title).containsText("Local Registrant")
            assertThat(registrationContact.summaryList.dateOfBirthRow.value).containsText("1 January 1990")
            assertThat(registrationContact.summaryList.emailRow.value).containsText("local-registrant@example.com")
            assertThat(registrationContact.summaryList.phoneNumberRow.value).containsText("07111111112")

            assertThat(detailsPage.leadTrusteeCard).isHidden()
            assertThat(detailsPage.governingBodyMembersLink).isHidden()
            assertEquals(0, detailsPage.governingBodyMemberCardCount())
        }
    }

    @Nested
    inner class TrustWithGoverningBodyMembers : NestedIntegrationTestWithImmutableData("data-mockuser-org-landlord-trust.sql") {
        @Test
        @Disabled("PDJB-NONE: date of birth temporarily removed from details pages")
        fun `organisation contacts cards show the main, lead trustee and registration contacts for a trust org landlord`() {
            val detailsPage = navigator.goToOrgLandlordDetails()
            detailsPage.tabs.goToOrganisationContacts()

            val mainContact = detailsPage.mainContactCard
            assertThat(mainContact.title).containsText("Sam Main-Contact")
            assertThat(mainContact.summaryList.emailRow.value).containsText("sam.maincontact@keystoneliving.com")
            assertThat(mainContact.summaryList.phoneNumberRow.value).containsText("02222222222")

            val leadTrustee = detailsPage.leadTrusteeCard
            assertThat(leadTrustee.title).containsText("Anita Locke")
            assertThat(leadTrustee.summaryList.dateOfBirthRow.value).containsText("8 March 2001")
            assertThat(leadTrustee.summaryList.emailRow.value).containsText("anita.locke@keystoneliving.com")
            assertThat(leadTrustee.summaryList.phoneNumberRow.value).containsText("03333333333")
            assertThat(leadTrustee.summaryList.addressRow.value).containsText("88 Kingsway Square")

            val registrationContact = detailsPage.registrationContactCard
            assertThat(registrationContact.title).containsText("Priya Registrant")
            assertThat(registrationContact.summaryList.dateOfBirthRow.value).containsText("1 January 1990")
            assertThat(registrationContact.summaryList.emailRow.value).containsText("priya.registrant@keystoneliving.com")
            assertThat(registrationContact.summaryList.phoneNumberRow.value).containsText("01111111111")
        }

        @Test
        fun `organisation contacts show a card for each governing body member with the correct rows`() {
            val detailsPage = navigator.goToOrgLandlordDetails()
            detailsPage.tabs.goToOrganisationContacts()

            assertThat(detailsPage.governingBodyMembersLink).isVisible()
            assertEquals(2, detailsPage.governingBodyMemberCardCount())

            val director = detailsPage.governingBodyMemberCard("David Director")
            assertThat(director.summaryList.roleRow.value).containsText("Director")
            assertThat(director.summaryList.dateOfBirthRow.value).containsText("18 March 1974")
            assertThat(director.summaryList.addressRow.value).containsText("12 Director Avenue")

            val partner = detailsPage.governingBodyMemberCard("Omar Hassan")
            assertThat(partner.summaryList.roleRow.value).containsText("Partner")
            assertThat(partner.summaryList.dateOfBirthRow.value).containsText("8 March 2001")
            assertThat(partner.summaryList.addressRow.value).containsText("34 Partner Lane")
        }
    }
}
