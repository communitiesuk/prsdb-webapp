package uk.gov.communities.prsdb.webapp.helpers.extensions

import org.springframework.validation.BeanPropertyBindingResult
import org.springframework.validation.BindingResult
import org.springframework.validation.Validator

// Spring skips validation for fields that failed type conversion, so their raw "Failed to convert" error is shown
// instead of ours. Assuming a freshly created target, failed fields are left at their defaults, so re-validating gives
// the normal missing-answer error. Fields whose default passes validation are still rejected, with the hidden "_" message
// so Spring's raw message (which exposes internal class names) is never shown.
fun BindingResult.replaceBindingFailuresWithValidationErrors(validator: Validator): BindingResult {
    val bindingFailures = fieldErrors.filter { it.isBindingFailure }
    if (bindingFailures.isEmpty()) return this

    val target = target ?: return this
    val revalidatedResult = BeanPropertyBindingResult(target, objectName)
    validator.validate(target, revalidatedResult)
    bindingFailures
        .filter { !revalidatedResult.hasFieldErrors(it.field) }
        .forEach { revalidatedResult.rejectValue(it.field, "typeMismatch", "_") }
    return revalidatedResult
}
