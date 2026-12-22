package uk.gov.communities.prsdb.webapp.validation

import kotlin.reflect.KClass
import kotlin.reflect.KProperty1

/**
 * Searches for all annotations on the property that are @ValidatedBy annotations (or annotations
 * that are themselves annotated with @ValidatedBy, i.e. composed annotations), then returns all the
 * constraints in order. Default constraints are added at the end of the list where they apply.
 *
 * Composed annotations are supported: an annotation A can itself be annotated with @ValidatedBy (or with
 * another composed annotation), and placing A on a property will include those constraints. All @ValidatedBy
 * annotations are discovered via depth-first traversal following annotation declaration order.
 */
object PropertyConstraintResolver {
    fun constraintsFor(property: KProperty1<out Any, *>): List<ConstraintDescriptor> {
        val explicit = property.getValidatedByAnnotations().flatMap { it.constraints.asList() }
        return explicit +
            DefaultConstraintRule.DEFAULT_RULES.filter { it.appliesTo(property) && !it.isOverriddenBy(explicit) }.map { it.constraint }
    }

    private fun findValidatedByAnnotations(
        annotation: Annotation,
        visitedAnnotations: MutableSet<KClass<out Annotation>>,
    ): List<ValidatedBy> {
        if (annotation is ValidatedBy) {
            return listOf(annotation)
        }

        val annotationClass = annotation.annotationClass
        // Checks if we've already looked at this annotation class so it doesn't recursively loop forever
        if (!visitedAnnotations.add(annotationClass)) {
            return emptyList()
        }

        return annotationClass.annotations.flatMap { metaAnnotation ->
            findValidatedByAnnotations(metaAnnotation, visitedAnnotations)
        }
    }

    private fun KProperty1<out Any, *>.getValidatedByAnnotations(): List<ValidatedBy> =
        annotations.flatMap { annotation ->
            findValidatedByAnnotations(annotation, mutableSetOf())
        }
}
