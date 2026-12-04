package uk.gov.communities.prsdb.webapp.constants.enums

// Beware reordering the enum values, the ordinal value for the viewer role is saved to the database.
// We expect:
// - LANDLORD: "0"
// - LOCAL_COUNCIL_USER: "1"
// - SYSTEM_OPERATOR: "2"
// - SYSTEM_OPERATOR_ACTING_AS_LANDLORD: "3"
// - LETTING_AGENT: "4"
enum class PageViewerRole {
    LANDLORD,
    LOCAL_COUNCIL_USER,
    SYSTEM_OPERATOR,
    SYSTEM_OPERATOR_ACTING_AS_LANDLORD,
    LETTING_AGENT,
}
