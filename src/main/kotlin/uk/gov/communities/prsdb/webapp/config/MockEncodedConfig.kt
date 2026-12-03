package uk.gov.communities.prsdb.webapp.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Profile
import org.springframework.web.client.RestClient
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebConfiguration

@PrsdbWebConfiguration
@Profile("local")
class MockEncodedConfig {
    // Lets the mock PayNow page authorise payments with GOV.UK Pay as Encoded does: the one-time token is the only
    // credential, so no bearer token is sent
    @Bean(GOV_UK_PAY_CLIENT)
    fun mockEncodedGovUkPayRestClient(
        @Value("\${gov-uk-pay.base-url}") baseUrl: String,
    ): RestClient = RestClient.builder().baseUrl(baseUrl).build()

    companion object {
        const val GOV_UK_PAY_CLIENT = "mock-encoded-gov-uk-pay-client"
    }
}
