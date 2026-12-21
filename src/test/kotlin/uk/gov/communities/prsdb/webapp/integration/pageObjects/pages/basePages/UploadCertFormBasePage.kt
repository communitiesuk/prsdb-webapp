package uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages

import com.microsoft.playwright.APIResponse
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.RequestOptions
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.FormWithSectionHeader
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.Heading
import java.nio.file.Path

open class UploadCertFormBasePage(
    page: Page,
    urlSegment: String,
) : BasePage(page, urlSegment) {
    val heading = Heading(page.locator("h1"))
    val form = FormWithSectionHeader(page)

    fun uploadGasCertificate(filePath: Path) {
        page.setInputFiles("input[type=\"file\"]", filePath)
        form.submit()
    }

    // TODO PDJB-2537: Remove this when the PRESIGNED_POST_UPLOADS flag is removed
    fun submitRawMultipartBody(
        boundary: String,
        body: String,
    ): APIResponse =
        page.request().post(
            page.url(),
            RequestOptions
                .create()
                .setHeader("Content-Type", "multipart/form-data; boundary=$boundary")
                .setData(body.toByteArray()),
        )
}
