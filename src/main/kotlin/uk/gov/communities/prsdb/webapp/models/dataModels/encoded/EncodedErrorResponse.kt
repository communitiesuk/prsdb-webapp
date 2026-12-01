package uk.gov.communities.prsdb.webapp.models.dataModels.encoded

import com.fasterxml.jackson.annotation.JsonIgnoreProperties

@JsonIgnoreProperties(ignoreUnknown = true)
data class EncodedErrorResponse(
    val error: String? = null,
    val message: String? = null,
    val additionalInfo: Map<String, Any?>? = null,
)
