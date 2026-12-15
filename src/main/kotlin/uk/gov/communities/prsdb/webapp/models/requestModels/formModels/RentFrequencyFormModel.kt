package uk.gov.communities.prsdb.webapp.models.requestModels.formModels

import jakarta.validation.constraints.NotNull
import uk.gov.communities.prsdb.webapp.constants.CUSTOM_RENT_FREQUENCY_MAX_LENGTH
import uk.gov.communities.prsdb.webapp.constants.enums.RentFrequency
import uk.gov.communities.prsdb.webapp.validation.ConstraintDescriptor
import uk.gov.communities.prsdb.webapp.validation.DefaultConstraintRule
import uk.gov.communities.prsdb.webapp.validation.DelegatedPropertyConstraintValidator
import uk.gov.communities.prsdb.webapp.validation.IsValidPrioritised
import uk.gov.communities.prsdb.webapp.validation.LengthConstraintValidator
import uk.gov.communities.prsdb.webapp.validation.ValidatedBy

@IsValidPrioritised
class RentFrequencyFormModel : FormModel {
    @NotNull(message = "tenancyDetails.rentFrequency.radios.error.missing")
    var rentFrequency: RentFrequency? = null

    @ValidatedBy(
        constraints = [
            ConstraintDescriptor(
                messageKey = "tenancyDetails.rentFrequency.radios.option.other.input.error.missing",
                validatorType = DelegatedPropertyConstraintValidator::class,
                targetMethod = "isCustomRentFrequencyValid",
            ),
            ConstraintDescriptor(
                messageKey = "tenancyDetails.rentFrequency.radios.option.other.input.error.tooLong",
                validatorType = DelegatedPropertyConstraintValidator::class,
                targetMethod = "isCustomRentFrequencyNotTooLong",
                supersedes = [DefaultConstraintRule.MaxTextLengthDefaultRule::class],
            ),
        ],
    )
    var customRentFrequency: String = ""

    fun isCustomRentFrequencyValid(): Boolean = rentFrequency != RentFrequency.OTHER || customRentFrequency.isNotBlank()

    fun isCustomRentFrequencyNotTooLong(): Boolean =
        rentFrequency != RentFrequency.OTHER ||
            LengthConstraintValidator(
                "0",
                CUSTOM_RENT_FREQUENCY_MAX_LENGTH.toString(),
            ).isValid(customRentFrequency)
}
