package uk.gov.communities.prsdb.webapp.constants.enums

// Beware reordering the enum values, the ordinal value for the record type is saved to the database.
// We expect:
// - LANDLORD: "0"
// - PROPERTY: "1"
enum class PageViewRecordType {
    LANDLORD,
    PROPERTY,
}
