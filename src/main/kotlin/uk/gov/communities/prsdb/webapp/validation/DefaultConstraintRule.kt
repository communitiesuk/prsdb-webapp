package uk.gov.communities.prsdb.webapp.validation

import kotlin.reflect.KProperty1

sealed interface DefaultConstraintRule {
    val constraint: ConstraintDescriptor

    // Determine based on the property itself if the rule should apply. You can create an "opt out" annotation that this method checks
    fun appliesTo(property: KProperty1<out Any, *>): Boolean

    // Default: any explicit constraint using the same validator replaces the default - override for a custom override rule
    fun isOverriddenBy(explicit: List<ConstraintDescriptor>): Boolean =
        explicit.any {
            it.validatorType == constraint.validatorType || this::class in it.supersedes
        }

    companion object {
        val DEFAULT_RULES = listOf(MaxTextLengthDefaultRule)
    }

    object MaxTextLengthDefaultRule : DefaultConstraintRule {
        override fun appliesTo(property: KProperty1<out Any, *>) = property.returnType.classifier == String::class

        override val constraint =
            ConstraintDescriptor(
                MESSAGE_KEY,
                LengthConstraintValidator::class,
                arrayOf(DEFAULT_MINIMUM_TEXT_INPUT_LENGTH, DEFAULT_MAXIMUM_TEXT_INPUT_LENGTH),
            )

        private const val MESSAGE_KEY = "forms.error.stringTooLong"
        private const val DEFAULT_MAXIMUM_TEXT_INPUT_LENGTH = "255"
        private const val DEFAULT_MINIMUM_TEXT_INPUT_LENGTH = "0"
    }
}
