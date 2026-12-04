package uk.gov.communities.prsdb.webapp.config

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertTimeoutPreemptively
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Profile
import org.springframework.core.NestedExceptionUtils
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.oauth2.client.OAuth2AuthorizeRequest
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager
import org.springframework.security.oauth2.client.registration.ClientRegistration
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository
import org.springframework.security.oauth2.client.web.HttpSessionOAuth2AuthorizedClientRepository
import org.springframework.security.oauth2.client.web.OAuth2AuthorizedClientRepository
import org.springframework.security.oauth2.core.AuthorizationGrantType
import org.springframework.security.oauth2.core.OAuth2AuthorizationException
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import java.net.ServerSocket
import java.net.http.HttpTimeoutException
import java.time.Duration

@SpringBootTest(
    classes = [EpcSecurityContextTests.SecurityTestConfig::class, ExternalHttpClientConfig::class, EpcRegisterConfig::class],
    properties = [
        "epc.base-url=http://localhost",
        "external-http-client.connect-timeout=1s",
        "external-http-client.read-timeout=100ms",
    ],
)
@ActiveProfiles("epc-security-test")
class EpcSecurityContextTests {
    @Autowired
    lateinit var manager: OAuth2AuthorizedClientManager

    @Test
    fun `spring authorized client manager uses the configured timeout for EPC token requests`() {
        val request =
            OAuth2AuthorizeRequest
                .withClientRegistrationId("epc-register")
                .principal("epc-register")
                .attribute(HttpServletRequest::class.java.name, MockHttpServletRequest())
                .attribute(HttpServletResponse::class.java.name, MockHttpServletResponse())
                .build()

        val exception =
            assertTimeoutPreemptively(Duration.ofSeconds(5)) {
                assertThrows(OAuth2AuthorizationException::class.java) { manager.authorize(request) }
            }

        assertInstanceOf(HttpTimeoutException::class.java, NestedExceptionUtils.getMostSpecificCause(exception))
    }

    @TestConfiguration(proxyBeanMethods = false)
    @Profile("epc-security-test")
    @EnableWebSecurity
    class SecurityTestConfig {
        @Bean
        fun clientRegistrationRepository(
            @Value("\${test.epc-token-uri}") tokenUri: String,
        ): ClientRegistrationRepository =
            InMemoryClientRegistrationRepository(
                ClientRegistration
                    .withRegistrationId("epc-register")
                    .clientId("client-id")
                    .clientSecret("client-secret")
                    .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
                    .tokenUri(tokenUri)
                    .build(),
            )

        @Bean
        fun authorizedClientRepository(): OAuth2AuthorizedClientRepository = HttpSessionOAuth2AuthorizedClientRepository()
    }

    companion object {
        private val unresponsiveServer = ServerSocket(0)

        @JvmStatic
        @DynamicPropertySource
        fun tokenEndpoint(registry: DynamicPropertyRegistry) {
            registry.add("test.epc-token-uri") { "http://127.0.0.1:${unresponsiveServer.localPort}/token" }
        }

        @JvmStatic
        @AfterAll
        fun closeServer() {
            unresponsiveServer.close()
        }
    }
}
