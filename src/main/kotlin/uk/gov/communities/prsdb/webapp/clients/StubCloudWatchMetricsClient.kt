package uk.gov.communities.prsdb.webapp.clients

import org.springframework.context.annotation.Profile
import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.cloudwatch.model.Dimension
import software.amazon.awssdk.services.cloudwatch.model.Statistic
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.models.dataModels.ReportingPeriod
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.time.Duration
import javax.imageio.ImageIO

@Profile("local")
@PrsdbWebService
class StubCloudWatchMetricsClient : CloudWatchMetricsClient {
    override fun getDashboard(
        dashboardName: String,
        timeout: Duration,
    ): String =
        (1..16).joinToString(prefix = """{"widgets":[""", postfix = "]}") {
            """{"type":"metric","properties":{"title":"Local metric $it","region":"eu-west-2"}}"""
        }

    override fun getMetricWidgetImage(
        widget: String,
        region: String,
        timeout: Duration,
    ): ByteArray {
        val image = BufferedImage(600, 300, BufferedImage.TYPE_INT_RGB)
        val graphics = image.createGraphics()
        graphics.drawString("Local CloudWatch preview", 20, 30)
        graphics.drawPolyline(intArrayOf(20, 140, 280, 380, 580), intArrayOf(180, 140, 200, 80, 120), 5)
        graphics.dispose()
        return ByteArrayOutputStream().apply { ImageIO.write(image, "png", this) }.toByteArray()
    }

    override fun getMetricStatistic(
        namespace: String,
        metricName: String,
        dimensions: List<Dimension>,
        statistic: Statistic,
        period: ReportingPeriod,
        region: Region?,
    ): Double =
        when {
            namespace.contains("ElastiCache", ignoreCase = true) -> STUB_ELASTICACHE_ECPU_CONSUMPTION
            namespace.contains("CloudFront", ignoreCase = true) && metricName.startsWith("4xx") -> STUB_CLIENT_ERROR_RATE
            namespace.contains("CloudFront", ignoreCase = true) -> STUB_SERVER_ERROR_RATE
            metricName.contains("Cpu", ignoreCase = true) -> STUB_PEAK_CPU_UTILISATION
            statistic == Statistic.MAXIMUM -> STUB_PEAK_MEMORY_UTILISATION
            statistic == Statistic.AVERAGE -> STUB_AVERAGE_MEMORY_UTILISATION
            else -> 0.0
        }

    companion object {
        private const val STUB_PEAK_MEMORY_UTILISATION = 73.4
        private const val STUB_AVERAGE_MEMORY_UTILISATION = 41.2
        private const val STUB_PEAK_CPU_UTILISATION = 62.5
        private const val STUB_ELASTICACHE_ECPU_CONSUMPTION = 18.9
        private const val STUB_CLIENT_ERROR_RATE = 0.82
        private const val STUB_SERVER_ERROR_RATE = 0.05
    }
}
