package uk.gov.communities.prsdb.webapp.constants.enums

// Beware reordering the enum values, the ordinal value for the system operator role is saved to the database.
// We expect:
// - STANDARD: "0"
// - ADMIN: "1"
enum class SystemOperatorRole {
    STANDARD,
    ADMIN,
}
