package uk.gov.communities.prsdb.webapp.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import uk.gov.communities.prsdb.webapp.annotations.taskAnnotations.PrsdbTaskConfiguration
import uk.gov.communities.prsdb.webapp.clients.OsDownloadsClient

@PrsdbTaskConfiguration
class OsDownloadsConfig(
    private val externalHttpClientConfig: ExternalHttpClientConfig,
) {
    @Value("\${os.downloads.base-url}")
    lateinit var baseURL: String

    @Value("\${os.api-key}")
    lateinit var apiKey: String

    @Bean
    fun osDownloadsClient() =
        OsDownloadsClient(
            externalHttpClientConfig.createHttpClient(),
            baseURL,
            apiKey,
            externalHttpClientConfig.connectTimeout,
            externalHttpClientConfig.readTimeout,
        )
}
