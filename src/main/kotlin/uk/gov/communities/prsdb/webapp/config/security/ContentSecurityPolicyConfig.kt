package uk.gov.communities.prsdb.webapp.config.security

import org.springframework.beans.factory.annotation.Value
import org.springframework.context.annotation.Bean
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebConfiguration

@PrsdbWebConfiguration
class ContentSecurityPolicyConfig {
    @Bean
    fun contentSecurityPolicy(
        @Value("\${aws.s3.quarantineUploadUrl}") quarantineUploadUrl: String,
    ): ContentSecurityPolicy = ContentSecurityPolicy(quarantineUploadUrl)
}
