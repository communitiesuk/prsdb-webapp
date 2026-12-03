package uk.gov.communities.prsdb.webapp.exceptions

class ReactivationPaymentRequiredException(
    propertyOwnershipId: Long,
) : PrsdbWebException("A payment is now required to reactivate property ownership $propertyOwnershipId")
