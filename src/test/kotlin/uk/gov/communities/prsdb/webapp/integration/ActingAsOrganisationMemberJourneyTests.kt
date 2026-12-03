package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.argThat
import org.mockito.kotlin.eq
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.bean.override.mockito.MockitoBean
import uk.gov.communities.prsdb.webapp.constants.ACTIVE_INACTIVE
import uk.gov.communities.prsdb.webapp.constants.LANDLORD_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.SYSTEM_OPERATOR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.enums.OrganisationalLandlordUserRole
import uk.gov.communities.prsdb.webapp.controllers.TeamMembersController
import uk.gov.communities.prsdb.webapp.database.repository.LandlordRepository
import uk.gov.communities.prsdb.webapp.database.repository.OrganisationalLandlordUserRepository
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BaseComponent.Companion.assertThat
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.ErrorPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.OrgLandlordDetailsPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.PropertyDetailsPageLandlordView
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.TeamMembersPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage.Companion.assertPageIs
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.changeOrgTeamMemberAccessLevelPages.AccessLevelPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.organisationalLandlordDeregistrationJourneyPages.AreYouSureFormPageOrganisationalLandlordDeregistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.organisationalLandlordDeregistrationJourneyPages.ConfirmationPageOrganisationalLandlordDeregistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyDeactivationJourneyPages.ConfirmPagePropertyDeactivation
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.updateLandlordDetailsPages.OrgPhoneNumberFormPageUpdateLandlordDetails
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.OrganisationalLandlordDeregistrationConfirmationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyDeactivationConfirmationEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyDeactivationInviteeCancellationEmail
import uk.gov.communities.prsdb.webapp.services.DeactivationService
import uk.gov.communities.prsdb.webapp.services.EmailNotificationService
import uk.gov.communities.prsdb.webapp.services.SwapToIndividualNudgeEmailService
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull

class
ActingAsOrganisationMemberJourneyTests : IntegrationTestWithMutableData("data-local.sql") {
    @Autowired
    private lateinit var organisationalLandlordUserRepository: OrganisationalLandlordUserRepository

    @Autowired
    private lateinit var landlordRepository: LandlordRepository

    @Autowired
    private lateinit var deactivationService: DeactivationService

    @MockitoBean
    private lateinit var deregistrationEmailSender: EmailNotificationService<OrganisationalLandlordDeregistrationConfirmationEmail>

    @MockitoBean
    private lateinit var propertyDeactivationEmailSender: EmailNotificationService<PropertyDeactivationConfirmationEmail>

    @MockitoBean
    private lateinit var inviteeCancellationEmailSender: EmailNotificationService<PropertyDeactivationInviteeCancellationEmail>

    @MockitoBean
    private lateinit var swapToIndividualNudgeEmailService: SwapToIndividualNudgeEmailService

    @Test
    fun `a system operator acting as an organisation admin can update the organisation's phone number`(page: Page) {
        navigator.startActingAsOrganisationAdministrator(ORGANISATION_ID, ADMIN_NAME)

        var orgLandlordDetailsPage = navigator.goToOrgLandlordDetails()
        assertInActingArea(page)
        orgLandlordDetailsPage.clickOrganisationPhoneNumberChangeLinkAndWait()

        val updatePhonePage = assertPageIs(page, OrgPhoneNumberFormPageUpdateLandlordDetails::class)
        assertInActingArea(page)
        updatePhonePage.submitPhoneNumber(NEW_PHONE_NUMBER)

        orgLandlordDetailsPage = assertPageIs(page, OrgLandlordDetailsPage::class)
        assertInActingArea(page)
        assertThat(orgLandlordDetailsPage.organisationDetailsSummaryList.phoneRow.value).containsText(NEW_PHONE_NUMBER)
    }

    @Test
    fun `a system operator acting as an organisation admin can change a team member's access level`(page: Page) {
        navigator.startActingAsOrganisationAdministrator(ORGANISATION_ID, ADMIN_NAME)

        var teamMembersPage = navigator.goToTeamMembers()
        assertInActingArea(page)
        teamMembersPage.tabs.goToEditors(editorCount = 1)
        teamMembersPage.editorsSummaryList.getRowByIndex(0).clickFirstActionLinkAndWait()

        val accessLevelPage = assertPageIs(page, AccessLevelPage::class)
        assertInActingArea(page)
        assertThat(accessLevelPage.currentLevelHint).hasText("$EDITOR_NAME is currently an editor.")
        accessLevelPage.submitAccessLevel(OrganisationalLandlordUserRole.ADMIN.name)

        teamMembersPage = assertPageIs(page, TeamMembersPage::class)
        assertInActingArea(page)
        assertThat(teamMembersPage.successBanner.content.heading).hasText("Access level changed")
        assertThat(teamMembersPage.successBanner.content).containsText("$EDITOR_NAME is now an administrator.")
        assertEquals(
            OrganisationalLandlordUserRole.ADMIN,
            organisationalLandlordUserRepository.findByBaseUser_Id(EDITOR_USER_ID).single().role,
        )
    }

    // TODO PDJB-2149: Delete this test along with the organisational landlord deregistration journey when the ACTIVE_INACTIVE flag is removed
    @Test
    fun `a system operator acting as an organisation admin can deregister the organisation`(page: Page) {
        featureFlagManager.disableFeature(ACTIVE_INACTIVE)
        navigator.startActingAsOrganisationAdministrator(ORGANISATION_ID, ADMIN_NAME)

        val orgLandlordDetailsPage = navigator.goToOrgLandlordDetails()
        assertInActingArea(page)
        orgLandlordDetailsPage.deleteOrganisationLink.clickAndWait()

        val areYouSurePage = assertPageIs(page, AreYouSureFormPageOrganisationalLandlordDeregistration::class)
        assertInActingArea(page)
        areYouSurePage.submitYesDelete()

        val confirmationPage = assertPageIs(page, ConfirmationPageOrganisationalLandlordDeregistration::class)
        assertInActingArea(page)
        assertThat(confirmationPage.confirmationBanner.title).containsText("Organisation deleted")
        verify(deregistrationEmailSender).sendEmail(eq(ADMIN_EMAIL), any())
        verify(deregistrationEmailSender, never()).sendEmail(eq(SIGNED_IN_USER_EMAIL), any())
    }

    @Test
    fun `a system operator acting as an organisation admin can deactivate the organisation's last active property`(page: Page) {
        deactivationService.deactivateProperty(JOINT_PROPERTY_ID)
        navigator.startActingAsOrganisationAdministrator(ORGANISATION_ID, ADMIN_NAME)

        val propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(SOLE_PROPERTY_ID)
        assertInActingArea(page)
        propertyDetailsPage.deactivatePropertyLink.clickAndWait()

        val propertyUrlArguments = mapOf("propertyOwnershipId" to SOLE_PROPERTY_ID.toString())
        val confirmPage = assertPageIs(page, ConfirmPagePropertyDeactivation::class, propertyUrlArguments)
        assertInActingArea(page)
        assertThat(confirmPage.landlordAccountHeading).isVisible()
        confirmPage.submitConfirm()

        val deactivatedPropertyDetailsPage = assertPageIs(page, PropertyDetailsPageLandlordView::class, propertyUrlArguments)
        assertInActingArea(page)
        assertThat(deactivatedPropertyDetailsPage.deactivationSuccessBanner).containsText("Property deactivated.")
        assertFalse(landlordRepository.findById(ORGANISATION_ID).get().isActive)
        verify(propertyDeactivationEmailSender).sendEmail(eq(ADMIN_EMAIL), argThat { landlordDeactivated })
        verify(propertyDeactivationEmailSender, never()).sendEmail(eq(SIGNED_IN_USER_EMAIL), any())

        val orgLandlordDetailsPage = navigator.goToOrgLandlordDetails()
        assertInActingArea(page)
        assertThat(orgLandlordDetailsPage.inactiveLandlordNotificationBanner.content.heading)
            .hasText("Your organisation’s landlord account has been deactivated.")
    }

    @Test
    fun `a system operator acting as an organisation editor cannot manage team members`(page: Page) {
        navigator.startActingAsOrganisationEditor(ORGANISATION_ID, EDITOR_NAME, editorCount = 1)

        val response = assertNotNull(navigator.navigate(TeamMembersController.TEAM_MEMBERS_ROUTE))

        assertEquals(403, response.status())
        val errorPage = assertPageIs(page, ErrorPage::class)
        assertInActingArea(page)
        assertThat(errorPage.heading).hasText("You do not have permission to access this page")
    }

    private fun assertInActingArea(page: Page) {
        assertContains(page.url(), "/$SYSTEM_OPERATOR_PATH_SEGMENT/$LANDLORD_PATH_SEGMENT/")
    }

    companion object {
        private const val ORGANISATION_ID = 36L
        private const val ADMIN_NAME = "Beth Admin"
        private const val ADMIN_EMAIL = "beth.admin@example.com"
        private const val EDITOR_NAME = "Carl Editor"
        private const val EDITOR_USER_ID = "urn:fdc:gov.uk:2022:ORG03"
        private const val SIGNED_IN_USER_EMAIL = "alex.surname@example.com"
        private const val NEW_PHONE_NUMBER = "07999123456"
        private const val SOLE_PROPERTY_ID = 47L
        private const val JOINT_PROPERTY_ID = 48L
    }
}
