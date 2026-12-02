package uk.gov.communities.prsdb.webapp.helpers.extensions

import jakarta.validation.Validation
import jakarta.validation.ValidatorFactory
import jakarta.validation.constraints.NotNull
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.springframework.beans.MutablePropertyValues
import org.springframework.validation.BindingResult
import org.springframework.validation.beanvalidation.SpringValidatorAdapter
import org.springframework.web.bind.WebDataBinder
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame

class BindingResultExtensionsTests {
    enum class TestType {
        VALID,
    }

    class TestFormModel {
        @NotNull(message = "missing")
        var number: Int? = null

        @NotNull(message = "missing")
        var type: TestType? = null

        var text: String = ""

        var count: Long = 0
    }

    private val validatorFactory: ValidatorFactory = Validation.buildDefaultValidatorFactory()
    private val validator = SpringValidatorAdapter(validatorFactory.validator)

    @AfterEach
    fun tearDown() = validatorFactory.close()

    private fun bindAndValidate(formData: Map<String, String>): BindingResult {
        val binder = WebDataBinder(TestFormModel())
        binder.validator = validator
        binder.bind(MutablePropertyValues(formData))
        binder.validate()
        return binder.bindingResult
    }

    @Test
    fun `replaceBindingFailuresWithValidationErrors replaces a type mismatch with the field's validation error`() {
        // Arrange
        val bindingResult = bindAndValidate(mapOf("number" to "not-a-number", "type" to "VALID", "text" to "value"))

        // Act
        val result = bindingResult.replaceBindingFailuresWithValidationErrors(validator)

        // Assert
        assertEquals(1, result.errorCount)
        val numberError = result.getFieldError("number")!!
        assertEquals("missing", numberError.defaultMessage)
        assertFalse(numberError.isBindingFailure)
        assertEquals("value", (result.target as TestFormModel).text)
    }

    @Test
    fun `replaceBindingFailuresWithValidationErrors replaces an invalid enum with the same error as a missing value`() {
        // Arrange
        val bindingResult = bindAndValidate(mapOf("number" to "1", "type" to "NOT_A_TYPE"))
        val missingValueResult = bindAndValidate(mapOf("number" to "1"))

        // Act
        val result = bindingResult.replaceBindingFailuresWithValidationErrors(validator)

        // Assert
        assertEquals(1, result.errorCount)
        val typeError = result.getFieldError("type")!!
        assertEquals("missing", typeError.defaultMessage)
        assertFalse(typeError.isBindingFailure)
        assertEquals(missingValueResult.getFieldError("type")!!.defaultMessage, typeError.defaultMessage)
    }

    @Test
    fun `replaceBindingFailuresWithValidationErrors rejects a type mismatch on a field whose default passes validation with a hidden error`() {
        // Arrange
        val bindingResult = bindAndValidate(mapOf("number" to "1", "type" to "VALID", "count" to "not-a-number"))

        // Act
        val result = bindingResult.replaceBindingFailuresWithValidationErrors(validator)

        // Assert
        assertEquals(1, result.errorCount)
        val countError = result.getFieldError("count")!!
        assertEquals("_", countError.defaultMessage)
        assertFalse(countError.isBindingFailure)
    }

    @Test
    fun `replaceBindingFailuresWithValidationErrors returns the same binding result when there are no binding failures`() {
        // Arrange
        val bindingResult = bindAndValidate(mapOf("text" to "value"))

        // Act
        val result = bindingResult.replaceBindingFailuresWithValidationErrors(validator)

        // Assert
        assertSame(bindingResult, result)
    }
}
