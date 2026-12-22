package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.Browser
import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import com.microsoft.playwright.options.FilePayload
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import uk.gov.communities.prsdb.webapp.constants.LANDLORD_GAS_SAFETY_URL
import uk.gov.communities.prsdb.webapp.constants.PRESIGNED_POST_UPLOADS
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BaseComponent.Companion.assertThat
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage.Companion.assertPageIs
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyRegistrationJourneyPages.CheckGasCertUploadsFormPagePropertyRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyRegistrationJourneyPages.CheckGasSafetyAnswersFormPagePropertyRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyRegistrationJourneyPages.GasCertIssueDateFormPagePropertyRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyRegistrationJourneyPages.HasGasCertFormPagePropertyRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyRegistrationJourneyPages.HasGasSupplyFormPagePropertyRegistration
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.propertyRegistrationJourneyPages.ProvideGasCertLaterFormPagePropertyRegistration
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.UploadCertificateFormModel
import uk.gov.communities.prsdb.webapp.testHelpers.builders.PropertyStateSessionBuilder
import java.nio.file.Files
import java.nio.file.Path
import java.util.regex.Pattern
import kotlin.test.assertEquals
import kotlin.test.assertFalse

class PropertyRegistrationGasSafetySinglePageTests : IntegrationTestWithImmutableData("data-local.sql") {
    @Nested
    inner class HasGasSupplyStepTests {
        @Test
        fun `Submitting with no option selected returns an error`() {
            val hasGasSupplyPage = navigator.skipToPropertyRegistrationHasGasSupplyPage()
            hasGasSupplyPage.form.submitPrimaryButton()
            assertThat(
                hasGasSupplyPage.form.getErrorMessage(),
            ).containsText("Select whether you have a gas supply or any gas appliances")
        }

        @Test
        fun `Submitting No navigates to the check you gas answers step`(page: Page) {
            val hasGasSupplyPage = navigator.skipToPropertyRegistrationHasGasSupplyPage()
            hasGasSupplyPage.submitHasNoGasSupply()
            assertPageIs(page, CheckGasSafetyAnswersFormPagePropertyRegistration::class)
        }

        @Test
        fun `Submitting Provide this later navigates to the provide gas cert later page`(page: Page) {
            val hasGasSupplyPage = navigator.skipToPropertyRegistrationHasGasSupplyPage()
            hasGasSupplyPage.submitProvideThisLater()
            assertPageIs(page, ProvideGasCertLaterFormPagePropertyRegistration::class)
        }
    }

    @Nested
    inner class HasGasSafetyCertStep {
        @Test
        fun `Submitting with the Continue button with no option selected returns an error`() {
            val hasGasSafetyCertPage = navigator.skipToPropertyRegistrationHasGasCertPage()
            hasGasSafetyCertPage.form.submit()
            assertThat(
                hasGasSafetyCertPage.form.getErrorMessage(),
            ).containsText("Select whether you have a gas safety certificate")
        }
    }

    @Nested
    inner class ProvideGasCertLaterStepTests {
        @Test
        fun `Occupied property shows the provide later content`(page: Page) {
            val provideLaterPage = navigateToProvideLaterPage(page, isOccupied = true)

            assertThat(provideLaterPage.heading).hasText("Provide these details later")
            assertThat(provideLaterPage.insetText).hasText(
                "To keep the property registered, we need to know about its gas safety within 28 days.",
            )

            provideLaterPage.form.submit()
            assertPageIs(page, CheckGasSafetyAnswersFormPagePropertyRegistration::class)
        }

        @Test
        fun `Unoccupied property shows the provide later content`(page: Page) {
            val provideLaterPage = navigateToProvideLaterPage(page, isOccupied = false)

            assertThat(provideLaterPage.heading).hasText("Provide these details later")
            assertThat(provideLaterPage.paragraphs.first()).hasText(
                "If your property has a gas supply or any gas appliances, you must get a gas safety certificate before a tenant moves in.",
            )
            assertThat(provideLaterPage.gasSafetyLink).hasAttribute("href", LANDLORD_GAS_SAFETY_URL)

            provideLaterPage.form.submit()
            assertPageIs(page, CheckGasSafetyAnswersFormPagePropertyRegistration::class)
        }

        private fun navigateToProvideLaterPage(
            page: Page,
            isOccupied: Boolean,
        ): ProvideGasCertLaterFormPagePropertyRegistration {
            val gasSupplyPage = navigator.skipToPropertyRegistrationHasGasSupplyPage(propertyIsOccupied = isOccupied)
            gasSupplyPage.submitProvideThisLater()
            return assertPageIs(page, ProvideGasCertLaterFormPagePropertyRegistration::class)
        }
    }

    @Nested
    inner class GasSafetyIssueDateStepTests {
        @Test
        fun `Issue date page displays heading`() {
            val issueDatePage = navigator.skipToPropertyRegistrationGasCertIssueDatePage()

            assertThat(issueDatePage.heading).containsText("When was this certificate issued?")
        }

        @ParameterizedTest(name = "{0}")
        @Suppress("ktlint:standard:max-line-length")
        @MethodSource(
            "uk.gov.communities.prsdb.webapp.testHelpers.parameterProviders.TodayOrPastDateValidationTestParameterProvider#provideInvalidDateStrings",
        )
        fun `Submitting returns a corresponding error when`(
            dayMonthYear: Triple<String, String, String>,
            expectedErrorMessage: String,
        ) {
            val (day, month, year) = dayMonthYear
            val gasSafetyIssueDatePage = navigator.skipToPropertyRegistrationGasCertIssueDatePage()
            gasSafetyIssueDatePage.submitDate(day, month, year)
            assertThat(gasSafetyIssueDatePage.form.getErrorMessage()).containsText(expectedErrorMessage)
        }
    }

    // TODO PDJB-2537: Remove these tests when the PRESIGNED_POST_UPLOADS flag is removed
    @Nested
    inner class StreamedUploadGasCertStepTests {
        @BeforeEach
        fun disablePresignedPostUploads() {
            featureFlagManager.disableFeature(PRESIGNED_POST_UPLOADS)
        }

        @Test
        fun `Submitting a multipart body that ends inside the CSRF part headers returns a 400 error`() {
            val uploadPage = navigator.skipToPropertyRegistrationUploadGasCertPage()
            val truncatedCsrfPartHeaders = "--$BOUNDARY\r\nContent-Disposition: form-data; name=\"_csrf\""

            val response = uploadPage.submitRawMultipartBody(BOUNDARY, truncatedCsrfPartHeaders)

            assertEquals(400, response.status())
        }

        @Test
        fun `Submitting a multipart body that ends inside the CSRF part returns a 400 error`() {
            val uploadPage = navigator.skipToPropertyRegistrationUploadGasCertPage()

            val response = uploadPage.submitRawMultipartBody(BOUNDARY, csrfPart(uploadPage.form.csrfToken))

            assertEquals(400, response.status())
        }

        @Test
        fun `Submitting a multipart body that ends inside the file part returns a 400 error`() {
            val uploadPage = navigator.skipToPropertyRegistrationUploadGasCertPage()

            val response =
                uploadPage.submitRawMultipartBody(
                    BOUNDARY,
                    csrfPart(uploadPage.form.csrfToken) + filePart("cert.pdf", "partial file content"),
                )

            assertEquals(400, response.status())
        }

        @Test
        fun `Submitting a multipart body with a CSRF part over 1024 characters returns a 400 error`() {
            val uploadPage = navigator.skipToPropertyRegistrationUploadGasCertPage()

            val response =
                uploadPage.submitRawMultipartBody(
                    BOUNDARY,
                    csrfPart("a".repeat(1025)) + filePart("cert.pdf", "file content\r\n") + "--$BOUNDARY--\r\n",
                )

            assertEquals(400, response.status())
        }

        @Test
        fun `Uploading a file with a name over 255 characters returns a 400 error`() {
            val uploadPage = navigator.skipToPropertyRegistrationUploadGasCertPage()
            val fileName = "a".repeat(252) + ".pdf"

            val response =
                uploadPage.submitRawMultipartBody(
                    BOUNDARY,
                    csrfPart(uploadPage.form.csrfToken) + filePart(fileName, "file content\r\n") + "--$BOUNDARY--\r\n",
                )

            assertEquals(400, response.status())
        }

        @Test
        fun `Uploading a file with a name too long for the multipart part headers returns a 400 error`() {
            val uploadPage = navigator.skipToPropertyRegistrationUploadGasCertPage()
            val fileName = "a".repeat(3000) + ".pdf"

            val response =
                uploadPage.submitRawMultipartBody(
                    BOUNDARY,
                    csrfPart(uploadPage.form.csrfToken) + filePart(fileName, "file content\r\n") + "--$BOUNDARY--\r\n",
                )

            assertEquals(400, response.status())
        }

        @Test
        fun `Uploading a file with a name containing a NUL character returns a 400 error`() {
            val uploadPage = navigator.skipToPropertyRegistrationUploadGasCertPage()
            val fileName = "cert\u0000.pdf"

            val response =
                uploadPage.submitRawMultipartBody(
                    BOUNDARY,
                    csrfPart(uploadPage.form.csrfToken) + filePart(fileName, "file content\r\n") + "--$BOUNDARY--\r\n",
                )

            assertEquals(400, response.status())
        }

        @Test
        fun `Uploading a file with a name of exactly 255 characters succeeds`(page: Page) {
            val uploadPage = navigator.skipToPropertyRegistrationUploadGasCertPage()
            val fileName = "a".repeat(251) + ".pdf"

            val response =
                uploadPage.submitRawMultipartBody(
                    BOUNDARY,
                    csrfPart(uploadPage.form.csrfToken) + filePart(fileName, "file content\r\n") + "--$BOUNDARY--\r\n",
                )

            assertEquals(200, response.status())
            page.navigate(response.url())
            assertPageIs(page, CheckGasCertUploadsFormPagePropertyRegistration::class)
        }

        private fun csrfPart(csrfToken: String) = "--$BOUNDARY\r\nContent-Disposition: form-data; name=\"_csrf\"\r\n\r\n$csrfToken\r\n"

        private fun filePart(
            fileName: String,
            content: String,
        ) = "--$BOUNDARY\r\n" +
            "Content-Disposition: form-data; name=\"certificate\"; filename=\"$fileName\"\r\n" +
            "Content-Type: application/pdf\r\n\r\n" +
            content
    }

    @Nested
    inner class UploadGasCertStepTests {
        // TODO PDJB-2537: Remove this setup when the PRESIGNED_POST_UPLOADS flag is removed
        @BeforeEach
        fun enablePresignedPostUploads() {
            featureFlagManager.enableFeature(PRESIGNED_POST_UPLOADS)
        }

        @Test
        fun `the upload form posts to the quarantine bucket without a CSRF field`(browser: Browser) {
            withJavaScriptDisabled(browser) { page, navigator ->
                navigator.skipToPropertyRegistrationUploadGasCertPage()
                val uploadForm = page.locator("form[enctype='multipart/form-data']")

                assertThat(uploadForm).hasAttribute("action", Pattern.compile(".*/local/s3/prsdb-quarantine-integration$"))
                assertThat(uploadForm).hasId("upload-form")
                assertThat(uploadForm.locator("input[name='_csrf']")).hasCount(0)
                assertThat(page.locator("input[name='_csrf']:not(form input)")).hasCount(1)
                assertThat(uploadForm.locator("input[type='file']")).hasAttribute("name", "file")
            }
        }

        @Test
        fun `with JavaScript disabled, uploading a valid file navigates to the check uploads page`(browser: Browser) {
            withJavaScriptDisabled(browser) { page, navigator ->
                val uploadPage = navigator.skipToPropertyRegistrationUploadGasCertPage()

                uploadPage.uploadGasCertificate(certificatePath("validFile.png"))

                val checkUploadsPage = assertPageIs(page, CheckGasCertUploadsFormPagePropertyRegistration::class)
                assertThat(checkUploadsPage.table.getCell(0, 0)).containsText("validFile.png")
            }
        }

        @Test
        fun `with JavaScript disabled, uploading a file with a name of exactly 255 characters navigates to the check uploads page`(
            browser: Browser,
        ) {
            withJavaScriptDisabled(browser) { page, navigator ->
                val uploadPage = navigator.skipToPropertyRegistrationUploadGasCertPage()
                val fileName = "a".repeat(251) + ".png"
                val fileContent = Files.readAllBytes(certificatePath("validFile.png"))

                page.setInputFiles("input[type=\"file\"]", FilePayload(fileName, "image/png", fileContent))
                uploadPage.form.submit()

                val checkUploadsPage = assertPageIs(page, CheckGasCertUploadsFormPagePropertyRegistration::class)
                assertThat(checkUploadsPage.table.getCell(0, 0)).containsText(fileName)
            }
        }

        @Test
        fun `with JavaScript disabled, uploading a file of the wrong type shows an error`(browser: Browser) {
            withJavaScriptDisabled(browser) { _, navigator ->
                val uploadPage = navigator.skipToPropertyRegistrationUploadGasCertPage()

                uploadPage.uploadGasCertificate(certificatePath("invalidFileType.bmp"))

                assertThat(uploadPage.form.getErrorMessage()).containsText("The selected file must be a PDF, JPEG or PNG")
            }
        }

        @Test
        fun `with JavaScript disabled, submitting without a file shows an error`(browser: Browser) {
            withJavaScriptDisabled(browser) { _, navigator ->
                val uploadPage = navigator.skipToPropertyRegistrationUploadGasCertPage()

                uploadPage.form.submit()

                assertThat(uploadPage.form.getErrorMessage()).containsText("Select a gas safety certificate")
            }
        }

        @Test
        fun `with JavaScript enabled, uploading a file over 15MB shows an error without uploading it`(page: Page) {
            val uploadPage = navigator.skipToPropertyRegistrationUploadGasCertPage()
            val tooBigFile = ByteArray(UploadCertificateFormModel.maxContentLength.toInt() + 1)

            page.setInputFiles("input[type=\"file\"]", FilePayload("tooBig.pdf", "application/pdf", tooBigFile))
            uploadPage.form.submit()

            assertThat(uploadPage.form.getErrorMessage()).containsText("The selected file must be smaller than 15MB")
            assertFalse(page.url().contains("key="))
        }

        @Test
        fun `with JavaScript enabled, uploading a valid file navigates to the check uploads page`(page: Page) {
            val uploadPage = navigator.skipToPropertyRegistrationUploadGasCertPage()

            uploadPage.uploadGasCertificate(certificatePath("validFile.png"))

            val checkUploadsPage = assertPageIs(page, CheckGasCertUploadsFormPagePropertyRegistration::class)
            assertThat(checkUploadsPage.table.getCell(0, 0)).containsText("validFile.png")
        }

        private fun certificatePath(fileName: String) = Path.of("src/test/resources/data/certificates/$fileName")
    }

    @Nested
    inner class CheckGasCertUploadsStep {
        @Test
        fun `The actions column header text is visually hidden but the header cell is not`(page: Page) {
            val checkUploadsPage = navigateToCheckUploadsPage(page)

            assertThat(checkUploadsPage.table.actionsHeaderVisuallyHiddenText).hasText("Actions")
            assertThat(checkUploadsPage.table.actionsHeader).not().hasClass(Pattern.compile("govuk-visually-hidden"))
        }

        @Test
        fun `The remove link includes the file name as visually hidden text`(page: Page) {
            val checkUploadsPage = navigateToCheckUploadsPage(page)

            assertThat(checkUploadsPage.table.getClickableCell(0, 2).link).hasText("Remove gas-safety-cert.pdf")
            assertThat(checkUploadsPage.table.getVisuallyHiddenText(0, 2)).hasText("gas-safety-cert.pdf")
        }

        private fun navigateToCheckUploadsPage(page: Page): CheckGasCertUploadsFormPagePropertyRegistration {
            val cyaPage =
                navigator.skipToPropertyRegistrationCheckGasSafetyAnswersPage(
                    PropertyStateSessionBuilder.beforePropertyRegistrationCheckGasSafetyAnswersUploadedCert(),
                )
            cyaPage.certSummaryList.yourCertificateRow.clickFirstActionLinkAndWait()
            return assertPageIs(page, CheckGasCertUploadsFormPagePropertyRegistration::class)
        }
    }

    @Nested
    inner class CheckGasSafetyAnswersStep {
        @Test
        fun `Uploaded cert - issue date change link includes the row heading as visually hidden text`() {
            val cyaPage =
                navigator.skipToPropertyRegistrationCheckGasSafetyAnswersPage(
                    PropertyStateSessionBuilder.beforePropertyRegistrationCheckGasSafetyAnswersUploadedCert(),
                )

            assertThat(cyaPage.certSummaryList.issueDateRow.actions.firstActionLink).hasText("Change Issue date")
            assertThat(cyaPage.certSummaryList.issueDateRow.actions.firstActionLinkVisuallyHiddenText).hasText("Issue date")
        }

        @Test
        fun `Uploaded cert - issue date change link is not wrapped in an actions list`() {
            val cyaPage =
                navigator.skipToPropertyRegistrationCheckGasSafetyAnswersPage(
                    PropertyStateSessionBuilder.beforePropertyRegistrationCheckGasSafetyAnswersUploadedCert(),
                )

            assertThat(cyaPage.certSummaryList.issueDateRow.actions.firstActionLink).isVisible()
            assertThat(cyaPage.certSummaryList.issueDateRow.actions.actionsList).hasCount(0)
        }

        @Test
        fun `No gas supply - gas supply change link navigates to has gas supply page`(page: Page) {
            val cyaPage =
                navigator.skipToPropertyRegistrationCheckGasSafetyAnswersPage(
                    PropertyStateSessionBuilder.beforePropertyRegistrationCheckGasSafetyAnswersNoGasSupply(),
                )
            cyaPage.gasSupplySummaryList.gasSupplyRow.clickFirstActionLinkAndWait()
            assertPageIs(page, HasGasSupplyFormPagePropertyRegistration::class)
        }

        @Test
        fun `Uploaded cert - gas supply change link navigates to has gas supply page`(page: Page) {
            val cyaPage =
                navigator.skipToPropertyRegistrationCheckGasSafetyAnswersPage(
                    PropertyStateSessionBuilder.beforePropertyRegistrationCheckGasSafetyAnswersUploadedCert(),
                )
            cyaPage.gasSupplySummaryList.gasSupplyRow.clickFirstActionLinkAndWait()
            assertPageIs(page, HasGasSupplyFormPagePropertyRegistration::class)
        }

        @Test
        fun `Uploaded cert - valid gas cert change link navigates to has gas cert page`(page: Page) {
            val cyaPage =
                navigator.skipToPropertyRegistrationCheckGasSafetyAnswersPage(
                    PropertyStateSessionBuilder.beforePropertyRegistrationCheckGasSafetyAnswersUploadedCert(),
                )
            cyaPage.certSummaryList.validGasCertRow.clickFirstActionLinkAndWait()
            assertPageIs(page, HasGasCertFormPagePropertyRegistration::class)
        }

        @Test
        fun `Uploaded cert - issue date change link navigates to issue date page`(page: Page) {
            val cyaPage =
                navigator.skipToPropertyRegistrationCheckGasSafetyAnswersPage(
                    PropertyStateSessionBuilder.beforePropertyRegistrationCheckGasSafetyAnswersUploadedCert(),
                )
            cyaPage.certSummaryList.issueDateRow.clickFirstActionLinkAndWait()
            assertPageIs(page, GasCertIssueDateFormPagePropertyRegistration::class)
        }

        @Test
        fun `Uploaded cert - certificate change link navigates to check uploads page`(page: Page) {
            val cyaPage =
                navigator.skipToPropertyRegistrationCheckGasSafetyAnswersPage(
                    PropertyStateSessionBuilder.beforePropertyRegistrationCheckGasSafetyAnswersUploadedCert(),
                )
            cyaPage.certSummaryList.yourCertificateRow.clickFirstActionLinkAndWait()
            assertPageIs(page, CheckGasCertUploadsFormPagePropertyRegistration::class)
        }

        @Test
        fun `No cert - gas cert change link navigates to has gas cert page`(page: Page) {
            val cyaPage =
                navigator.skipToPropertyRegistrationCheckGasSafetyAnswersPage(
                    PropertyStateSessionBuilder.beforePropertyRegistrationCheckGasSafetyAnswersNoCert(),
                )
            cyaPage.gasSupplySummaryList.gasCertRow.clickFirstActionLinkAndWait()
            assertPageIs(page, HasGasCertFormPagePropertyRegistration::class)
        }

        @Nested
        inner class ProvideLater {
            @Test
            fun `A single provide this later row is shown against the gas supply question`() {
                val cyaPage =
                    navigator.skipToPropertyRegistrationCheckGasSafetyAnswersPage(
                        PropertyStateSessionBuilder.beforePropertyRegistrationCheckGasSafetyAnswersProvideLater(),
                    )
                assertThat(cyaPage.gasSupplySummaryList.gasSupplyRow.value).containsText("Provide this later")
                assertThat(cyaPage.gasSupplySummaryList.gasCertRow.value).hasCount(0)
            }

            @Test
            fun `The gas supply change link navigates to has gas supply page`(page: Page) {
                val cyaPage =
                    navigator.skipToPropertyRegistrationCheckGasSafetyAnswersPage(
                        PropertyStateSessionBuilder.beforePropertyRegistrationCheckGasSafetyAnswersProvideLater(),
                    )
                cyaPage.gasSupplySummaryList.gasSupplyRow.clickFirstActionLinkAndWait()
                assertPageIs(page, HasGasSupplyFormPagePropertyRegistration::class)
            }
        }

        @Test
        fun `Cert expired - gas cert change link navigates to has gas cert page`(page: Page) {
            val cyaPage =
                navigator.skipToPropertyRegistrationCheckGasSafetyAnswersPage(
                    PropertyStateSessionBuilder.beforePropertyRegistrationCheckGasSafetyAnswersCertExpired(),
                )
            cyaPage.gasSupplySummaryList.gasCertRow.clickFirstActionLinkAndWait()
            assertPageIs(page, HasGasCertFormPagePropertyRegistration::class)
        }
    }

    companion object {
        private const val BOUNDARY = "boundary"
    }
}
