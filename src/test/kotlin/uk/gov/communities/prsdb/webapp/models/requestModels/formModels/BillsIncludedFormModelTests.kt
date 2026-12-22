package uk.gov.communities.prsdb.webapp.models.requestModels.formModels

import jakarta.validation.Validation
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import uk.gov.communities.prsdb.webapp.constants.enums.BillsIncluded

class BillsIncludedFormModelTests {
    lateinit var billsIncludedFormModel: BillsIncludedFormModel

    @BeforeEach
    fun setup() {
        billsIncludedFormModel = BillsIncludedFormModel()
    }

    @Nested
    inner class NotAllFalseTests {
        @Test
        fun `returns false when no bills are included`() {
            billsIncludedFormModel.billsIncluded = mutableListOf(null, null, null, null, null, null, null, null, null, null, null)
            assertFalse(billsIncludedFormModel.notAllFalse())
        }

        @Test
        fun `returns true when a bill is included`() {
            billsIncludedFormModel.billsIncluded =
                mutableListOf(BillsIncluded.WATER.toString(), null, null, null, null, null, null, null, null, null, null)
            assertTrue(billsIncludedFormModel.notAllFalse())
        }
    }

    @Nested
    inner class IsCustomBillsIncludedValidNotBlankTests {
        @Test
        fun `returns false when something else is selected and customBillsIncluded is blank`() {
            billsIncludedFormModel.billsIncluded = mutableListOf(BillsIncluded.SOMETHING_ELSE.toString())
            billsIncludedFormModel.customBillsIncluded = ""
            assertFalse(billsIncludedFormModel.isCustomBillsIncludedNotBlank())
        }

        @Test
        fun `returns true when something else is selected and customBillsIncluded is not blank`() {
            billsIncludedFormModel.billsIncluded = mutableListOf(BillsIncluded.SOMETHING_ELSE.toString())
            billsIncludedFormModel.customBillsIncluded = "Internet"
            assertTrue(billsIncludedFormModel.isCustomBillsIncludedNotBlank())
        }

        @Test
        fun `returns true when something else is not selected`() {
            billsIncludedFormModel.billsIncluded = mutableListOf(BillsIncluded.WATER.toString())
            billsIncludedFormModel.customBillsIncluded = ""
            assertTrue(billsIncludedFormModel.isCustomBillsIncludedNotBlank())
        }
    }

    @Nested
    inner class IsCustomBillsIncludedNotTooLongTests {
        @Test
        fun `returns false when something else is selected and customBillsIncluded exceeds max length`() {
            billsIncludedFormModel.billsIncluded = mutableListOf(BillsIncluded.SOMETHING_ELSE.toString())
            billsIncludedFormModel.customBillsIncluded = "A".repeat(300)
            assertFalse(billsIncludedFormModel.isCustomBillsIncludedNotTooLong())
        }

        @Test
        fun `returns true when something else is selected and customBillsIncluded is within max length`() {
            billsIncludedFormModel.billsIncluded = mutableListOf(BillsIncluded.SOMETHING_ELSE.toString())
            billsIncludedFormModel.customBillsIncluded = "Internet"
            assertTrue(billsIncludedFormModel.isCustomBillsIncludedNotTooLong())
        }

        @Test
        fun `returns true when something else is not selected`() {
            billsIncludedFormModel.billsIncluded = mutableListOf(BillsIncluded.WATER.toString())
            billsIncludedFormModel.customBillsIncluded = "A".repeat(300)
            assertTrue(billsIncludedFormModel.isCustomBillsIncludedNotTooLong())
        }
    }

    @Nested
    inner class ValidationTests {
        private val validator = Validation.buildDefaultValidatorFactory().validator

        @Test
        fun `is valid when something else is selected and customBillsIncluded is within the maximum length`() {
            billsIncludedFormModel.billsIncluded = mutableListOf(BillsIncluded.SOMETHING_ELSE.toString())
            billsIncludedFormModel.customBillsIncluded = "A".repeat(200)

            val violations = validator.validate(billsIncludedFormModel)

            assertThat(violations).noneMatch { it.propertyPath.toString() == "customBillsIncluded" }
        }

        @Test
        fun `is valid when something else is not selected and customBillsIncluded is above the maximum length`() {
            billsIncludedFormModel.billsIncluded = mutableListOf(BillsIncluded.WATER.toString())
            billsIncludedFormModel.customBillsIncluded = "A".repeat(300)

            val violations = validator.validate(billsIncludedFormModel)

            assertThat(violations).noneMatch { it.propertyPath.toString() == "customBillsIncluded" }
        }

        @Test
        fun `is invalid with the bespoke tooLong message when customBillsIncluded exceeds the maximum length`() {
            billsIncludedFormModel.billsIncluded = mutableListOf(BillsIncluded.SOMETHING_ELSE.toString())
            // Longer than CUSTOM_BILLS_INCLUDED_MAX_LENGTH (200) but within the framework's default string length (255)
            billsIncludedFormModel.customBillsIncluded = "A".repeat(201)

            val violations = validator.validate(billsIncludedFormModel)

            assertThat(violations).hasSize(1)
            val violation = violations.single()
            assertThat(violation.propertyPath.toString()).isEqualTo("customBillsIncluded")
            assertThat(violation.messageTemplate).isEqualTo("tenancyDetails.billsIncluded.error.other.tooLong")
        }
    }
}
