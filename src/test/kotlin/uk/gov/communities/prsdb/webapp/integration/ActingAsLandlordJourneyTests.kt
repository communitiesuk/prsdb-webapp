package uk.gov.communities.prsdb.webapp.integration

import com.google.i18n.phonenumbers.PhoneNumberUtil
import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.springframework.test.context.bean.override.mockito.MockitoBean
import uk.gov.communities.prsdb.webapp.constants.LANDLORD_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.SYSTEM_OPERATOR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.helpers.DateTimeHelper
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BaseComponent.Companion.assertThat
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.LandlordDetailsPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.PropertyDetailsPageLandlordView
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage.Companion.assertPageIs
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage.Companion.createValidPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.inviteJointLandlordJourneyPages.CheckInvitationsPageInviteJointLandlord
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.inviteJointLandlordJourneyPages.CheckJointLandlordsFormPageInviteJointLandlord
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.inviteJointLandlordJourneyPages.InviteJointLandlordConfirmationPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyRegistrationJourneyPages.PaymentSummaryFormPagePropertyRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.updateGasSafetyJourneyPages.CheckGasCertUploadsFormPageUpdateGasSafety
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.updateGasSafetyJourneyPages.CheckGasSafetyAnswersFormPageUpdateGasSafety
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.updateGasSafetyJourneyPages.GasCertIssueDateFormPageUpdateGasSafety
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.updateGasSafetyJourneyPages.HasGasCertFormPageUpdateGasSafety
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.updateGasSafetyJourneyPages.HasGasSupplyFormPageUpdateGasSafety
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.updateGasSafetyJourneyPages.UploadGasCertFormPageUpdateGasSafety
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.updateLandlordDetailsPages.PhoneNumberFormPageUpdateLandlordDetails
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.JointLandlordInvitationConfirmationEmail
import uk.gov.communities.prsdb.webapp.services.EmailNotificationService
import uk.gov.communities.prsdb.webapp.testHelpers.extensions.getFormattedUkPhoneNumber
import java.nio.file.Path
import kotlin.test.assertContains
import kotlin.test.assertEquals

// TODO PDJB-1917: Add a test that a system operator acting as an organisation admin can update the organisation's
//  details (e.g. phone number) once there is a way to act as an organisation member from the landlord details page
class ActingAsLandlordJourneyTests : IntegrationTestWithMutableData("data-local.sql") {
    private val phoneNumberUtil = PhoneNumberUtil.getInstance()

    @MockitoBean
    private lateinit var jointLandlordInvitationConfirmationEmailSender: EmailNotificationService<JointLandlordInvitationConfirmationEmail>

    @BeforeEach
    fun startActingAsLandlord() {
        navigator.startActingAsLandlord(ACTED_AS_LANDLORD_ID)
    }

    @Test
    fun `a system operator acting as a landlord can update the gas safety certificate of a property`(page: Page) {
        var propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(PROPERTY_OWNERSHIP_ID)
        assertInActingArea(page)
        propertyDetailsPage.tabs.goToPeopleResponsible()
        assertEquals("$ACTED_AS_LANDLORD_NAME (you)", propertyDetailsPage.landlordSummaryCards[0].title.getText())
        propertyDetailsPage.tabs.goToComplianceInformation()
        propertyDetailsPage.gasSafetyCard
            .getAction("Change")
            .link
            .clickAndWait()

        val hasGasSupplyPage = assertPageIs(page, HasGasSupplyFormPageUpdateGasSafety::class, propertyUrlArguments)
        assertInActingArea(page)
        hasGasSupplyPage.submitHasGasSupply()

        val hasGasCertPage = assertPageIs(page, HasGasCertFormPageUpdateGasSafety::class, propertyUrlArguments)
        assertInActingArea(page)
        hasGasCertPage.submitHasCertificate()

        val issueDatePage = assertPageIs(page, GasCertIssueDateFormPageUpdateGasSafety::class, propertyUrlArguments)
        assertInActingArea(page)
        issueDatePage.submitDate(DateTimeHelper().getCurrentDateInUK())

        val uploadPage = assertPageIs(page, UploadGasCertFormPageUpdateGasSafety::class, propertyUrlArguments)
        assertInActingArea(page)
        uploadPage.uploadGasCertificate(Path.of("src/test/resources/test-files/blank.png"))

        val checkUploadsPage = assertPageIs(page, CheckGasCertUploadsFormPageUpdateGasSafety::class, propertyUrlArguments)
        assertInActingArea(page)
        checkUploadsPage.form.submit()

        val checkAnswersPage = assertPageIs(page, CheckGasSafetyAnswersFormPageUpdateGasSafety::class, propertyUrlArguments)
        assertInActingArea(page)
        checkAnswersPage.form.submit()

        propertyDetailsPage = assertPageIs(page, PropertyDetailsPageLandlordView::class, propertyUrlArguments)
        assertInActingArea(page)
        propertyDetailsPage.tabs.goToComplianceInformation()
        assertThat(propertyDetailsPage.gasSafetyCard.summaryList.yourCertificateRow.value).containsText("Pending virus scan")
    }

    @Test
    fun `a system operator acting as a landlord can update the landlord's phone number`(page: Page) {
        var landlordDetailsPage = navigator.goToLandlordDetails()
        assertInActingArea(page)
        assertThat(landlordDetailsPage.personalDetailsSummaryList.nameRow.value).containsText(ACTED_AS_LANDLORD_NAME)
        landlordDetailsPage.personalDetailsSummaryList.phoneNumberRow.actions.firstActionLink
            .clickAndWait()

        val updatePhoneNumberPage = assertPageIs(page, PhoneNumberFormPageUpdateLandlordDetails::class)
        assertInActingArea(page)
        val newPhoneNumber = phoneNumberUtil.getFormattedUkPhoneNumber()
        updatePhoneNumberPage.submitPhoneNumber(newPhoneNumber)

        landlordDetailsPage = assertPageIs(page, LandlordDetailsPage::class)
        assertInActingArea(page)
        assertThat(landlordDetailsPage.personalDetailsSummaryList.nameRow.value).containsText(ACTED_AS_LANDLORD_NAME)
        assertThat(landlordDetailsPage.personalDetailsSummaryList.phoneNumberRow.value).containsText(newPhoneNumber)
    }

    @Test
    fun `a system operator acting as a landlord can register a property up to the payment page`(page: Page) {
        val checkAnswersPage = navigator.goToPropertyRegistrationCheckAnswersPageWithPayments()
        assertInActingArea(page)
        checkAnswersPage.confirm()

        createValidPage(page, PaymentSummaryFormPagePropertyRegistration::class)
        assertInActingArea(page)
    }

    @Test
    fun `a system operator acting as a landlord can invite a joint landlord and the confirmation is sent to the landlord`(page: Page) {
        val inviteJointLandlordPage = navigator.goToInviteJointLandlordPage(PROPERTY_OWNERSHIP_ID)
        assertInActingArea(page)
        inviteJointLandlordPage.submitEmail(INVITED_EMAIL)

        val checkJointLandlordsPage = assertPageIs(page, CheckJointLandlordsFormPageInviteJointLandlord::class, propertyUrlArguments)
        assertInActingArea(page)
        checkJointLandlordsPage.form.submit()

        val checkInvitationsPage = assertPageIs(page, CheckInvitationsPageInviteJointLandlord::class, propertyUrlArguments)
        assertInActingArea(page)
        checkInvitationsPage.confirm()

        val confirmationPage = assertPageIs(page, InviteJointLandlordConfirmationPage::class, propertyUrlArguments)
        assertInActingArea(page)
        assertThat(confirmationPage.confirmationBanner.title).containsText("Invitations sent")
        verify(jointLandlordInvitationConfirmationEmailSender).sendEmail(eq(ACTED_AS_LANDLORD_EMAIL), any())
        verify(jointLandlordInvitationConfirmationEmailSender, never()).sendEmail(eq(SIGNED_IN_USER_EMAIL), any())
    }

    @Test
    fun `a system operator acting as a landlord sees the success banner after resending a pending joint landlord invitation`(page: Page) {
        val propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(PROPERTY_OWNERSHIP_ID)
        assertInActingArea(page)
        propertyDetailsPage.tabs.goToPeopleResponsible()
        propertyDetailsPage.pendingInvitationsSummary.click()
        propertyDetailsPage.resendPendingInvitationLink(PENDING_INVITATION_EMAIL).clickAndWait()

        assertPageIs(page, PropertyDetailsPageLandlordView::class, propertyUrlArguments)
        assertInActingArea(page)
        val successBanner = page.locator(".govuk-notification-banner--success")
        assertThat(successBanner).isVisible()
        assertThat(successBanner).containsText(PENDING_INVITATION_EMAIL)
    }

    private fun assertInActingArea(page: Page) {
        assertContains(page.url(), "/$SYSTEM_OPERATOR_PATH_SEGMENT/$LANDLORD_PATH_SEGMENT/")
    }

    companion object {
        private const val ACTED_AS_LANDLORD_ID = 2L
        private const val ACTED_AS_LANDLORD_NAME = "Alexandra Davies"
        private const val ACTED_AS_LANDLORD_EMAIL = "alexandra.q.davies@example.com"
        private const val SIGNED_IN_USER_EMAIL = "alex.surname@example.com"

        // Owned jointly by the acted as landlord and the signed in user
        private const val PROPERTY_OWNERSHIP_ID = 8L
        private const val INVITED_EMAIL = "new.joint.landlord@example.com"
        private const val PENDING_INVITATION_EMAIL = "jl.pending.one@example.com"
        private val propertyUrlArguments = mapOf("propertyOwnershipId" to PROPERTY_OWNERSHIP_ID.toString())
    }
}
