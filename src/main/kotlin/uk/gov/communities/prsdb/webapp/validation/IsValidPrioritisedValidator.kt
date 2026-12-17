package uk.gov.communities.prsdb.webapp.validation

import jakarta.validation.ConstraintValidator
import jakarta.validation.ConstraintValidatorContext
import kotlin.reflect.KProperty1
import kotlin.reflect.full.memberProperties

/**
 * Resolves the constraints for each property using the PropertyConstraintResolver, then checks each of the
 * constraints in order; if one fails, the message key for that constraint is added to the field and the
 * validator moves on to the next property.
 *
 * Only one violation is produced per property: the first failing constraint stops evaluation of remaining
 * constraints for that property.
 */
class IsValidPrioritisedValidator : ConstraintValidator<IsValidPrioritised, Any> {
    override fun isValid(
        instance: Any?,
        context: ConstraintValidatorContext?,
    ): Boolean = instance!!::class.memberProperties.map { property -> validateProperty(instance, property, context) }.all { it }

    private fun validateProperty(
        instance: Any,
        property: KProperty1<out Any, *>,
        context: ConstraintValidatorContext?,
    ): Boolean {
        val failedConstraint =
            PropertyConstraintResolver.constraintsFor(property).firstOrNull { constraint ->
                !ConstraintEvaluator.isSatisfied(constraint, instance, property)
            } ?: return true

        buildViolation(context, failedConstraint.messageKey, property.name)

        return false
    }

    private fun buildViolation(
        context: ConstraintValidatorContext?,
        message: String,
        propertyName: String,
    ) {
        context?.disableDefaultConstraintViolation()
        context
            ?.buildConstraintViolationWithTemplate(message)
            ?.addPropertyNode(propertyName)
            ?.addConstraintViolation()
    }
}
