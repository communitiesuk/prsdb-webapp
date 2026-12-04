package uk.gov.communities.prsdb.webapp.config

import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.JWSHeader
import com.nimbusds.jose.crypto.ECDSASigner
import com.nimbusds.jose.crypto.RSASSASigner
import com.nimbusds.jose.jwk.Curve
import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.gen.ECKeyGenerator
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator
import com.nimbusds.jwt.JWTClaimsSet
import com.nimbusds.jwt.SignedJWT
import com.sun.net.httpserver.HttpServer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertTimeoutPreemptively
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import org.springframework.core.NestedExceptionUtils
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest
import org.springframework.security.oauth2.client.registration.ClientRegistration
import org.springframework.security.oauth2.core.AuthorizationGrantType
import org.springframework.security.oauth2.core.ClientAuthenticationMethod
import org.springframework.security.oauth2.core.OAuth2AuthenticationException
import org.springframework.security.oauth2.core.OAuth2AuthorizationException
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationExchange
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationResponse
import org.springframework.security.oauth2.jwt.JwtException
import org.springframework.security.oauth2.jwt.JwtValidationException
import org.springframework.web.client.ResourceAccessException
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.http.HttpTimeoutException
import java.time.Duration
import java.time.Instant
import java.util.Date

class OneLoginConfigTests {
    @Test
    fun `oneloginAuthorizationCodeTokenResponseClient stops waiting for a token after the read timeout`() {
        // Arrange
        ServerSocket(0).use { unresponsiveServer ->
            val tokenResponseClient = createConfig().oneloginAuthorizationCodeTokenResponseClient()
            val grantRequest = authorizationCodeGrantRequest("http://127.0.0.1:${unresponsiveServer.localPort}/token")

            // Act
            val exception =
                assertTimeoutPreemptively(Duration.ofSeconds(5)) {
                    assertThrows(OAuth2AuthorizationException::class.java) {
                        tokenResponseClient.getTokenResponse(grantRequest)
                    }
                }

            // Assert
            assertInstanceOf(HttpTimeoutException::class.java, NestedExceptionUtils.getMostSpecificCause(exception))
        }
    }

    @Test
    fun `oneLoginIdTokenDecoderFactory stops waiting for the DID document after the read timeout`() {
        // Arrange
        ServerSocket(0).use { unresponsiveServer ->
            val decoderFactory =
                createConfig()
                    .apply { didUri = "http://127.0.0.1:${unresponsiveServer.localPort}/.well-known/did.json" }
                    .oneLoginIdTokenDecoderFactory()

            // Act
            val exception =
                assertTimeoutPreemptively(Duration.ofSeconds(5)) {
                    assertThrows(ResourceAccessException::class.java) {
                        decoderFactory.createDecoder(Unit)
                    }
                }

            // Assert
            assertInstanceOf(HttpTimeoutException::class.java, exception.cause)
        }
    }

    @Test
    fun `idTokenDecoderFactory stops waiting for the JWK set after the read timeout`() {
        // Arrange
        ServerSocket(0).use { unresponsiveServer ->
            val clientRegistration =
                ClientRegistration
                    .withRegistrationId("one-login")
                    .clientId("client-id")
                    .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                    .redirectUri("http://localhost/login/oauth2/code/one-login")
                    .authorizationUri("http://localhost/authorize")
                    .tokenUri("http://localhost/token")
                    .jwkSetUri("http://127.0.0.1:${unresponsiveServer.localPort}/.well-known/jwks.json")
                    .build()
            val decoder = createConfig().idTokenDecoderFactory().createDecoder(clientRegistration)
            val idToken =
                SignedJWT(JWSHeader.Builder(JWSAlgorithm.ES256).keyID("key-id").build(), JWTClaimsSet.Builder().build())
                    .apply { sign(ECDSASigner(ECKeyGenerator(Curve.P_256).generate())) }
                    .serialize()

            // Act
            val exception =
                assertTimeoutPreemptively(Duration.ofSeconds(5)) {
                    assertThrows(JwtException::class.java) { decoder.decode(idToken) }
                }

            // Assert
            assertInstanceOf(HttpTimeoutException::class.java, NestedExceptionUtils.getMostSpecificCause(exception))
        }
    }

    @ParameterizedTest
    @ValueSource(strings = ["", " "])
    fun `idTokenDecoderFactory rejects a client registration with a blank JWK set URI`(jwkSetUri: String) {
        // Arrange
        val clientRegistration =
            ClientRegistration
                .withRegistrationId("one-login")
                .clientId("client-id")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("http://localhost/login/oauth2/code/one-login")
                .authorizationUri("http://localhost/authorize")
                .tokenUri("http://localhost/token")
                .jwkSetUri(jwkSetUri)
                .build()
        val decoderFactory = createConfig().idTokenDecoderFactory()

        // Act
        val exception =
            assertThrows(OAuth2AuthenticationException::class.java) { decoderFactory.createDecoder(clientRegistration) }

        // Assert
        assertEquals("missing_signature_verifier", exception.error.errorCode)
    }

    @ParameterizedTest
    @CsvSource(
        "one-login, valid",
        "one-login, wrong-issuer",
        "one-login, wrong-audience",
        "one-login, expired",
        "one-login, wrong-signature",
        "one-login, wrong-algorithm",
        "internal-access, valid",
        "internal-access, wrong-issuer",
        "internal-access, wrong-audience",
        "internal-access, expired",
        "internal-access, wrong-signature",
        "internal-access, wrong-algorithm",
    )
    fun `idTokenDecoderFactory verifies signatures and OIDC claims`(
        registrationId: String,
        scenario: String,
    ) {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val jwks = JWKSet(listOf(ecKey.toPublicJWK(), rsaKey.toPublicJWK())).toString().toByteArray()
        server.createContext("/jwks") { exchange ->
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, jwks.size.toLong())
            exchange.responseBody.use { it.write(jwks) }
        }
        server.start()

        try {
            val registration =
                ClientRegistration
                    .withRegistrationId(registrationId)
                    .clientId("client-id")
                    .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                    .redirectUri("http://localhost/login/oauth2/code/$registrationId")
                    .authorizationUri("http://localhost/authorize")
                    .tokenUri("http://localhost/token")
                    .issuerUri("https://issuer.example")
                    .jwkSetUri("http://127.0.0.1:${server.address.port}/jwks")
                    .build()
            val decoder =
                OneLoginConfig(
                    ExternalHttpClientConfig().apply {
                        connectTimeout = Duration.ofSeconds(2)
                        readTimeout = Duration.ofSeconds(2)
                    },
                ).idTokenDecoderFactory().createDecoder(registration)
            val now = Instant.now()
            val claims =
                JWTClaimsSet
                    .Builder()
                    .issuer(if (scenario == "wrong-issuer") "https://other.example" else "https://issuer.example")
                    .subject("subject-id")
                    .audience(if (scenario == "wrong-audience") "other-client" else "client-id")
                    .issueTime(Date.from(now.minusSeconds(if (scenario == "expired") 300 else 30)))
                    .expirationTime(Date.from(if (scenario == "expired") now.minusSeconds(180) else now.plusSeconds(300)))
                    .build()
            val useEc = (registrationId == "one-login") != (scenario == "wrong-algorithm")
            val token =
                if (useEc) {
                    SignedJWT(JWSHeader.Builder(JWSAlgorithm.ES256).keyID(ecKey.keyID).build(), claims).apply {
                        sign(ECDSASigner(if (scenario == "wrong-signature") otherEcKey else ecKey))
                    }
                } else {
                    SignedJWT(JWSHeader.Builder(JWSAlgorithm.RS256).keyID(rsaKey.keyID).build(), claims).apply {
                        sign(RSASSASigner(if (scenario == "wrong-signature") otherRsaKey else rsaKey))
                    }
                }.serialize()

            when (scenario) {
                "valid" -> {
                    val decoded = decoder.decode(token)
                    assertEquals("subject-id", decoded.subject)
                    assertEquals(listOf("client-id"), decoded.audience)
                    assertEquals("https://issuer.example", decoded.issuer.toString())
                }
                "wrong-issuer", "wrong-audience", "expired" ->
                    assertThrows(JwtValidationException::class.java) { decoder.decode(token) }
                else -> assertThrows(JwtException::class.java) { decoder.decode(token) }
            }
        } finally {
            server.stop(0)
        }
    }

    private fun createConfig() =
        OneLoginConfig(
            ExternalHttpClientConfig().apply {
                connectTimeout = Duration.ofSeconds(1)
                readTimeout = Duration.ofMillis(100)
            },
        )

    private fun authorizationCodeGrantRequest(tokenUri: String): OAuth2AuthorizationCodeGrantRequest {
        val clientRegistration =
            ClientRegistration
                .withRegistrationId("one-login")
                .clientId("client-id")
                .clientSecret("client-secret")
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("http://localhost/login/oauth2/code/one-login")
                .authorizationUri("http://localhost/authorize")
                .tokenUri(tokenUri)
                .build()
        val authorizationRequest =
            OAuth2AuthorizationRequest
                .authorizationCode()
                .clientId("client-id")
                .authorizationUri("http://localhost/authorize")
                .redirectUri("http://localhost/login/oauth2/code/one-login")
                .state("state")
                .build()
        val authorizationResponse =
            OAuth2AuthorizationResponse
                .success("code")
                .redirectUri("http://localhost/login/oauth2/code/one-login")
                .state("state")
                .build()
        return OAuth2AuthorizationCodeGrantRequest(
            clientRegistration,
            OAuth2AuthorizationExchange(authorizationRequest, authorizationResponse),
        )
    }

    companion object {
        private val ecKey = ECKeyGenerator(Curve.P_256).keyID("ec-key").generate()
        private val otherEcKey = ECKeyGenerator(Curve.P_256).generate()
        private val rsaKey = RSAKeyGenerator(2048).keyID("rsa-key").generate()
        private val otherRsaKey = RSAKeyGenerator(2048).generate()
    }
}
