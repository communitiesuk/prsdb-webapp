package uk.gov.communities.prsdb.webapp.services

import org.slf4j.LoggerFactory
import software.amazon.awssdk.core.exception.SdkException
import tools.jackson.databind.ObjectMapper
import tools.jackson.databind.node.ObjectNode
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.clients.CloudWatchMetricsClient
import uk.gov.communities.prsdb.webapp.models.viewModels.SystemHealthWidgetViewModel
import java.security.MessageDigest
import java.time.Duration
import java.util.concurrent.Executors

@PrsdbWebService
class SystemHealthService(
    private val client: CloudWatchMetricsClient,
    private val mapper: ObjectMapper,
    private val imageCache: SystemHealthImageCache,
) {
    private val logger = LoggerFactory.getLogger(javaClass)
    private val apiCallTimeout = Duration.ofSeconds(10)

    fun getDashboardWidgets(hours: Int): List<SystemHealthWidgetViewModel> {
        val dashboard = client.getDashboard("SystemHealthOverview", apiCallTimeout)
        val widgets = mapper.readTree(dashboard).path("widgets").filter { it.path("type").asString() == "metric" }
        return Executors.newVirtualThreadPerTaskExecutor().use { executor ->
            widgets
                .map { executor.submit<SystemHealthWidgetViewModel> { getOrCreateWidget(it.path("properties") as ObjectNode, hours) } }
                .map { it.get() }
        }
    }

    fun getCachedWidgetImage(id: String): ByteArray? = imageCache.get(id)?.png

    private fun widgetId(
        properties: ObjectNode,
        hours: Int,
    ): String {
        val key = "$hours:$properties"
        return MessageDigest.getInstance("SHA-256").digest(key.toByteArray()).toHexString()
    }

    private fun getOrCreateWidget(
        properties: ObjectNode,
        hours: Int,
    ): SystemHealthWidgetViewModel {
        val id = widgetId(properties, hours)
        val title = properties.path("title").asString()
        val cached = imageCache.get(id)
        if (cached != null && !cached.stale) {
            return SystemHealthWidgetViewModel(id, title, cached.fetchedAt, stale = false)
        }

        return try {
            val json = properties.put("start", "-PT${hours}H").toString()
            val png = client.getMetricWidgetImage(json, properties.path("region").asString(), apiCallTimeout)
            val fetchedAt = imageCache.put(id, png)
            SystemHealthWidgetViewModel(id, title, fetchedAt, stale = false)
        } catch (exception: SdkException) {
            logger.warn("Unable to render CloudWatch widget {}", title, exception)
            SystemHealthWidgetViewModel(id, title, cached?.fetchedAt, stale = cached != null)
        }
    }
}
