package uk.gov.communities.prsdb.webapp.config.security

import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.web.csrf.CsrfFilter
import org.springframework.security.web.csrf.CsrfTokenRepository
import uk.gov.communities.prsdb.webapp.config.filters.MultipartFormDataFilter

fun HttpSecurity.applyLandlordChainSettings(
    csrfTokenRepository: CsrfTokenRepository,
    contentSecurityPolicy: ContentSecurityPolicy,
): HttpSecurity =
    this
        .csrf { it.csrfTokenRepository(csrfTokenRepository) }
        // TODO PDJB-2537: Remove this filter when the PRESIGNED_POST_UPLOADS flag is removed
        .addFilterBefore(MultipartFormDataFilter(csrfTokenRepository), CsrfFilter::class.java)
        .applySecurityHeaders(contentSecurityPolicy)
