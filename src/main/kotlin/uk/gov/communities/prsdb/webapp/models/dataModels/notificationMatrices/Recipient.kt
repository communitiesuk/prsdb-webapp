package uk.gov.communities.prsdb.webapp.models.dataModels.notificationMatrices

// TODO: PDJB-1952: Right now these are assumed to be emails, we'll need to support this method being able to possibly return a mail contact too.
// May need a base class and two implementors, one with email and one with address.
// Callers can sort out the rest & sending out the correct letters
data class Recipient(
    val name: String?,
    val email: String,
)
