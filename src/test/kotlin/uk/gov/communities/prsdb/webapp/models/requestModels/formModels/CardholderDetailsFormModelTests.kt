package uk.gov.communities.prsdb.webapp.models.requestModels.formModels

import jakarta.validation.Validation
import jakarta.validation.Validator
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.NullSource
import org.junit.jupiter.params.provider.ValueSource
import uk.gov.communities.prsdb.webapp.models.dataModels.CardholderName

class CardholderDetailsFormModelTests {
    private val validator: Validator = Validation.buildDefaultValidatorFactory().validator

    @Test
    fun `a last name on its own is valid`() {
        val formModel = CardholderDetailsFormModel().apply { lastName = "Dent" }

        assertEquals(emptyList<String>(), validator.validate(formModel).map { it.message })
    }

    @Test
    fun `names of 100 characters are valid`() {
        val formModel =
            CardholderDetailsFormModel().apply {
                firstName = "a".repeat(100)
                lastName = "b".repeat(100)
            }

        assertEquals(emptyList<String>(), validator.validate(formModel).map { it.message })
    }

    @Test
    fun `names of 100 characters with surrounding spaces are valid`() {
        val formModel =
            CardholderDetailsFormModel().apply {
                firstName = " ${"a".repeat(100)} "
                lastName = " ${"b".repeat(100)} "
            }

        assertEquals(emptyList<String>(), validator.validate(formModel).map { it.message })
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = ["", "   ", "\u00A0\u00A0"])
    fun `a missing last name is invalid`(lastName: String?) {
        val formModel = CardholderDetailsFormModel().apply { this.lastName = lastName }

        assertEquals(listOf("payment.cardholderDetails.error.lastNameMissing"), validator.validate(formModel).map { it.message })
    }

    @Test
    fun `a first name over 100 characters is invalid`() {
        val formModel =
            CardholderDetailsFormModel().apply {
                firstName = "a".repeat(101)
                lastName = "Dent"
            }

        assertEquals(listOf("payment.cardholderDetails.error.firstNameTooLong"), validator.validate(formModel).map { it.message })
    }

    @Test
    fun `a last name over 100 characters is invalid`() {
        val formModel = CardholderDetailsFormModel().apply { lastName = "b".repeat(101) }

        assertEquals(listOf("payment.cardholderDetails.error.lastNameTooLong"), validator.validate(formModel).map { it.message })
    }

    @Test
    fun `toCardholderName trims the names`() {
        val formModel =
            CardholderDetailsFormModel().apply {
                firstName = " Arthur "
                lastName = " Dent "
            }

        assertEquals(CardholderName("Arthur", "Dent"), formModel.toCardholderName())
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = ["", "   "])
    fun `toCardholderName treats a blank first name as missing`(firstName: String?) {
        val formModel =
            CardholderDetailsFormModel().apply {
                this.firstName = firstName
                lastName = "Dent"
            }

        assertEquals(CardholderName(null, "Dent"), formModel.toCardholderName())
    }
}
