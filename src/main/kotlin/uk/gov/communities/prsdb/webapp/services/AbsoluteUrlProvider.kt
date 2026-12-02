package uk.gov.communities.prsdb.webapp.services

import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Service
import org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder
import org.springframework.web.servlet.mvc.method.annotation.MvcUriComponentsBuilder.on
import org.springframework.web.util.UriComponentsBuilder
import uk.gov.communities.prsdb.webapp.constants.COMPLIANCE_INFO_FRAGMENT
import uk.gov.communities.prsdb.webapp.constants.LANDLORD_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.LOCAL_COUNCIL_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.controllers.AcceptOrRejectJointLandlordInvitationController
import uk.gov.communities.prsdb.webapp.controllers.AcceptOrganisationalLandlordUserInvitationController
import uk.gov.communities.prsdb.webapp.controllers.CrossSiteEntryController
import uk.gov.communities.prsdb.webapp.controllers.LandlordController
import uk.gov.communities.prsdb.webapp.controllers.LandlordPrivacyNoticeController
import uk.gov.communities.prsdb.webapp.controllers.LettingAgentPropertyDetailsController
import uk.gov.communities.prsdb.webapp.controllers.LocalCouncilDashboardController
import uk.gov.communities.prsdb.webapp.controllers.PropertyDetailsController
import uk.gov.communities.prsdb.webapp.controllers.ReactivatePropertyController
import uk.gov.communities.prsdb.webapp.controllers.RegisterLocalCouncilUserController
import uk.gov.communities.prsdb.webapp.controllers.RegisterPropertyController
import uk.gov.communities.prsdb.webapp.controllers.TeamMembersController
import uk.gov.communities.prsdb.webapp.journeys.JourneyIdProvider
import uk.gov.communities.prsdb.webapp.journeys.shared.payment.PaymentReturnStep
import java.net.URI
import java.security.Principal
import java.util.UUID

@Service
class AbsoluteUrlProvider(
    @Value("\${base-url.landlord}") landlordBaseUrl: String,
    @Value("\${base-url.local-council}") localCouncilBaseUrl: String,
) {
    private val landlordBaseUrl: String = ensureScheme(landlordBaseUrl)
    private val localCouncilBaseUrl: String = ensureScheme(localCouncilBaseUrl)

    private companion object {
        private fun ensureScheme(baseUrl: String): String =
            if (baseUrl.startsWith("http://") || baseUrl.startsWith("https://")) baseUrl else "https://$baseUrl"
    }

    fun buildLandlordDashboardUri(): URI = uriFromMethodCall(on(LandlordController::class.java).index())

    // TODO PDJB-2234: Use the final privacy notice URL for letters and emails, accessible without logging in.
    fun buildLandlordPrivacyNoticeUri(): URI =
        UriComponentsBuilder
            .fromUriString(landlordBaseUrl)
            .replacePath(LandlordPrivacyNoticeController.LANDLORD_PRIVACY_NOTICE_ROUTE)
            .build()
            .toUri()

    // For printed letters only: without a scheme, this URL won't work as a link in emails, so use buildLandlordPrivacyNoticeUri there.
    fun buildLandlordPrivacyNoticeLetterDisplayUrl(): String =
        buildLandlordPrivacyNoticeUri()
            .toString()
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")

    fun buildLocalCouncilDashboardUri(): URI = uriFromMethodCall(on(LocalCouncilDashboardController::class.java).index())

    fun buildTeamMembersUri(): URI =
        UriComponentsBuilder
            .fromUriString(landlordBaseUrl)
            .replacePath(TeamMembersController.TEAM_MEMBERS_ROUTE)
            .build()
            .toUri()

    fun buildInvitationUri(
        token: String,
        principal: Principal,
    ): URI = uriFromMethodCall(on(RegisterLocalCouncilUserController::class.java).acceptInvitation(token, principal))

    fun buildJointLandlordInvitationUri(token: String): URI =
        uriFromMethodCall(on(AcceptOrRejectJointLandlordInvitationController::class.java).startJourney(token))

    fun buildOrganisationalLandlordInvitationUri(token: String): URI =
        uriFromMethodCall(on(AcceptOrganisationalLandlordUserInvitationController::class.java).startJourney(token))

    fun buildLettingAgentPropertyDetailsUri(token: UUID): URI =
        UriComponentsBuilder
            .fromUriString(landlordBaseUrl)
            .replacePath(LettingAgentPropertyDetailsController.getLettingAgentPropertyDetailsPath(token))
            .build()
            .toUri()

    fun buildPropertyRegistrationPaymentReturnUri(
        journeyId: String,
        paymentReference: String,
    ): URI =
        UriComponentsBuilder
            .fromUriString(landlordBaseUrl)
            .replacePath("${RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE}/${PaymentReturnStep.ROUTE_SEGMENT}")
            .queryParam(JourneyIdProvider.PARAMETER_NAME, journeyId)
            .queryParam(PaymentReferenceParameterService.PARAMETER_NAME, paymentReference)
            .build()
            .toUri()

    fun buildPropertyReactivationPaymentReturnUri(
        propertyOwnershipId: Long,
        journeyId: String,
        paymentReference: String,
    ): URI =
        UriComponentsBuilder
            .fromUriString(landlordBaseUrl)
            .replacePath(
                "${ReactivatePropertyController.getPropertyReactivationBasePath(propertyOwnershipId)}/${PaymentReturnStep.ROUTE_SEGMENT}",
            ).queryParam(JourneyIdProvider.PARAMETER_NAME, journeyId)
            .queryParam(PaymentReferenceParameterService.PARAMETER_NAME, paymentReference)
            .build()
            .toUri()

    // For a page that another site returns users to with a POST. See CrossSiteEntryController.
    fun buildCrossSiteEntryUri(destination: URI): URI =
        UriComponentsBuilder
            .fromUri(destination)
            .replacePath("${CrossSiteEntryController.CROSS_SITE_ENTRY_ROUTE}${destination.rawPath}")
            .build(true)
            .toUri()

    fun buildComplianceInformationUri(propertyOwnershipId: Long): URI {
        val baseUri = buildPropertyDetailsUri(propertyOwnershipId)
        return UriComponentsBuilder
            .fromUri(baseUri)
            .fragment(COMPLIANCE_INFO_FRAGMENT)
            .build()
            .toUri()
    }

    fun buildPropertyDetailsUri(propertyOwnershipId: Long): URI =
        uriFromMethodCall(on(PropertyDetailsController::class.java).getPropertyDetails(propertyOwnershipId))

    fun buildPropertyReactivationUri(propertyOwnershipId: Long): URI =
        UriComponentsBuilder
            .fromUriString(landlordBaseUrl)
            .replacePath(ReactivatePropertyController.getPropertyReactivationPath(propertyOwnershipId))
            .build()
            .toUri()

    private fun uriFromMethodCall(info: Any): URI {
        val methodCallUriComponents =
            MvcUriComponentsBuilder
                .fromMethodCall(
                    UriComponentsBuilder.newInstance(),
                    info,
                ).build()

        val baseUrl =
            when (methodCallUriComponents.pathSegments[0]) {
                LANDLORD_PATH_SEGMENT -> landlordBaseUrl
                LOCAL_COUNCIL_PATH_SEGMENT -> localCouncilBaseUrl
                else -> throw IllegalArgumentException("Unknown base URL for path: ${methodCallUriComponents.path}")
            }

        return UriComponentsBuilder
            .fromUriString(baseUrl)
            .pathSegment(*methodCallUriComponents.pathSegments.drop(1).toTypedArray())
            .replaceQuery(methodCallUriComponents.query)
            .fragment(methodCallUriComponents.fragment)
            .build()
            .toUri()
    }
}
