package uk.gov.communities.prsdb.webapp.helpers.extensions

import org.springframework.validation.BeanPropertyBindingResult
import org.springframework.validation.BindingResult
import org.springframework.validation.Validator

// Spring skips validation for fields that failed type conversion, so their raw "Failed to convert" error is shown
// instead of ours. The failed fields are left at their defaults, so re-validating gives the normal missing-answer error.
fun BindingResult.replaceBindingFailuresWithValidationErrors(validator: Validator): BindingResult {
    if (fieldErrors.none { it.isBindingFailure }) return this

    val target = target ?: return this
    val revalidatedResult = BeanPropertyBindingResult(target, objectName)
    validator.validate(target, revalidatedResult)
    return revalidatedResult
}
