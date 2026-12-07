package uk.gov.communities.prsdb.webapp.integration.journeyMap.descriptors

internal object SharedSeeds {
    const val LOCAL_SEED = "data-local.sql"

    // Name and date of birth can only be changed by landlords whose identity was not verified through One Login
    val unverifiedLandlord = listOf(LOCAL_SEED, "journey-map/seeds/landlord-unverified.sql")
    val organisationAdmin =
        listOf(LOCAL_SEED, "data-overlay-mockuser-is-not-a-landlord.sql", "journey-map/seeds/mockuser-is-org-admin.sql")
    val organisationIsTrust = organisationAdmin + "journey-map/seeds/organisation-is-trust.sql"
}
