package uk.gov.communities.prsdb.webapp.models.dataModels

sealed interface LandlordLastModifiedBy {
    data class Landlord(
        val name: String,
    ) : LandlordLastModifiedBy

    data object SystemOperator : LandlordLastModifiedBy
}
