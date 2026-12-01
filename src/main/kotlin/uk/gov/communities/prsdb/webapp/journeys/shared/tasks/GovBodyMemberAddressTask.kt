package uk.gov.communities.prsdb.webapp.journeys.shared.tasks

import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.JourneyFrameworkComponent
import uk.gov.communities.prsdb.webapp.journeys.JourneyStateService
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.AddressInUkStep
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.LookupAddressStep
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.ManualAddressStep
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.NoAddressFoundStep
import uk.gov.communities.prsdb.webapp.journeys.shared.stepConfig.SelectAddressStep

@JourneyFrameworkComponent
class GovBodyMemberAddressTask(
    journeyStateService: JourneyStateService,
    addressInUkStep: AddressInUkStep,
    lookupAddressStep: LookupAddressStep,
    selectAddressStep: SelectAddressStep,
    noAddressFoundStep: NoAddressFoundStep,
    manualAddressStep: ManualAddressStep,
    internationalManualAddressStep: ManualAddressStep,
) : InternationalAddressTask(
        journeyStateService,
        addressInUkStep,
        lookupAddressStep,
        selectAddressStep,
        noAddressFoundStep,
        manualAddressStep,
        internationalManualAddressStep,
    ) {
    override val addressInUkContentProperties: Map<String, Any?> =
        mapOf(
            "fieldSetHeading" to "addressForms.addressInUk.govBodyMemberRegistration.fieldSetHeading",
        )

    override val addressInUkMissingAnswerErrorKey = "addressForms.addressInUk.govBodyMemberRegistration.radios.error.missing"

    override val lookupAddressContentProperties: Map<String, Any?> =
        mapOf(
            "fieldSetHeading" to "addressForms.lookupAddress.govBodyMemberRegistration.fieldSetHeading",
            "fieldSetHint" to "addressForms.lookupAddress.govBodyMemberRegistration.fieldSetHint",
        )

    override val selectAddressContentProperties: Map<String, Any?> =
        mapOf("fieldSetHeading" to "addressForms.selectAddress.govBodyMemberRegistration.fieldSetHeading")

    override val manualAddressContentProperties: Map<String, Any?> =
        mapOf(
            "fieldSetHeading" to "addressForms.manualAddress.govBodyMemberRegistration.fieldSetHeading",
            "fieldSetHint" to "addressForms.manualAddress.govBodyMemberRegistration.fieldSetHint",
        )

    companion object {
        const val ROUTE_SEGMENT = "organisation-governing-body-member-address"
    }
}
