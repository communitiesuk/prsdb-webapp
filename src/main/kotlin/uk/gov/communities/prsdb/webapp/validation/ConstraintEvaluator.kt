package uk.gov.communities.prsdb.webapp.validation

import kotlin.reflect.KFunction
import kotlin.reflect.KProperty1
import kotlin.reflect.full.createType
import kotlin.reflect.full.isSubclassOf
import kotlin.reflect.full.memberFunctions
import kotlin.reflect.full.valueParameters

object ConstraintEvaluator {
    fun isSatisfied(
        constraint: ConstraintDescriptor,
        instance: Any,
        property: KProperty1<out Any, *>,
    ): Boolean =
        when {
            constraint.validatorType.isSubclassOf(DelegatedPropertyConstraintValidator::class) -> callTargetMethod(constraint, instance)

            constraint.validatorType.isSubclassOf(
                PropertyConstraintValidator::class,
            ) -> createValidator(constraint).isValid(property.getter.call(instance))

            else -> throw UnsupportedOperationException("Unknown constraint validator: ${constraint.validatorType}")
        }

    private fun createValidator(constraint: ConstraintDescriptor): PropertyConstraintValidator {
        try {
            return constraint.validatorType.constructors
                .first()
                .call(*constraint.validatorArgs) as PropertyConstraintValidator
        } catch (exception: IllegalArgumentException) {
            throw IllegalArgumentException(
                "${constraint.validatorType.simpleName} expects ${constraint.validatorType.constructors.first().valueParameters.size}" +
                    " validatorArgs, but ${constraint.validatorArgs.size} were provided",
                exception,
            )
        }
    }

    private fun callTargetMethod(
        constraint: ConstraintDescriptor,
        instance: Any,
    ): Boolean {
        if (constraint.targetMethod.isBlank()) {
            throw IllegalArgumentException(
                "Constraint with validatorType ${constraint.validatorType.simpleName} must supply a targetMethod",
            )
        }
        val function = instance::class.memberFunctions.firstOrNull { it.name == constraint.targetMethod }
        if (function == null) {
            throw IllegalArgumentException(
                "No function named ${constraint.targetMethod} found on ${instance::class.simpleName}",
            )
        }
        if (function.returnType != Boolean::class.createType() || function.valueParameters.isNotEmpty()) {
            throw IllegalArgumentException(
                "Function named ${constraint.targetMethod} on ${instance::class.simpleName} must return Boolean and take no parameters",
            )
        }
        @Suppress("UNCHECKED_CAST")
        val typedFunction = function as KFunction<Boolean>

        return typedFunction.call(instance)
    }
}
