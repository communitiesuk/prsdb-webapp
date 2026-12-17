package uk.gov.communities.prsdb.webapp.models.requestModels.formModels

import uk.gov.communities.prsdb.webapp.constants.CUSTOM_BILLS_INCLUDED_MAX_LENGTH
import uk.gov.communities.prsdb.webapp.constants.enums.BillsIncluded
import uk.gov.communities.prsdb.webapp.validation.ConstraintDescriptor
import uk.gov.communities.prsdb.webapp.validation.DefaultConstraintRule
import uk.gov.communities.prsdb.webapp.validation.DelegatedPropertyConstraintValidator
import uk.gov.communities.prsdb.webapp.validation.IsValidPrioritised
import uk.gov.communities.prsdb.webapp.validation.LengthConstraintValidator
import uk.gov.communities.prsdb.webapp.validation.ValidatedBy

@IsValidPrioritised
class BillsIncludedFormModel : FormModel {
    @ValidatedBy(
        constraints = [
            ConstraintDescriptor(
                messageKey = "tenancyDetails.billsIncluded.error.missing",
                validatorType = DelegatedPropertyConstraintValidator::class,
                targetMethod = "notAllFalse",
            ),
        ],
    )
    var billsIncluded: MutableList<String?> = mutableListOf()

    @ValidatedBy(
        constraints = [
            ConstraintDescriptor(
                messageKey = "tenancyDetails.billsIncluded.error.other.missing",
                validatorType = DelegatedPropertyConstraintValidator::class,
                targetMethod = "isCustomBillsIncludedNotBlank",
            ),
            ConstraintDescriptor(
                messageKey = "tenancyDetails.billsIncluded.error.other.tooLong",
                validatorType = DelegatedPropertyConstraintValidator::class,
                targetMethod = "isCustomBillsIncludedNotTooLong",
                supersedes = [DefaultConstraintRule.MaxTextLengthDefaultRule::class],
            ),
        ],
    )
    var customBillsIncluded: String = ""

    private fun isSomethingElseSelected(): Boolean = billsIncluded.contains(BillsIncluded.SOMETHING_ELSE.toString())

    fun notAllFalse(): Boolean = billsIncluded.filterNotNull().isNotEmpty()

    fun isCustomBillsIncludedNotBlank(): Boolean = !isSomethingElseSelected() || customBillsIncluded.isNotBlank()

    fun isCustomBillsIncludedNotTooLong(): Boolean =
        !isSomethingElseSelected() ||
            LengthConstraintValidator("0", CUSTOM_BILLS_INCLUDED_MAX_LENGTH.toString()).isValid(customBillsIncluded)
}
