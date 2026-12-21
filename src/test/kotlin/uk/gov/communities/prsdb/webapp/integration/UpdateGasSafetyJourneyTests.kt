package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import com.microsoft.playwright.options.FormData
import com.microsoft.playwright.options.RequestOptions
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.minus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import uk.gov.communities.prsdb.webapp.constants.GAS_SAFETY_CERT_VALIDITY_MONTHS
import uk.gov.communities.prsdb.webapp.constants.PRESIGNED_POST_UPLOADS
import uk.gov.communities.prsdb.webapp.database.repository.VirusScanCallbackRepository
import uk.gov.communities.prsdb.webapp.helpers.DateTimeHelper
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.PropertyDetailsPageLandlordView
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage.Companion.assertPageIs
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.updateGasSafetyJourneyPages.CheckGasCertUploadsFormPageUpdateGasSafety
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.updateGasSafetyJourneyPages.CheckGasSafetyAnswersFormPageUpdateGasSafety
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.updateGasSafetyJourneyPages.GasCertExpiredFormPageUpdateGasSafety
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.updateGasSafetyJourneyPages.GasCertIssueDateFormPageUpdateGasSafety
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.updateGasSafetyJourneyPages.HasGasCertFormPageUpdateGasSafety
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.updateGasSafetyJourneyPages.HasGasSupplyFormPageUpdateGasSafety
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.updateGasSafetyJourneyPages.RemoveGasCertUploadFormPageUpdateGasSafety
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.updateGasSafetyJourneyPages.UploadGasCertFormPageUpdateGasSafety
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps.CheckGasCertUploadsStep
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps.UploadGasCertStep
import java.nio.file.Path

class UpdateGasSafetyJourneyTests : IntegrationTestWithMutableData("data-local.sql") {
    private val propertyOwnershipId = 8L
    private val urlArguments = mapOf("propertyOwnershipId" to propertyOwnershipId.toString())
    private val currentDate = DateTimeHelper().getCurrentDateInUK()

    @Autowired
    private lateinit var virusScanCallbackRepository: VirusScanCallbackRepository

    @Test
    fun `A property can have its EPC updated to no gas supply, valid or expired`(page: Page) {
        // =====================================================================================================
        // A property can have its gas safety updated to no gas supply
        // =====================================================================================================
        // Navigate to property details and go to compliance tab
        var propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(propertyOwnershipId)
        propertyDetailsPage.tabs.goToComplianceInformation()
        propertyDetailsPage.gasSafetyCard
            .getAction("Change")
            .link
            .clickAndWait()

        // Has gas supply page
        var hasGasSupplyPage = assertPageIs(page, HasGasSupplyFormPageUpdateGasSafety::class, urlArguments)
        hasGasSupplyPage.submitHasNoGasSupply()

        // Check gas safety answers page
        var checkAnswersPage = assertPageIs(page, CheckGasSafetyAnswersFormPageUpdateGasSafety::class, urlArguments)
        assertThat(checkAnswersPage.gasSupplySummaryList.gasSupplyRow.value).containsText("No")
        checkAnswersPage.form.submit()

        // Verify we're back on property details
        propertyDetailsPage = assertPageIs(page, PropertyDetailsPageLandlordView::class, urlArguments)
        propertyDetailsPage.tabs.goToComplianceInformation()
        assertThat(propertyDetailsPage.gasSafetyCard.summaryList.hasGasSupplyRow.value).containsText("No")

        // =====================================================================================================
        // A property can have its gas safety updated with a valid certificate
        // =====================================================================================================
        propertyDetailsPage.gasSafetyCard.getAction("Change").link.clickAndWait()

        // Has gas supply page
        hasGasSupplyPage = assertPageIs(page, HasGasSupplyFormPageUpdateGasSafety::class, urlArguments)
        hasGasSupplyPage.submitHasGasSupply()

        // Has gas cert page
        var hasGasCertPage = assertPageIs(page, HasGasCertFormPageUpdateGasSafety::class, urlArguments)
        // The "Provide this later" route should not be available on the update journey
        assertThat(hasGasCertPage.provideThisLaterButton).isHidden()
        hasGasCertPage.submitHasCertificate()

        // Gas cert issue date page
        var issueDatePage = assertPageIs(page, GasCertIssueDateFormPageUpdateGasSafety::class, urlArguments)
        issueDatePage.submitDate(currentDate)

        // Upload gas cert page
        var uploadPage = assertPageIs(page, UploadGasCertFormPageUpdateGasSafety::class, urlArguments)
        uploadPage.uploadGasCertificate(Path.of("src/test/resources/test-files/blank.png"))

        // Check gas cert uploads, add another and remove files
        var checkUploadsPage = assertPageIs(page, CheckGasCertUploadsFormPageUpdateGasSafety::class, urlArguments)
        checkUploadsPage.form.addAnotherButton.clickAndWait()
        uploadPage = assertPageIs(page, UploadGasCertFormPageUpdateGasSafety::class, urlArguments)
        uploadPage.uploadGasCertificate(Path.of("src/test/resources/test-files/blank.png"))
        checkUploadsPage = assertPageIs(page, CheckGasCertUploadsFormPageUpdateGasSafety::class, urlArguments)
        checkUploadsPage.table
            .getClickableCell(0, 2)
            .link
            .clickAndWait()
        val removeGasCertUploadPage = assertPageIs(page, RemoveGasCertUploadFormPageUpdateGasSafety::class, urlArguments)
        removeGasCertUploadPage.form.radios.selectValue("true")
        removeGasCertUploadPage.form.submit()
        checkUploadsPage = assertPageIs(page, CheckGasCertUploadsFormPageUpdateGasSafety::class, urlArguments)
        checkUploadsPage.form.submit()

        // Check gas safety answers page
        checkAnswersPage = assertPageIs(page, CheckGasSafetyAnswersFormPageUpdateGasSafety::class, urlArguments)
        assertThat(checkAnswersPage.gasSupplySummaryList.gasSupplyRow.value).containsText("Yes")
        checkAnswersPage.form.submit()

        // Verify we're back on property details
        propertyDetailsPage = assertPageIs(page, PropertyDetailsPageLandlordView::class, urlArguments)
        propertyDetailsPage.tabs.goToComplianceInformation()
        assertThat(propertyDetailsPage.gasSafetyCard.summaryList.yourCertificateRow.value).containsText("Pending virus scan")

        // =====================================================================================================
        // A property can have its gas safety updated with an expired certificate
        // =====================================================================================================
        propertyDetailsPage.gasSafetyCard.getAction("Change").link.clickAndWait()

        // Has gas supply page
        hasGasSupplyPage = assertPageIs(page, HasGasSupplyFormPageUpdateGasSafety::class, urlArguments)
        hasGasSupplyPage.submitHasGasSupply()

        // Has gas cert page
        hasGasCertPage = assertPageIs(page, HasGasCertFormPageUpdateGasSafety::class, urlArguments)
        hasGasCertPage.submitHasCertificate()

        // Gas cert issue date page - enter an expired date
        val expiredIssueDate =
            currentDate
                .minus(DatePeriod(months = GAS_SAFETY_CERT_VALIDITY_MONTHS))
                .minus(DatePeriod(days = 5))
        issueDatePage = assertPageIs(page, GasCertIssueDateFormPageUpdateGasSafety::class, urlArguments)
        issueDatePage.submitDate(expiredIssueDate)

        // Gas cert expired page
        val expiredPage = assertPageIs(page, GasCertExpiredFormPageUpdateGasSafety::class, urlArguments)
        expiredPage.form.submit()

        // Check gas safety answers page
        checkAnswersPage = assertPageIs(page, CheckGasSafetyAnswersFormPageUpdateGasSafety::class, urlArguments)
        assertThat(checkAnswersPage.gasSupplySummaryList.gasSupplyRow.value).containsText("Yes")
        checkAnswersPage.form.submit()

        // Verify we're back on property details
        propertyDetailsPage = assertPageIs(page, PropertyDetailsPageLandlordView::class, urlArguments)
        propertyDetailsPage.tabs.goToComplianceInformation()
        assertThat(propertyDetailsPage.gasSafetyCard.summaryList.certificateStatusRow.value).containsText("Expired")
    }

    @Test
    fun `A metadata-only gas cert upload with valid metadata and forged upload fields is rejected and nothing is stored`(page: Page) {
        // TODO PDJB-2537: Take the CSRF token from another form and remove this when the PRESIGNED_POST_UPLOADS flag is removed
        featureFlagManager.disableFeature(PRESIGNED_POST_UPLOADS)

        val propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(propertyOwnershipId)
        propertyDetailsPage.tabs.goToComplianceInformation()
        propertyDetailsPage.gasSafetyCard.getAction("Change").link.clickAndWait()

        assertPageIs(page, HasGasSupplyFormPageUpdateGasSafety::class, urlArguments).submitHasGasSupply()
        assertPageIs(page, HasGasCertFormPageUpdateGasSafety::class, urlArguments).submitHasCertificate()
        assertPageIs(page, GasCertIssueDateFormPageUpdateGasSafety::class, urlArguments).submitDate(currentDate)
        assertPageIs(page, UploadGasCertFormPageUpdateGasSafety::class, urlArguments)
            .uploadGasCertificate(Path.of("src/test/resources/test-files/blank.png"))
        var checkUploadsPage = assertPageIs(page, CheckGasCertUploadsFormPageUpdateGasSafety::class, urlArguments)
        checkUploadsPage.form.addAnotherButton.clickAndWait()
        val uploadPage = assertPageIs(page, UploadGasCertFormPageUpdateGasSafety::class, urlArguments)
        val virusScanCallbackCountBeforeSubmission = virusScanCallbackRepository.count()

        // An ordinary URL-encoded POST with no file, valid metadata, another user's file upload id and forged upload
        // flags, including capitalised spellings that Spring's binder would also match
        val response =
            page.request().post(
                page.url(),
                RequestOptions.create().setForm(
                    FormData
                        .create()
                        .set("_csrf", uploadPage.form.csrfToken)
                        .set("name", FORGED_FILE_NAME)
                        .set("contentType", "application/pdf")
                        .set("contentLength", "1000")
                        .set("fileUploadId", OTHER_USERS_FILE_UPLOAD_ID.toString())
                        .set("FileUploadId", OTHER_USERS_FILE_UPLOAD_ID.toString())
                        .set("hasUploadFailed", "false")
                        .set("isUserSubmittedMetadataOnly", "a")
                        .set("IsUserSubmittedMetadataOnly", "false"),
                ),
            )

        assertEquals(200, response.status())
        assertTrue(response.text().contains("The selected file could not be uploaded - try again"))
        response.dispose()
        assertEquals(virusScanCallbackCountBeforeSubmission, virusScanCallbackRepository.count())

        page.navigate(page.url().replace(UploadGasCertStep.ROUTE_SEGMENT, CheckGasCertUploadsStep.ROUTE_SEGMENT))
        checkUploadsPage = assertPageIs(page, CheckGasCertUploadsFormPageUpdateGasSafety::class, urlArguments)
        assertEquals(1, checkUploadsPage.table.rows.count())
        assertThat(page.locator("main")).not().containsText(FORGED_FILE_NAME)
    }

    @Test
    fun `The back links on the gas cert pages are correct when changing answers from the check answers page`(page: Page) {
        val propertyDetailsPage = navigator.goToPropertyDetailsLandlordView(propertyOwnershipId)
        propertyDetailsPage.tabs.goToComplianceInformation()
        propertyDetailsPage.gasSafetyCard.getAction("Change").link.clickAndWait()

        assertPageIs(page, HasGasSupplyFormPageUpdateGasSafety::class, urlArguments).submitHasGasSupply()
        assertPageIs(page, HasGasCertFormPageUpdateGasSafety::class, urlArguments).submitHasCertificate()
        assertPageIs(page, GasCertIssueDateFormPageUpdateGasSafety::class, urlArguments).submitDate(currentDate)
        assertPageIs(page, UploadGasCertFormPageUpdateGasSafety::class, urlArguments)
            .uploadGasCertificate(Path.of("src/test/resources/test-files/blank.png"))
        assertPageIs(page, CheckGasCertUploadsFormPageUpdateGasSafety::class, urlArguments).form.submit()

        var checkAnswersPage = assertPageIs(page, CheckGasSafetyAnswersFormPageUpdateGasSafety::class, urlArguments)

        checkAnswersPage.certSummaryList.validGasCertRow.clickFirstActionLinkAndWait()
        assertPageIs(page, HasGasCertFormPageUpdateGasSafety::class, urlArguments).backLink.clickAndWait()
        checkAnswersPage = assertPageIs(page, CheckGasSafetyAnswersFormPageUpdateGasSafety::class, urlArguments)

        checkAnswersPage.certSummaryList.issueDateRow.clickFirstActionLinkAndWait()
        assertPageIs(page, GasCertIssueDateFormPageUpdateGasSafety::class, urlArguments).backLink.clickAndWait()
        checkAnswersPage = assertPageIs(page, CheckGasSafetyAnswersFormPageUpdateGasSafety::class, urlArguments)

        checkAnswersPage.certSummaryList.issueDateRow.clickFirstActionLinkAndWait()
        assertPageIs(page, GasCertIssueDateFormPageUpdateGasSafety::class, urlArguments).submitDate(currentDate)
        assertPageIs(page, CheckGasCertUploadsFormPageUpdateGasSafety::class, urlArguments).backLink.clickAndWait()
        assertPageIs(page, GasCertIssueDateFormPageUpdateGasSafety::class, urlArguments)
    }

    companion object {
        private const val FORGED_FILE_NAME = "forged-certificate.pdf"

        // A seeded file upload that belongs to a different property's gas safety certificate
        private const val OTHER_USERS_FILE_UPLOAD_ID = 1L
    }
}
