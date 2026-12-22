package uk.gov.communities.prsdb.webapp.config.featureFlags

import org.ff4j.aop.Flip
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider
import org.springframework.core.type.filter.TypeFilter
import org.springframework.stereotype.Service
import uk.gov.communities.prsdb.testFixtures.featureFlags.PrsdbFlipFixtureImplFlagOff
import uk.gov.communities.prsdb.testFixtures.featureFlags.PrsdbFlipFixtureImplFlagOn
import uk.gov.communities.prsdb.testFixtures.featureFlags.PrsdbFlipMethodFixtureImplFlagOff
import uk.gov.communities.prsdb.testFixtures.featureFlags.PrsdbFlipMethodFixtureImplFlagOn

class PrsdbFlipImplementationTests {
    @Test
    fun `implementations of PrsdbFlip interfaces name their beans with a Service annotation on the class`() {
        // Arrange
        val scanner = ClassPathScanningCandidateComponentProvider(false)
        scanner.addIncludeFilter(
            TypeFilter { metadataReader, metadataReaderFactory ->
                metadataReader.classMetadata.interfaceNames.any { interfaceName ->
                    val interfaceMetadata = metadataReaderFactory.getMetadataReader(interfaceName).annotationMetadata
                    interfaceMetadata.isAnnotated(Flip::class.java.name) || interfaceMetadata.hasAnnotatedMethods(Flip::class.java.name)
                }
            },
        )

        // Act
        // Scanning the test fixtures too means a scan that silently finds nothing fails the test
        val implementations =
            listOf("uk.gov.communities.prsdb.webapp", "uk.gov.communities.prsdb.testFixtures.featureFlags")
                .flatMap { scanner.findCandidateComponents(it) }
                .map { Class.forName(it.beanClassName) }

        // Assert
        assertTrue(
            implementations.containsAll(
                listOf(
                    PrsdbFlipFixtureImplFlagOff::class.java,
                    PrsdbFlipFixtureImplFlagOn::class.java,
                    PrsdbFlipMethodFixtureImplFlagOff::class.java,
                    PrsdbFlipMethodFixtureImplFlagOn::class.java,
                ),
            ),
            "The scan didn't find the implementations of the interface-level and method-level @PrsdbFlip test fixtures",
        )
        implementations.forEach { implementation ->
            assertFalse(
                implementation.getAnnotation(Service::class.java)?.value.isNullOrBlank(),
                "${implementation.simpleName} needs @Service(\"bean-name\") on the class itself so FF4J can read its bean name",
            )
        }
    }
}
