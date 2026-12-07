package uk.gov.communities.prsdb.webapp.models.requestModels.formModels

import uk.gov.communities.prsdb.webapp.models.dataModels.CardholderName
import uk.gov.communities.prsdb.webapp.validation.ConstraintDescriptor
import uk.gov.communities.prsdb.webapp.validation.DelegatedPropertyConstraintValidator
import uk.gov.communities.prsdb.webapp.validation.IsValidPrioritised
import uk.gov.communities.prsdb.webapp.validation.ValidatedBy

// Validates the trimmed names, as the NotBlank validator keeps non-breaking spaces
@IsValidPrioritised
class CardholderDetailsFormModel : FormModel {
    @ValidatedBy(
        constraints = [
            ConstraintDescriptor(
                messageKey = "payment.cardholderDetails.error.firstNameTooLong",
                validatorType = DelegatedPropertyConstraintValidator::class,
                targetMethod = "isFirstNameLengthValid",
            ),
        ],
    )
    var firstName: String? = null

    @ValidatedBy(
        constraints = [
            ConstraintDescriptor(
                messageKey = "payment.cardholderDetails.error.lastNameMissing",
                validatorType = DelegatedPropertyConstraintValidator::class,
                targetMethod = "isLastNamePresent",
            ),
            ConstraintDescriptor(
                messageKey = "payment.cardholderDetails.error.lastNameTooLong",
                validatorType = DelegatedPropertyConstraintValidator::class,
                targetMethod = "isLastNameLengthValid",
            ),
        ],
    )
    var lastName: String? = null

    fun isFirstNameLengthValid(): Boolean = (trimmedFirstName()?.length ?: 0) <= MAX_NAME_LENGTH

    fun isLastNamePresent(): Boolean = trimmedLastName() != null

    fun isLastNameLengthValid(): Boolean = (trimmedLastName()?.length ?: 0) <= MAX_NAME_LENGTH

    fun toCardholderName() =
        CardholderName(
            firstName = trimmedFirstName(),
            lastName = checkNotNull(trimmedLastName()) { "A validated cardholder details form must have a last name" },
        )

    private fun trimmedFirstName() = firstName?.trim()?.ifEmpty { null }

    private fun trimmedLastName() = lastName?.trim()?.ifEmpty { null }

    companion object {
        private const val MAX_NAME_LENGTH = 100
    }
}
