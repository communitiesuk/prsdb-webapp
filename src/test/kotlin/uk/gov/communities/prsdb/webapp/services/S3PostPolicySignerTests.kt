package uk.gov.communities.prsdb.webapp.services

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.AwsSessionCredentials
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import software.amazon.awssdk.regions.Region
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.util.Base64

class S3PostPolicySignerTests {
    private val clock = Clock.fixed(Instant.parse("2026-12-16T10:15:30Z"), ZoneOffset.UTC)
    private val basicCredentials = StaticCredentialsProvider.create(AwsBasicCredentials.create("AKID", "secret"))

    @Test
    fun `calculateSignature matches the AWS example for browser-based uploads`() {
        // Arrange, Act
        val signature =
            S3PostPolicySigner.calculateSignature(
                secretAccessKey = AWS_EXAMPLE_SECRET_ACCESS_KEY,
                date = "20151229",
                region = "us-east-1",
                stringToSign = AWS_EXAMPLE_POLICY,
            )

        // Assert
        assertEquals("8afdbf4008c03f22c2cd3cdb72e4afbb1f6a588f3255ac628749a66d7f09699e", signature) // pragma: allowlist secret
    }

    @Test
    fun `createFormFields returns the S3 POST fields with the file name variable in the key`() {
        // Arrange
        val signer = S3PostPolicySigner(basicCredentials, Region.EU_WEST_2, clock)

        // Act
        val fields = signer.createFormFields("bucket", "prefix/", 100L, "https://example.test/done", Duration.ofHours(1))

        // Assert
        assertEquals("prefix/\${filename}", fields.getValue("key"))
        assertEquals("https://example.test/done", fields.getValue("success_action_redirect"))
        assertEquals("AWS4-HMAC-SHA256", fields.getValue("x-amz-algorithm"))
        assertEquals("AKID/20261216/eu-west-2/s3/aws4_request", fields.getValue("x-amz-credential"))
        assertEquals("20261216T101530Z", fields.getValue("x-amz-date"))
    }

    @Test
    fun `createFormFields signs a policy restricting the bucket, key prefix, size and success action`() {
        // Arrange
        val signer = S3PostPolicySigner(basicCredentials, Region.EU_WEST_2, clock)

        // Act
        val fields = signer.createFormFields("bucket", "prefix/", 100L, "https://example.test/done", Duration.ofHours(1))

        // Assert
        val policy = Json.parseToJsonElement(String(Base64.getDecoder().decode(fields.getValue("policy")))).jsonObject
        assertEquals("2026-12-16T11:15:30.000Z", policy["expiration"]!!.jsonPrimitive.content)
        assertEquals(
            Json.parseToJsonElement(
                """
                [
                  {"bucket": "bucket"},
                  ["starts-with", "${'$'}key", "prefix/"],
                  ["content-length-range", 0, 100],
                  {"success_action_redirect": "https://example.test/done"},
                  {"x-amz-algorithm": "AWS4-HMAC-SHA256"},
                  {"x-amz-credential": "AKID/20261216/eu-west-2/s3/aws4_request"},
                  {"x-amz-date": "20261216T101530Z"}
                ]
                """,
            ),
            policy["conditions"],
        )
        assertEquals(
            S3PostPolicySigner.calculateSignature("secret", "20261216", "eu-west-2", fields.getValue("policy")),
            fields.getValue("x-amz-signature"),
        )
    }

    @Test
    fun `createFormFields includes and signs the session token of temporary credentials`() {
        // Arrange
        val credentials = AwsSessionCredentials.create("AKID", "secret", "token")
        val signer = S3PostPolicySigner(StaticCredentialsProvider.create(credentials), Region.EU_WEST_2, clock)

        // Act
        val fields = signer.createFormFields("bucket", "prefix/", 100L, "https://example.test/done", Duration.ofHours(1))

        // Assert
        assertEquals("token", fields.getValue("x-amz-security-token"))
        val policy = Json.parseToJsonElement(String(Base64.getDecoder().decode(fields.getValue("policy")))).jsonObject
        assertEquals(
            JsonPrimitive("token"),
            policy["conditions"]!!.jsonArray.last().jsonObject["x-amz-security-token"],
        )
    }

    companion object {
        // From https://docs.aws.amazon.com/AmazonS3/latest/developerguide/sigv4-post-example.html
        private const val AWS_EXAMPLE_SECRET_ACCESS_KEY = "wJalrXUtnFEMI/K7MDENG/bPxRfiCYEXAMPLEKEY" // pragma: allowlist secret

        @Suppress("ktlint:standard:max-line-length")
        private const val AWS_EXAMPLE_POLICY =
            "eyAiZXhwaXJhdGlvbiI6ICIyMDE1LTEyLTMwVDEyOjAwOjAwLjAwMFoiLA0KICAiY29uZGl0aW9ucyI6IFsNCiAgICB7ImJ1Y2tldCI6ICJzaWd2NGV4YW1wbGVidWNrZXQifSwNCiAgICBbInN0YXJ0cy13aXRoIiwgIiRrZXkiLCAidXNlci91c2VyMS8iXSwNCiAgICB7ImFjbCI6ICJwdWJsaWMtcmVhZCJ9LA0KICAgIHsic3VjY2Vzc19hY3Rpb25fcmVkaXJlY3QiOiAiaHR0cDovL3NpZ3Y0ZXhhbXBsZWJ1Y2tldC5zMy5hbWF6b25hd3MuY29tL3N1Y2Nlc3NmdWxfdXBsb2FkLmh0bWwifSwNCiAgICBbInN0YXJ0cy13aXRoIiwgIiRDb250ZW50LVR5cGUiLCAiaW1hZ2UvIl0sDQogICAgeyJ4LWFtei1tZXRhLXV1aWQiOiAiMTQzNjUxMjM2NTEyNzQifSwNCiAgICB7IngtYW16LXNlcnZlci1zaWRlLWVuY3J5cHRpb24iOiAiQUVTMjU2In0sDQogICAgWyJzdGFydHMtd2l0aCIsICIkeC1hbXotbWV0YS10YWciLCAiIl0sDQoNCiAgICB7IngtYW16LWNyZWRlbnRpYWwiOiAiQUtJQUlPU0ZPRE5ON0VYQU1QTEUvMjAxNTEyMjkvdXMtZWFzdC0xL3MzL2F3czRfcmVxdWVzdCJ9LA0KICAgIHsieC1hbXotYWxnb3JpdGhtIjogIkFXUzQtSE1BQy1TSEEyNTYifSwNCiAgICB7IngtYW16LWRhdGUiOiAiMjAxNTEyMjlUMDAwMDAwWiIgfQ0KICBdDQp9" // pragma: allowlist secret
    }
}
