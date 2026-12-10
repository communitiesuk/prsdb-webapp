package uk.gov.communities.prsdb.webapp.exceptions

class AdsUserSentinelEmailException(
    emailName: String,
) : PersistentEmailSendException(
        NotificationSendFailureReason.INVALID_REQUEST,
        "$emailName email was addressed to an ADS user, who has no email address, so it has been dead-lettered.",
    )
