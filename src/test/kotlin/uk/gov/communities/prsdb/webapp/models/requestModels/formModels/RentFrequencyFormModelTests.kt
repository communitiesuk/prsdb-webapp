package uk.gov.communities.prsdb.webapp.models.requestModels.formModels

import jakarta.validation.Validation
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import uk.gov.communities.prsdb.webapp.constants.enums.RentFrequency

class RentFrequencyFormModelTests {
    private val validator = Validation.buildDefaultValidatorFactory().validator

    @Test
    fun `is invalid when no option is selected`() {
        val model = RentFrequencyFormModel()

        val violations = validator.validate(model)

        assertThat(violations).anyMatch { it.propertyPath.toString() == "rentFrequency" }
    }

    @Test
    fun `is invalid when other is selected but no custom frequency is entered`() {
        val model =
            RentFrequencyFormModel().apply {
                rentFrequency = RentFrequency.OTHER
                customRentFrequency = ""
            }

        val violations = validator.validate(model)

        assertThat(violations).hasSize(1)
        val violation = violations.single()
        assertThat(violation.propertyPath.toString()).isEqualTo("customRentFrequency")
        assertThat(violation.messageTemplate)
            .isEqualTo("tenancyDetails.rentFrequency.radios.option.other.input.error.missing")
    }

    @Test
    fun `is valid when other is selected and a custom frequency within the maximum length is entered`() {
        val model =
            RentFrequencyFormModel().apply {
                rentFrequency = RentFrequency.OTHER
                customRentFrequency = "A".repeat(200)
            }

        val violations = validator.validate(model)

        assertThat(violations).noneMatch { it.propertyPath.toString() == "customRentFrequency" }
    }

    @Test
    fun `is invalid with the bespoke tooLong message, not the default message, when the custom frequency exceeds the maximum length`() {
        val model =
            RentFrequencyFormModel().apply {
                rentFrequency = RentFrequency.OTHER
                // Longer than CUSTOM_RENT_FREQUENCY_MAX_LENGTH (200) and the framework's default string length (255)
                customRentFrequency = "A".repeat(300)
            }

        val violations = validator.validate(model)

        assertThat(violations).hasSize(1)
        val violation = violations.single()
        assertThat(violation.propertyPath.toString()).isEqualTo("customRentFrequency")
        assertThat(violation.messageTemplate)
            .isEqualTo("tenancyDetails.rentFrequency.radios.option.other.input.error.tooLong")
    }

    @Test
    fun `is valid when other is not selected regardless of the custom frequency's length`() {
        val model =
            RentFrequencyFormModel().apply {
                rentFrequency = RentFrequency.WEEKLY
                customRentFrequency = "A".repeat(300)
            }

        val violations = validator.validate(model)

        assertThat(violations).noneMatch { it.propertyPath.toString() == "customRentFrequency" }
    }
}
