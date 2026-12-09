package uk.gov.communities.prsdb.webapp.services

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import uk.gov.communities.prsdb.webapp.constants.JOINT_LANDLORD_INVITATION_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.LETTING_AGENT_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.PROPERTY_DETAILS_SEGMENT
import uk.gov.communities.prsdb.webapp.controllers.AcceptOrganisationalLandlordUserInvitationController.Companion.ACCEPT_INVITATION_ROUTE
import uk.gov.communities.prsdb.webapp.controllers.ReactivatePropertyController
import java.net.URI
import java.util.UUID

class AbsoluteUrlProviderTests {
    @ParameterizedTest
    @ValueSource(strings = ["https://example.test", "https://example.test/landlord"])
    fun `buildLandlordPrivacyNoticeUri uses the landlord host and public landlord privacy notice route`(landlordBaseUrl: String) {
        val provider = createProvider(landlordBaseUrl = landlordBaseUrl)

        val uri = provider.buildLandlordPrivacyNoticeUri()

        assertThat(uri.toString()).isEqualTo("https://example.test/landlord/privacy-notice")
    }

    @Test
    fun `buildLandlordPrivacyNoticeLetterDisplayUrl strips the scheme and www prefix for the letter copy`() {
        val provider = createProvider(landlordBaseUrl = "https://www.example.test/landlord")

        val url = provider.buildLandlordPrivacyNoticeLetterDisplayUrl()

        assertThat(url).isEqualTo("example.test/landlord/privacy-notice")
    }

    @Test
    fun `buildLandlordDashboardUri prepends https when configured base URL has no scheme`() {
        val provider = createProvider(landlordBaseUrl = "example.test/landlord")

        val uri = provider.buildLandlordDashboardUri()

        assertThat(uri.toString()).startsWith("https://example.test/landlord")
    }

    @Test
    fun `buildLandlordDashboardUri preserves an explicit https scheme`() {
        val provider = createProvider(landlordBaseUrl = "https://example.test/landlord")

        val uri = provider.buildLandlordDashboardUri()

        assertThat(uri.toString()).startsWith("https://example.test/landlord")
    }

    @Test
    fun `buildLandlordDashboardUri preserves an explicit http scheme`() {
        val provider = createProvider(landlordBaseUrl = "http://localhost:8080/landlord")

        val uri = provider.buildLandlordDashboardUri()

        assertThat(uri.toString()).startsWith("http://localhost:8080/landlord")
    }

    @Test
    fun `buildLandlordDashboardUri clears base URL query parameters when the controller URI has none`() {
        val provider = createProvider(landlordBaseUrl = "https://example.test/landlord?source=base")

        val uri = provider.buildLandlordDashboardUri()

        assertThat(uri.query).isNull()
    }

    @Test
    fun `buildTeamMembersUri builds the landlord team members URL`() {
        val provider = createProvider(landlordBaseUrl = "https://example.test")

        val uri = provider.buildTeamMembersUri()

        assertThat(uri.toString()).isEqualTo("https://example.test/landlord/team-members")
    }

    @Test
    fun `buildLocalCouncilDashboardUri prepends https when configured base URL has no scheme`() {
        val provider = createProvider(localCouncilBaseUrl = "example.test/local-council")

        val uri = provider.buildLocalCouncilDashboardUri()

        assertThat(uri.toString()).startsWith("https://example.test/local-council")
    }

    @Test
    fun `buildJointLandlordInvitationUri prepends https when configured base URL has no scheme`() {
        val provider = createProvider(landlordBaseUrl = "example.test/landlord")

        val uri = provider.buildJointLandlordInvitationUri("token-123")

        assertThat(uri.toString()).isEqualTo("https://example.test/landlord/$JOINT_LANDLORD_INVITATION_PATH_SEGMENT?token=token-123")
    }

    @Test
    fun `buildOrganisationalLandlordInvitationUri returns the accept invitation url with the token`() {
        val provider = createProvider(landlordBaseUrl = "example.test/landlord")

        val uri = provider.buildOrganisationalLandlordInvitationUri("token-123")

        assertThat(uri.toString()).isEqualTo("https://example.test$ACCEPT_INVITATION_ROUTE?token=token-123")
    }

    @Test
    fun `buildJointLandlordInvitationUri replaces base URL query parameters with the controller query`() {
        val provider = createProvider(landlordBaseUrl = "https://example.test/landlord?source=base&token=old")

        val uri = provider.buildJointLandlordInvitationUri("token-123")

        assertThat(uri.toString()).isEqualTo("https://example.test/landlord/$JOINT_LANDLORD_INVITATION_PATH_SEGMENT?token=token-123")
    }

    @Test
    fun `buildLettingAgentPropertyDetailsUri prepends https when configured base URL has no scheme`() {
        val provider = createProvider(landlordBaseUrl = "example.test/landlord")
        val token = UUID.fromString("3334abcd-5678-abcd-1234-567abcd1111a")

        val uri = provider.buildLettingAgentPropertyDetailsUri(token)

        assertThat(
            uri.toString(),
        ).isEqualTo("https://example.test/landlord/$LETTING_AGENT_PATH_SEGMENT/$PROPERTY_DETAILS_SEGMENT/$token")
    }

    @Test
    fun `buildPropertyRegistrationPaymentReturnUri returns the payment return step url for the journey and payment`() {
        val provider = createProvider(landlordBaseUrl = "example.test/landlord")

        val uri = provider.buildPropertyRegistrationPaymentReturnUri("journey-123", "payment-reference")

        assertThat(uri.toString())
            .isEqualTo(
                "https://example.test/landlord/register-property/payment-return?journeyId=journey-123&paymentReference=payment-reference",
            )
    }

    @Test
    fun `buildPropertyReactivationPaymentReturnUri returns the payment return step url for the property, journey and payment`() {
        val provider = createProvider(landlordBaseUrl = "example.test/landlord")

        val uri = provider.buildPropertyReactivationPaymentReturnUri(123L, "journey-123", "payment-reference")

        assertThat(uri.toString())
            .isEqualTo(
                "https://example.test/landlord/reactivate-property/123/payment-return" +
                    "?journeyId=journey-123&paymentReference=payment-reference",
            )
    }

    @Test
    fun `buildCrossSiteEntryUri returns the cross-site entry url for the destination`() {
        val provider = createProvider()
        val destination = provider.buildPropertyRegistrationPaymentReturnUri("journey-123", "payment-reference")

        val uri = provider.buildCrossSiteEntryUri(destination)

        assertThat(uri.toString()).isEqualTo(
            "https://example.test/cross-site-entry/landlord/register-property/payment-return" +
                "?journeyId=journey-123&paymentReference=payment-reference",
        )
    }

    @Test
    fun `buildCrossSiteEntryUri keeps the destination's encoding`() {
        val uri = createProvider().buildCrossSiteEntryUri(URI("https://example.test/landlord/some%20path?journeyId=journey%26123"))

        assertThat(uri.toString()).isEqualTo("https://example.test/cross-site-entry/landlord/some%20path?journeyId=journey%26123")
    }

    @Test
    fun `buildPropertyReactivationUri returns the property specific reactivation URL`() {
        val provider = createProvider(landlordBaseUrl = "example.test/landlord")

        val uri = provider.buildPropertyReactivationUri(42L)

        assertThat(uri.toString()).isEqualTo(
            "https://example.test" + ReactivatePropertyController.getPropertyReactivationPath(42L),
        )
    }

    @Test
    fun `buildPropertyDetailsUri returns the landlord property details URL`() {
        val provider = createProvider(landlordBaseUrl = "example.test/landlord")

        val uri = provider.buildPropertyDetailsUri(42L)

        assertThat(uri.toString()).isEqualTo("https://example.test/landlord/$PROPERTY_DETAILS_SEGMENT/42")
    }

    private fun createProvider(
        landlordBaseUrl: String = "https://example.test/landlord",
        localCouncilBaseUrl: String = "https://example.test/local-council",
    ): AbsoluteUrlProvider = AbsoluteUrlProvider(landlordBaseUrl, localCouncilBaseUrl)
}
