package uk.gov.communities.prsdb.webapp.config.filters

import org.springframework.context.annotation.Bean
import org.springframework.core.Ordered
import org.springframework.core.annotation.Order
import org.springframework.http.HttpStatus
import org.springframework.web.filter.UrlHandlerFilter
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebConfiguration

@PrsdbWebConfiguration
class TrailingSlashFilterConfiguration {
    // Local API stubs trim the slash in-process instead, as some mocked third-party APIs (e.g. Sentry) require trailing slashes
    // and our HTTP clients don't follow redirects
    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    fun trailingSlashFilter() =
        UrlHandlerFilter
            .trailingSlashHandler("/local/**")
            .wrapRequest()
            .trailingSlashHandler("/**")
            .redirect(HttpStatus.PERMANENT_REDIRECT)
            .build()
}
