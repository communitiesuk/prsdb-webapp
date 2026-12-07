package uk.gov.communities.prsdb.webapp.models.requestModels.formModels

import uk.gov.communities.prsdb.webapp.models.dataModels.CardholderName
import uk.gov.communities.prsdb.webapp.validation.ConstraintDescriptor
import uk.gov.communities.prsdb.webapp.validation.IsValidPrioritised
import uk.gov.communities.prsdb.webapp.validation.LengthConstraintValidator
import uk.gov.communities.prsdb.webapp.validation.NotBlankConstraintValidator
import uk.gov.communities.prsdb.webapp.validation.ValidatedBy

@IsValidPrioritised
class CardholderDetailsFormModel : FormModel {
    @ValidatedBy(
        constraints = [
            ConstraintDescriptor(
                messageKey = "payment.cardholderDetails.error.firstNameTooLong",
                validatorType = LengthConstraintValidator::class,
                validatorArgs = ["0", MAX_NAME_LENGTH],
            ),
        ],
    )
    var firstName: String? = null

    @ValidatedBy(
        constraints = [
            ConstraintDescriptor(
                messageKey = "payment.cardholderDetails.error.lastNameMissing",
                validatorType = NotBlankConstraintValidator::class,
            ),
            ConstraintDescriptor(
                messageKey = "payment.cardholderDetails.error.lastNameTooLong",
                validatorType = LengthConstraintValidator::class,
                validatorArgs = ["0", MAX_NAME_LENGTH],
            ),
        ],
    )
    var lastName: String? = null

    fun toCardholderName() =
        CardholderName(
            firstName = firstName?.trim()?.ifEmpty { null },
            lastName = checkNotNull(lastName?.trim()?.ifEmpty { null }) { "A validated cardholder details form must have a last name" },
        )

    companion object {
        // Encoded's limit for each of a customer's names
        private const val MAX_NAME_LENGTH = "100"
    }
}
