package uk.gov.communities.prsdb.webapp.services

import jakarta.servlet.ServletRequest
import org.springframework.web.context.annotation.RequestScope
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService

@PrsdbWebService
@RequestScope
class UploadedObjectKeyParameterService(
    request: ServletRequest,
) : UrlParameterService<String>(request) {
    override fun getParameterOrNull(): String? = getParameterOrNull(PARAMETER_NAME)

    override fun createParameterPair(value: String): Pair<String, String> = PARAMETER_NAME to value

    companion object {
        // S3 adds the uploaded object's key to the success redirect under this name
        const val PARAMETER_NAME = "key"
    }
}
