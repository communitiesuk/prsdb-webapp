package uk.gov.communities.prsdb.webapp.models.dataModels

sealed interface EntityLastModifiedBy {
    data class Landlord(
        val name: String,
    ) : EntityLastModifiedBy

    data object SystemOperator : EntityLastModifiedBy
}
