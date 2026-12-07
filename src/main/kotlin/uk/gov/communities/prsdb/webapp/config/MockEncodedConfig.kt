package uk.gov.communities.prsdb.webapp.config

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Profile
import org.springframework.web.client.RestClient
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebConfiguration

@PrsdbWebConfiguration
@Profile("local")
class MockEncodedConfig {
    // Lets the mock PayNow page authorise payments as Encoded does, by POSTing card details and
    // the one-time token to GOV.UK Pay's /v1/auth.
    // Locally, gov-uk-pay.base-url points at the mock GOV.UK Pay in this app.
    @Bean(GOV_UK_PAY_CLIENT)
    fun mockEncodedGovUkPayRestClient(
        @Value("\${gov-uk-pay.base-url}") baseUrl: String,
    ): RestClient = RestClient.builder().baseUrl(baseUrl).build()

    companion object {
        const val GOV_UK_PAY_CLIENT = "mock-encoded-gov-uk-pay-client"
    }
}
