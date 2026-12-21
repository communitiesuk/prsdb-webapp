package uk.gov.communities.prsdb.webapp.services

import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonArray
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider
import software.amazon.awssdk.auth.credentials.AwsSessionCredentials
import software.amazon.awssdk.regions.Region
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.HexFormat
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

// The AWS SDK for Java v2 can't create POST policies (aws/aws-sdk-java-v2#1493)
class S3PostPolicySigner(
    private val credentialsProvider: AwsCredentialsProvider,
    private val region: Region,
    private val clock: Clock = Clock.systemUTC(),
) {
    fun createFormFields(
        bucket: String,
        keyPrefix: String,
        maxContentLength: Long,
        successActionRedirect: String,
        lifetime: Duration,
    ): Map<String, String> {
        val credentials = credentialsProvider.resolveCredentials()
        val now = clock.instant()
        val date = DATE_FORMATTER.format(now)

        val signedFields =
            listOfNotNull(
                SUCCESS_ACTION_REDIRECT_FIELD to successActionRedirect,
                ALGORITHM_FIELD to ALGORITHM,
                CREDENTIAL_FIELD to "${credentials.accessKeyId()}/$date/${region.id()}/$SERVICE/$TERMINATOR",
                DATE_FIELD to AMZ_DATE_FORMATTER.format(now),
                (credentials as? AwsSessionCredentials)?.let { SECURITY_TOKEN_FIELD to it.sessionToken() },
            ).toMap()

        val policy = buildPolicy(now.plus(lifetime), bucket, keyPrefix, maxContentLength, signedFields)
        val encodedPolicy = Base64.getEncoder().encodeToString(policy.toByteArray())
        val signature = calculateSignature(credentials.secretAccessKey(), date, region.id(), encodedPolicy)

        return mapOf(KEY_FIELD to keyPrefix + FILENAME_VARIABLE) +
            signedFields +
            mapOf(POLICY_FIELD to encodedPolicy, SIGNATURE_FIELD to signature)
    }

    private fun buildPolicy(
        expiration: Instant,
        bucket: String,
        keyPrefix: String,
        maxContentLength: Long,
        signedFields: Map<String, String>,
    ): String =
        buildJsonObject {
            put("expiration", EXPIRATION_FORMATTER.format(expiration))
            putJsonArray("conditions") {
                addJsonObject { put("bucket", bucket) }
                addJsonArray {
                    add("starts-with")
                    add("\$$KEY_FIELD")
                    add(keyPrefix)
                }
                addJsonArray {
                    add("content-length-range")
                    add(0)
                    add(maxContentLength)
                }
                signedFields.forEach { (name, value) -> addJsonObject { put(name, value) } }
            }
        }.toString()

    companion object {
        const val KEY_FIELD = "key"
        const val SUCCESS_ACTION_REDIRECT_FIELD = "success_action_redirect"
        const val FILENAME_VARIABLE = "\${filename}"
        private const val POLICY_FIELD = "policy"
        private const val SIGNATURE_FIELD = "x-amz-signature"
        private const val ALGORITHM_FIELD = "x-amz-algorithm"
        private const val CREDENTIAL_FIELD = "x-amz-credential"
        private const val DATE_FIELD = "x-amz-date"
        private const val SECURITY_TOKEN_FIELD = "x-amz-security-token"
        private const val ALGORITHM = "AWS4-HMAC-SHA256"
        private const val SERVICE = "s3"
        private const val TERMINATOR = "aws4_request"
        private const val HMAC_ALGORITHM = "HmacSHA256"

        private val DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd").withZone(ZoneOffset.UTC)
        private val AMZ_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC)
        private val EXPIRATION_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'").withZone(ZoneOffset.UTC)

        fun calculateSignature(
            secretAccessKey: String,
            date: String,
            region: String,
            stringToSign: String,
        ): String {
            val dateKey = hmacSha256("AWS4$secretAccessKey".toByteArray(), date)
            val regionKey = hmacSha256(dateKey, region)
            val serviceKey = hmacSha256(regionKey, SERVICE)
            val signingKey = hmacSha256(serviceKey, TERMINATOR)
            return HexFormat.of().formatHex(hmacSha256(signingKey, stringToSign))
        }

        private fun hmacSha256(
            key: ByteArray,
            data: String,
        ): ByteArray = Mac.getInstance(HMAC_ALGORITHM).apply { init(SecretKeySpec(key, HMAC_ALGORITHM)) }.doFinal(data.toByteArray())
    }
}
