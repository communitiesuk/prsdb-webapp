package uk.gov.communities.prsdb.webapp.helpers.extensions

import uk.gov.communities.prsdb.webapp.constants.ADS_USER_SENTINEL_EMAIL_ADDRESS

// TODO PDJB-1952: Remove once which notifications ADS users should receive by letter has been decided
fun String?.orAdsUserSentinel(): String = this ?: ADS_USER_SENTINEL_EMAIL_ADDRESS
