package uk.gov.communities.prsdb.webapp.config

import com.nimbusds.jose.JWSAlgorithm
import com.nimbusds.jose.jwk.ECKey
import com.nimbusds.jose.jwk.JWK
import com.nimbusds.jose.jwk.JWKSet
import com.nimbusds.jose.jwk.RSAKey
import com.nimbusds.jose.jwk.source.ImmutableJWKSet
import com.nimbusds.jose.proc.JWSVerificationKeySelector
import com.nimbusds.jose.proc.SecurityContext
import com.nimbusds.jwt.proc.DefaultJWTProcessor
import org.json.JSONObject
import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import org.springframework.security.oauth2.client.endpoint.NimbusJwtClientAuthenticationParametersConverter
import org.springframework.security.oauth2.client.endpoint.OAuth2AuthorizationCodeGrantRequest
import org.springframework.security.oauth2.client.endpoint.RestClientAuthorizationCodeTokenResponseClient
import org.springframework.security.oauth2.client.oidc.authentication.OidcIdTokenDecoderFactory
import org.springframework.security.oauth2.client.oidc.authentication.OidcIdTokenValidator
import org.springframework.security.oauth2.client.registration.ClientRegistration
import org.springframework.security.oauth2.core.ClientAuthenticationMethod
import org.springframework.security.oauth2.core.OAuth2AuthenticationException
import org.springframework.security.oauth2.core.OAuth2AuthorizationException
import org.springframework.security.oauth2.core.OAuth2Error
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm
import org.springframework.security.oauth2.jwt.JwtDecoderFactory
import org.springframework.security.oauth2.jwt.JwtValidators
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder
import org.springframework.util.LinkedMultiValueMap
import org.springframework.web.client.RestClient
import org.springframework.web.client.RestTemplate
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebConfiguration
import java.security.interfaces.RSAPrivateKey
import java.security.interfaces.RSAPublicKey
import java.util.UUID

@PrsdbWebConfiguration
class OneLoginConfig(
    private val externalHttpClientConfig: ExternalHttpClientConfig,
) {
    @Value("\${one-login.jwt.public.key}")
    lateinit var publicKey: RSAPublicKey

    @Value("\${one-login.jwt.private.key}")
    lateinit var privateKey: RSAPrivateKey

    @Value("\${one-login.did.uri}")
    lateinit var didUri: String

    @Bean
    fun oneLoginIdTokenDecoderFactory(): JwtDecoderFactory<Unit> =
        JwtDecoderFactory {
            val publicKeys = retrieveECKeys()
            val processor = DefaultJWTProcessor<SecurityContext>()
            val keySelector = JWSVerificationKeySelector(JWSAlgorithm.ES256, ImmutableJWKSet(JWKSet(publicKeys)))
            processor.jwsKeySelector = keySelector
            NimbusJwtDecoder(processor)
        }

    fun oneloginJWKResolver(clientRegistration: ClientRegistration): JWK? {
        if (clientRegistration.clientAuthenticationMethod.equals(ClientAuthenticationMethod.PRIVATE_KEY_JWT)) {
            val key =
                RSAKey
                    .Builder(publicKey)
                    .privateKey(privateKey)
                    .keyID(UUID.randomUUID().toString())
                    .build()
            return key
        }
        return null
    }

    @Bean
    fun oneloginAuthorizationCodeTokenResponseClient() =
        RestClientAuthorizationCodeTokenResponseClient().apply {
            setRestClient(externalHttpClientConfig.createOAuth2TokenRestClient())
            val converter =
                NimbusJwtClientAuthenticationParametersConverter<OAuth2AuthorizationCodeGrantRequest> { clientRegistration ->
                    oneloginJWKResolver(clientRegistration)
                        ?: throw OAuth2AuthorizationException(OAuth2Error("invalid_key"))
                }
            addParametersConverter { request -> converter.convert(request) ?: LinkedMultiValueMap() }
        }

    // We use this instead of OidcIdTokenDecoderFactory because it fetches the JWK set with 30s default timeouts and
    // doesn't let us change its client.
    // The validator and claim converter match the defaults that OidcIdTokenDecoderFactory uses.
    @Bean
    fun idTokenDecoderFactory(): JwtDecoderFactory<ClientRegistration> {
        val jwkSetRestOperations = RestTemplate(externalHttpClientConfig.createRequestFactory())
        return JwtDecoderFactory { clientRegistration ->
            val jwkSetUri = clientRegistration.providerDetails.jwkSetUri
            if (jwkSetUri.isNullOrBlank()) {
                throw OAuth2AuthenticationException(
                    OAuth2Error("missing_signature_verifier", "No JWK set URI for ${clientRegistration.registrationId}", null),
                )
            }
            NimbusJwtDecoder
                .withJwkSetUri(jwkSetUri)
                .jwsAlgorithm(idTokenSignatureAlgorithm(clientRegistration))
                .restOperations(jwkSetRestOperations)
                .build()
                .apply {
                    setJwtValidator(JwtValidators.createDefaultWithValidators(OidcIdTokenValidator(clientRegistration)))
                    setClaimSetConverter(OidcIdTokenDecoderFactory.createDefaultClaimTypeConverter())
                }
        }
    }

    private fun idTokenSignatureAlgorithm(clientRegistration: ClientRegistration) =
        if (clientRegistration.registrationId == "internal-access") {
            SignatureAlgorithm.RS256
        } else {
            SignatureAlgorithm.ES256
        }

    private fun retrieveECKeys(): List<ECKey> {
        val didJson = retrieveDidJsonObject()
        return extractKeysFromJson(didJson)
    }

    private fun extractKeysFromJson(didJson: JSONObject): List<ECKey> {
        val keyArray = didJson.getJSONArray("assertionMethod")

        val publicKeysSequence =
            keyArray
                .map {
                    val keyWrapper = it as JSONObject
                    val jsonKey = keyWrapper.getJSONObject("publicKeyJwk")
                    val keyId = keyWrapper.getString("id")
                    jsonKey.put("kid", keyId)
                    ECKey.parse(jsonKey.toString())
                }
        return publicKeysSequence.toList()
    }

    private fun retrieveDidJsonObject(): JSONObject {
        val didResponseBody =
            RestClient
                .builder()
                .requestFactory(externalHttpClientConfig.createRequestFactory())
                .build()
                .get()
                .uri(didUri)
                .retrieve()
                .body(String::class.java)

        return JSONObject(didResponseBody)
    }
}
