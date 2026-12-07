package uk.gov.communities.prsdb.webapp.integration.journeyMap.siteMap

import uk.gov.communities.prsdb.webapp.constants.ASSETS_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.CONFIRM_SIGN_OUT_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.DELETE_INCOMPLETE_PROPERTY_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.FAILOVER_TEST_ENDPOINTS
import uk.gov.communities.prsdb.webapp.constants.LANDLORD_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.LOCAL_COUNCIL_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.REMOVE_EXPIRED_INVITE_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.RESEND_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.SIGN_OUT_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.START_PAGE_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.SYSTEM_OPERATOR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.controllers.CookiesController
import uk.gov.communities.prsdb.webapp.controllers.CustomErrorController
import uk.gov.communities.prsdb.webapp.controllers.FailoverTestController
import uk.gov.communities.prsdb.webapp.controllers.LandlordController
import uk.gov.communities.prsdb.webapp.controllers.LandlordDetailsController
import uk.gov.communities.prsdb.webapp.controllers.LandlordPrivacyNoticeController
import uk.gov.communities.prsdb.webapp.controllers.PropertyDetailsController
import uk.gov.communities.prsdb.webapp.controllers.RegisterLandlordController
import uk.gov.communities.prsdb.webapp.controllers.TeamMembersController
import uk.gov.communities.prsdb.webapp.controllers.UpdateLandlordPhoneNumberController
import uk.gov.communities.prsdb.webapp.integration.journeyMap.JourneyMapHarness
import uk.gov.communities.prsdb.webapp.integration.journeyMap.descriptors.SharedSeeds
import uk.gov.communities.prsdb.webapp.journeyMap.model.ManifestEntry
import uk.gov.communities.prsdb.webapp.journeyMap.siteMap.SitePage
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.PhoneNumberStep

data class SiteMapCapture(
    val pageId: String,
    val url: String,
)

data class SiteMapState(
    val label: String,
    val seedScripts: List<String>,
    val signedIn: Boolean,
    val captures: List<SiteMapCapture>,
    val arrange: (JourneyMapHarness) -> Unit = {},
)

object SiteMapDescriptors {
    private const val LOCAL_SEED = SharedSeeds.LOCAL_SEED
    private const val NOT_FOUND_ROUTE = "/$LANDLORD_PATH_SEGMENT/journey-map-page-not-found"
    private const val DELETE_INCOMPLETE_PROPERTY_ROUTE = "/$LANDLORD_PATH_SEGMENT/$DELETE_INCOMPLETE_PROPERTY_PATH_SEGMENT"
    private const val REGISTRATION_START_ROUTE = "${RegisterLandlordController.LANDLORD_REGISTRATION_ROUTE}/$START_PAGE_PATH_SEGMENT"

    // Inactive landlords cannot change their details, and every other page the harness can open allows the mock user's roles
    private const val ACCESS_DENIED_ROUTE =
        "${UpdateLandlordPhoneNumberController.UPDATE_PHONE_NUMBER_ROUTE}/${PhoneNumberStep.ROUTE_SEGMENT}"
    private const val PROPERTY_ID = 1L
    private const val PROPERTY_WITH_PROPERTY_MANAGER_ID = 37L
    private const val PROPERTY_WITH_LETTING_AGENT_ID = 39L
    private const val INACTIVE_PROPERTY_ID = 52L
    private const val PROPERTY_WITH_FREEHOLDERS_AND_SUPERIOR_LANDLORD_ID = 55L

    val pages =
        listOf(
            SitePage("registrationStart", "Register your rental property", REGISTRATION_START_ROUTE),
            SitePage("cookies", "Cookies", CookiesController.COOKIES_ROUTE),
            SitePage("privacyNotice", "Privacy notice", LandlordPrivacyNoticeController.LANDLORD_PRIVACY_NOTICE_ROUTE),
            SitePage("signedOut", "You have been signed out", "/$SIGN_OUT_PATH_SEGMENT"),
            SitePage("dashboard", "Dashboard", LandlordController.LANDLORD_DASHBOARD_URL),
            SitePage("outstandingActions", "Outstanding actions", LandlordController.OUTSTANDING_ACTIONS_URL),
            SitePage("incompleteProperties", "Incomplete properties", LandlordController.INCOMPLETE_PROPERTIES_URL),
            SitePage("deleteIncompleteProperty", "Delete an incomplete property", DELETE_INCOMPLETE_PROPERTY_ROUTE),
            SitePage("yourDetails", "Your details", LandlordDetailsController.LANDLORD_DETAILS_FOR_LANDLORD_ROUTE),
            SitePage("propertyDetails", "Property details", PropertyDetailsController.LANDLORD_PROPERTY_DETAILS_ROUTE),
            SitePage("teamMembers", "Team members", TeamMembersController.TEAM_MEMBERS_ROUTE),
            SitePage("confirmSignOut", "Are you sure you want to log out?", "/$CONFIRM_SIGN_OUT_PATH_SEGMENT"),
            SitePage("notFound", "Page not found", NOT_FOUND_ROUTE, expectedStatus = 404, linkable = false),
            SitePage("accessDenied", "You do not have permission to access this page", ACCESS_DENIED_ROUTE, 403, linkable = false),
            SitePage(
                "serviceProblem",
                "Sorry, there is a problem with the service",
                FailoverTestController.ERROR_500_URL_ROUTE,
                expectedStatus = 500,
                linkable = false,
            ),
            SitePage("checkAnswersError", "Check your answers error", CustomErrorController.CYA_ERROR_ROUTE, linkable = false),
            SitePage("updateConflict", "Update conflict", CustomErrorController.UPDATE_CONFLICT_ERROR_ROUTE, linkable = false),
            SitePage(
                "fileTooLarge",
                "The file you selected was too large",
                CustomErrorController.FILE_TOO_LARGE_ERROR_ROUTE,
                linkable = false,
            ),
        )

    private fun capture(pageId: String) = SiteMapCapture(pageId, pages.single { it.id == pageId }.route)

    private fun propertyDetails(propertyOwnershipId: Long) =
        SiteMapCapture("propertyDetails", PropertyDetailsController.getPropertyDetailsPath(propertyOwnershipId))

    private fun propertyState(
        label: String,
        overlay: String?,
        propertyOwnershipId: Long = PROPERTY_ID,
    ) = SiteMapState(label, listOfNotNull(LOCAL_SEED, overlay), signedIn = true, listOf(propertyDetails(propertyOwnershipId)))

    val states =
        listOf(
            SiteMapState(
                "Signed out",
                listOf(LOCAL_SEED),
                signedIn = false,
                listOf("registrationStart", "cookies", "privacyNotice", "signedOut").map(::capture),
            ),
            SiteMapState(
                "Individual landlord with properties",
                listOf(LOCAL_SEED),
                signedIn = true,
                listOf("dashboard", "outstandingActions", "incompleteProperties", "yourDetails").map(::capture) +
                    propertyDetails(PROPERTY_ID) + capture("confirmSignOut"),
            ),
            SiteMapState(
                "Error pages",
                listOf(LOCAL_SEED),
                signedIn = true,
                listOf("notFound", "serviceProblem", "checkAnswersError", "updateConflict", "fileTooLarge").map(::capture),
                arrange = { it.enableFeature(FAILOVER_TEST_ENDPOINTS) },
            ),
            SiteMapState(
                "Landlord has no properties",
                listOf("data-mockuser-landlord-with-no-properties.sql"),
                signedIn = true,
                listOf("dashboard", "yourDetails").map(::capture),
            ),
            SiteMapState(
                "Landlord has incomplete properties",
                listOf("data-mockuser-landlord-with-incomplete-properties.sql"),
                signedIn = true,
                listOf("dashboard", "incompleteProperties").map(::capture),
            ),
            SiteMapState(
                "Compliance actions outstanding",
                listOf("data-mockuser-landlord-with-compliance-actions.sql"),
                signedIn = true,
                listOf("dashboard", "outstandingActions").map(::capture),
            ),
            SiteMapState(
                "Electrical certificate expired",
                listOf("data-mockuser-landlord-with-compliance-actions.sql", "data-overlay-expired-eic-outstanding-actions.sql"),
                signedIn = true,
                listOf("outstandingActions").map(::capture),
            ),
            SiteMapState(
                "Property details outstanding",
                listOf("data-mockuser-landlord-with-property-details-outstanding-actions.sql"),
                signedIn = true,
                listOf("dashboard", "outstandingActions").map(::capture),
            ),
            SiteMapState("Identity not verified", SharedSeeds.unverifiedLandlord, signedIn = true, listOf(capture("yourDetails"))),
            SiteMapState(
                "Organisation admin",
                SharedSeeds.organisationAdmin,
                signedIn = true,
                listOf("dashboard", "yourDetails", "teamMembers").map(::capture),
            ),
            SiteMapState(
                "Organisation editor",
                SharedSeeds.organisationAdmin + "journey-map/seeds/mockuser-is-org-editor.sql",
                signedIn = true,
                listOf("dashboard", "yourDetails").map(::capture),
            ),
            SiteMapState("Organisation is a trust", SharedSeeds.organisationIsTrust, signedIn = true, listOf(capture("yourDetails"))),
            SiteMapState(
                "Inactive landlord",
                listOf("data-mockuser-inactive-landlord.sql"),
                signedIn = true,
                listOf("dashboard", "yourDetails", "accessDenied").map(::capture),
            ),
            propertyState("Property is jointly owned", "journey-map/seeds/joint-landlord.sql"),
            propertyState("Property is vacant", "journey-map/seeds/property-vacant.sql"),
            propertyState("Property has a licence", "journey-map/seeds/property-licensed.sql"),
            propertyState("Tenancy details provided later", "journey-map/seeds/tenancy-provided-later.sql"),
            propertyState("Property has a pending joint landlord invitation", "journey-map/seeds/pending-invitation.sql"),
            propertyState("Property has a property manager", null, PROPERTY_WITH_PROPERTY_MANAGER_ID),
            propertyState("Property has a letting agent", null, PROPERTY_WITH_LETTING_AGENT_ID),
            propertyState("Property is deactivated", null, INACTIVE_PROPERTY_ID),
            propertyState("Property has freeholders and a superior landlord", null, PROPERTY_WITH_FREEHOLDERS_AND_SUPERIOR_LANDLORD_ID),
        )

    val entries = listOf(ManifestEntry("dashboard", "Signed in"), ManifestEntry("registrationStart", "Signed out"))

    // The service root only redirects, and the team member actions change data before returning to the team members page
    val ignoredPrefixes =
        listOf(
            "/",
            "/$LOCAL_COUNCIL_PATH_SEGMENT",
            "/$SYSTEM_OPERATOR_PATH_SEGMENT",
            "/$ASSETS_PATH_SEGMENT",
            "/local",
            "/login",
            "/oauth2",
            "${TeamMembersController.TEAM_MEMBERS_ROUTE}/$RESEND_PATH_SEGMENT",
            "${TeamMembersController.TEAM_MEMBERS_ROUTE}/$REMOVE_EXPIRED_INVITE_PATH_SEGMENT",
        )
}
