package uk.gov.communities.prsdb.webapp.exceptions

import org.springframework.http.HttpStatusCode
import uk.gov.communities.prsdb.webapp.models.dataModels.encoded.EncodedErrorResponse

class EncodedException : PrsdbWebException {
    val httpStatus: HttpStatusCode?

    constructor(httpStatus: HttpStatusCode, errorResponse: EncodedErrorResponse?, cause: Throwable) :
        super(httpErrorMessage(httpStatus, errorResponse), cause) {
        this.httpStatus = httpStatus
    }

    constructor(message: String) : super(message) {
        httpStatus = null
    }

    constructor(message: String, cause: Throwable) : super(message, cause) {
        httpStatus = null
    }

    companion object {
        private fun httpErrorMessage(
            httpStatus: HttpStatusCode,
            errorResponse: EncodedErrorResponse?,
        ): String {
            val message = "Encoded request failed with HTTP status ${httpStatus.value()}"
            val errorDetails =
                listOfNotNull(errorResponse?.error, errorResponse?.message, errorResponse?.additionalInfo?.ifEmpty { null })
                    .joinToString(" - ")
            return if (errorDetails.isEmpty()) message else "$message: $errorDetails"
        }
    }
}
