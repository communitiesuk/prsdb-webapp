package uk.gov.communities.prsdb.webapp.clients

import software.amazon.awssdk.regions.Region
import software.amazon.awssdk.services.cloudwatch.model.Dimension
import software.amazon.awssdk.services.cloudwatch.model.Statistic
import uk.gov.communities.prsdb.webapp.models.dataModels.ReportingPeriod
import java.time.Duration

interface CloudWatchMetricsClient {
    fun getDashboard(
        dashboardName: String,
        timeout: Duration,
    ): String

    fun getMetricWidgetImage(
        widget: String,
        region: String,
        timeout: Duration,
    ): ByteArray

    fun getMetricStatistic(
        namespace: String,
        metricName: String,
        dimensions: List<Dimension>,
        statistic: Statistic,
        period: ReportingPeriod,
        region: Region? = null,
    ): Double?
}
