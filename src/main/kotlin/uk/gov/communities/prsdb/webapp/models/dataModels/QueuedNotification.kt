package uk.gov.communities.prsdb.webapp.models.dataModels

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
sealed interface QueuedNotification {
    fun toJson(): String = Json.encodeToString<QueuedNotification>(this)
}
