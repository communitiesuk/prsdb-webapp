package uk.gov.communities.prsdb.webapp.constants

// Feature flags defined in application.yml should have a corresponding constant for their names here.
// They should also be added to the featureFlagNames list.
//
// Feature flags in code should be referred to using these constants.
//
// When loading the feature flag configuration, the application will check that all feature flag names
// defined in application.yml are included in this list.

const val FAILOVER_TEST_ENDPOINTS = "failover-test-endpoints"

const val SUBJECT_IDENTIFIER_PAGE = "subject-identifier-page"

const val PASSWORD_BENCHMARK_ENDPOINT = "pdjb-1664-password-benchmark-endpoint"

const val GATLING_POST_ENDPOINT = "pdjb-238-gatling-post-endpoint"

const val EMAILS_INTERNAL_AUDIT = "pdjb-2465-emails-internal-audit"

const val PRESIGNED_POST_UPLOADS = "pdjb-726-presigned-post-uploads"

val featureFlagNames =
    listOf(
        FAILOVER_TEST_ENDPOINTS,
        SUBJECT_IDENTIFIER_PAGE,
        PASSWORD_BENCHMARK_ENDPOINT,
        GATLING_POST_ENDPOINT,
        EMAILS_INTERNAL_AUDIT,
        PRESIGNED_POST_UPLOADS,
    )
