package uk.gov.communities.prsdb.webapp.models.requestModels.formModels

import jakarta.validation.Validation
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import uk.gov.communities.prsdb.webapp.constants.enums.PropertyType

class PropertyTypeFormModelTests {
    private val validator = Validation.buildDefaultValidatorFactory().validator

    @Test
    fun `is invalid when no option is selected`() {
        val model = PropertyTypeFormModel()

        val violations = validator.validate(model)

        assertThat(violations).anyMatch { it.propertyPath.toString() == "propertyType" }
    }

    @Test
    fun `is invalid when other is selected but no custom property type is entered`() {
        val model =
            PropertyTypeFormModel().apply {
                propertyType = PropertyType.OTHER
                customPropertyType = ""
            }

        val violations = validator.validate(model)

        assertThat(violations).hasSize(1)
        val violation = violations.single()
        assertThat(violation.propertyPath.toString()).isEqualTo("customPropertyType")
        assertThat(violation.messageTemplate)
            .isEqualTo("forms.propertyType.radios.option.other.input.error.missing")
    }

    @Test
    fun `is valid when other is selected and a custom property type within the maximum length is entered`() {
        val model =
            PropertyTypeFormModel().apply {
                propertyType = PropertyType.OTHER
                customPropertyType = "A".repeat(200)
            }

        val violations = validator.validate(model)

        assertThat(violations).noneMatch { it.propertyPath.toString() == "customPropertyType" }
    }

    @Test
    fun `is invalid with the bespoke tooLong message, not the default message, when the custom property type exceeds the maximum length`() {
        val model =
            PropertyTypeFormModel().apply {
                propertyType = PropertyType.OTHER
                // Longer than CUSTOM_PROPERTY_TYPE_MAX_LENGTH (200) and the framework's default string length (255)
                customPropertyType = "A".repeat(300)
            }

        val violations = validator.validate(model)

        assertThat(violations).hasSize(1)
        val violation = violations.single()
        assertThat(violation.propertyPath.toString()).isEqualTo("customPropertyType")
        assertThat(violation.messageTemplate)
            .isEqualTo("forms.propertyType.radios.option.other.input.error.tooLong")
    }

    @Test
    fun `is valid when other is not selected regardless of the custom property type's length`() {
        val model =
            PropertyTypeFormModel().apply {
                propertyType = PropertyType.FLAT
                customPropertyType = "A".repeat(300)
            }

        val violations = validator.validate(model)

        assertThat(violations).noneMatch { it.propertyPath.toString() == "customPropertyType" }
    }
}
