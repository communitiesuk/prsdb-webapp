package uk.gov.communities.prsdb.webapp.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Profile
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider
import software.amazon.awssdk.regions.Region
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebConfiguration
import uk.gov.communities.prsdb.webapp.services.S3PostPolicySigner

@PrsdbWebConfiguration
class S3PostPolicySignerConfig {
    @Bean
    @Profile("!local")
    fun s3PostPolicySigner(credentialsProvider: AwsCredentialsProvider): S3PostPolicySigner =
        S3PostPolicySigner(credentialsProvider, Region.EU_WEST_2)

    @Bean
    @Profile("local")
    fun localS3PostPolicySigner(): S3PostPolicySigner =
        S3PostPolicySigner(StaticCredentialsProvider.create(AwsBasicCredentials.create("local", "local")), Region.EU_WEST_2)
}
