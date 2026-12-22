package uk.gov.communities.prsdb.webapp.models.requestModels.formModels

import jakarta.validation.constraints.NotNull
import uk.gov.communities.prsdb.webapp.constants.CUSTOM_PROPERTY_TYPE_MAX_LENGTH
import uk.gov.communities.prsdb.webapp.constants.enums.PropertyType
import uk.gov.communities.prsdb.webapp.validation.ConstraintDescriptor
import uk.gov.communities.prsdb.webapp.validation.DefaultConstraintRule
import uk.gov.communities.prsdb.webapp.validation.DelegatedPropertyConstraintValidator
import uk.gov.communities.prsdb.webapp.validation.IsValidPrioritised
import uk.gov.communities.prsdb.webapp.validation.LengthConstraintValidator
import uk.gov.communities.prsdb.webapp.validation.ValidatedBy

@IsValidPrioritised
class PropertyTypeFormModel : FormModel {
    @NotNull(message = "forms.propertyType.radios.error.missing")
    var propertyType: PropertyType? = null

    @ValidatedBy(
        constraints = [
            ConstraintDescriptor(
                messageKey = "forms.propertyType.radios.option.other.input.error.missing",
                validatorType = DelegatedPropertyConstraintValidator::class,
                targetMethod = "isCustomPropertyTypeValid",
            ),
            ConstraintDescriptor(
                messageKey = "forms.propertyType.radios.option.other.input.error.tooLong",
                validatorType = DelegatedPropertyConstraintValidator::class,
                targetMethod = "isCustomPropertyTypeNotTooLong",
                supersedes = [DefaultConstraintRule.MaxTextLengthDefaultRule::class],
            ),
        ],
    )
    var customPropertyType: String = ""

    fun isCustomPropertyTypeValid(): Boolean = propertyType != PropertyType.OTHER || customPropertyType.isNotBlank()

    fun isCustomPropertyTypeNotTooLong(): Boolean =
        propertyType != PropertyType.OTHER ||
            LengthConstraintValidator(
                "0",
                CUSTOM_PROPERTY_TYPE_MAX_LENGTH.toString(),
            ).isValid(customPropertyType)
}
