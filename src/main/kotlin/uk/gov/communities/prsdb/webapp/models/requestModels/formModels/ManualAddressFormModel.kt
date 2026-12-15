package uk.gov.communities.prsdb.webapp.models.requestModels.formModels

import uk.gov.communities.prsdb.webapp.validation.ConstraintDescriptor
import uk.gov.communities.prsdb.webapp.validation.DelegatedPropertyConstraintValidator
import uk.gov.communities.prsdb.webapp.validation.IsValidPrioritised
import uk.gov.communities.prsdb.webapp.validation.LengthConstraintValidator
import uk.gov.communities.prsdb.webapp.validation.NotBlankConstraintValidator
import uk.gov.communities.prsdb.webapp.validation.ValidatedBy

@IsValidPrioritised
class ManualAddressFormModel : FormModel {
    @ValidatedBy(
        constraints = [
            ConstraintDescriptor(
                messageKey = "addressForms.manualAddress.addressLineOne.error.missing",
                validatorType = NotBlankConstraintValidator::class,
            ),
            ConstraintDescriptor(
                messageKey = "addressForms.manualAddress.addressLineOne.error.tooLong",
                validatorType = LengthConstraintValidator::class,
                validatorArgs = arrayOf("0", "255"),
            ),
        ],
    )
    var addressLineOne: String? = null

    @ValidatedBy(
        constraints = [
            ConstraintDescriptor(
                messageKey = "addressForms.manualAddress.addressLineTwo.error.tooLong",
                validatorType = LengthConstraintValidator::class,
                validatorArgs = arrayOf("0", "255"),
            ),
        ],
    )
    var addressLineTwo: String? = null

    @ValidatedBy(
        constraints = [
            ConstraintDescriptor(
                messageKey = "addressForms.manualAddress.townOrCity.error.missing",
                validatorType = NotBlankConstraintValidator::class,
            ),
            // Llanfairpwllgwyngyllgogerychwyrndrobwllllantysiliogogogoch - 58 Characters
            ConstraintDescriptor(
                messageKey = "addressForms.manualAddress.townOrCity.error.tooLong",
                validatorType = LengthConstraintValidator::class,
                validatorArgs = arrayOf("0", "100"),
            ),
        ],
    )
    var townOrCity: String? = null

    @ValidatedBy(
        constraints = [
            // Provincia de Tierra del Fuego, Antártida e Islas del Atlántico Sur - 66 Characters
            ConstraintDescriptor(
                messageKey = "addressForms.manualAddress.county.error.tooLong",
                validatorType = LengthConstraintValidator::class,
                validatorArgs = arrayOf("0", "100"),
            ),
        ],
    )
    var county: String? = null

    @ValidatedBy(
        constraints = [
            ConstraintDescriptor(
                messageKey = "addressForms.manualAddress.postcode.error.missing",
                validatorType = NotBlankConstraintValidator::class,
            ),
            // US ZIP+4 codes are 10 characters, including a hyphen
            ConstraintDescriptor(
                messageKey = "addressForms.manualAddress.postcode.error.tooLong",
                validatorType = LengthConstraintValidator::class,
                validatorArgs = arrayOf("0", "15"),
            ),
        ],
    )
    var postcode: String? = null

    // TODO: PDJB-2259: Replace this with a normal is null check and reword the below message.
    // TODO: PDJB-2273: Update the constraint with case where country is assumed and reword the above message.
    @ValidatedBy(
        constraints = [
            ConstraintDescriptor(
                messageKey = "addressForms.manualAddress.country.error.missing",
                validatorType = DelegatedPropertyConstraintValidator::class,
                targetMethod = "isCountryPresentIfRequired",
            ),

            // The United Kingdom of Great Britain and Northern Ireland - 56 Characters
            ConstraintDescriptor(
                messageKey = "addressForms.manualAddress.country.error.tooLong",
                validatorType = LengthConstraintValidator::class,
                validatorArgs = arrayOf("0", "100"),
            ),
        ],
    )
    var country: String? = null

    // TODO: PDJB-2259: Remove this
    var isInternationalAddressesEnabled: Boolean? = null

    fun isCountryPresentIfRequired(): Boolean = isInternationalAddressesEnabled != true || !country.isNullOrBlank()
}
