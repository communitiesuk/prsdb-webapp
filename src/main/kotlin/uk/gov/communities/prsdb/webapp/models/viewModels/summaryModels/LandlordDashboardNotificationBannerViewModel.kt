package uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels

class LandlordDashboardNotificationBannerViewModel(
    // TODO PDJB-2006: Remove numberOfIncompleteProperties and numberOfComplianceActions when the
    //  PROPERTY_REGISTRATION_PHASE_THREE flag is removed
    val numberOfIncompleteProperties: Int,
    val numberOfComplianceActions: Int = 0,
    // TODO PDJB-2006: Make outstandingActionsPageTotal non-nullable with no default when the PROPERTY_REGISTRATION_PHASE_THREE
    //  flag is removed
    val outstandingActionsPageTotal: Int? = null,
) {
    // TODO PDJB-2006: Use outstandingActionsPageTotal directly when the PROPERTY_REGISTRATION_PHASE_THREE flag is removed
    val numberOfOutstandingActions: Int =
        outstandingActionsPageTotal ?: (numberOfIncompleteProperties + numberOfComplianceActions)

    // TODO PDJB-2006: Remove useOutstandingActionsPageTotal when the PROPERTY_REGISTRATION_PHASE_THREE flag is removed
    private val useOutstandingActionsPageTotal: Boolean = outstandingActionsPageTotal != null

    val showOutstandingActionsSummary: Boolean = useOutstandingActionsPageTotal && numberOfOutstandingActions != 0

    // TODO PDJB-2006: Remove showOutstandingActionsHeading, onlyIncompleteProperties and onlyComplianceActions when the
    //  PROPERTY_REGISTRATION_PHASE_THREE flag is removed
    val showOutstandingActionsHeading: Boolean =
        !useOutstandingActionsPageTotal && numberOfIncompleteProperties != 0 && numberOfComplianceActions != 0

    val onlyIncompleteProperties: Boolean =
        !useOutstandingActionsPageTotal && numberOfIncompleteProperties != 0 && numberOfComplianceActions == 0

    val onlyComplianceActions: Boolean =
        !useOutstandingActionsPageTotal && numberOfIncompleteProperties == 0 && numberOfComplianceActions != 0
}
