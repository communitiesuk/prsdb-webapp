package uk.gov.communities.prsdb.webapp.constants

const val DATA_PROTECTION_COMMUNITIES_EMAILS = "dataprotection@communities.gov.uk"

const val DPO_COMMUNITIES_EMAILS = "dpo@communities.gov.uk"

// TODO PDJB-1952: Remove once which notifications ADS users should receive by letter has been decided
// Emails to ADS users, who have no email address, are sent here so the attempt is visible in the email dead letter queue.
// The .invalid TLD is reserved (RFC 2606), so this address can never be delivered to.
const val ADS_USER_SENTINEL_EMAIL_ADDRESS = "ads-user@prsdb.invalid"
