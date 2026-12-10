package uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay

import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty
import uk.gov.communities.prsdb.webapp.models.dataModels.AddressDataModel
import java.util.Locale

// https://docs.payments.service.gov.uk/optional_features/prefill_user_details/
@JsonInclude(JsonInclude.Include.NON_NULL)
data class GovUkPayPrefilledCardholderDetails(
    @get:JsonProperty("cardholder_name") val cardholderName: String?,
    @get:JsonProperty("billing_address") val billingAddress: GovUkPayBillingAddress?,
) {
    companion object {
        private const val MAX_CARDHOLDER_NAME_LENGTH = 255

        fun from(
            name: String,
            address: AddressDataModel?,
        ) = GovUkPayPrefilledCardholderDetails(
            cardholderName = name.toGovUkPayValue(MAX_CARDHOLDER_NAME_LENGTH),
            billingAddress = address?.let { GovUkPayBillingAddress.fromAddress(it) },
        )
    }
}

@JsonInclude(JsonInclude.Include.NON_NULL)
data class GovUkPayBillingAddress(
    val line1: String?,
    val line2: String?,
    val postcode: String?,
    val city: String?,
    val country: String?,
) {
    companion object {
        private const val MAX_LINE_LENGTH = 255
        private const val MAX_POSTCODE_LENGTH = 25
        private const val UK_COUNTRY_CODE = "GB"

        fun fromAddress(address: AddressDataModel): GovUkPayBillingAddress {
            val streetLines = getStreetLines(address)
            return GovUkPayBillingAddress(
                line1 = streetLines.firstOrNull()?.toGovUkPayValue(MAX_LINE_LENGTH),
                line2 = streetLines.drop(1).joinToString(", ").toGovUkPayValue(MAX_LINE_LENGTH),
                postcode = address.postcode?.toGovUkPayValue(MAX_POSTCODE_LENGTH),
                city = address.townName?.toGovUkPayValue(MAX_LINE_LENGTH),
                country = getCountryCode(address),
            )
        }

        private fun getStreetLines(address: AddressDataModel): List<String> {
            // International letter address lines end with the country, which GOV.UK Pay takes separately
            // TODO PDJB-2273: If international addresses can have no country, this will drop a street line instead
            val addressLines = address.toLetterAddressLines().let { if (address.isInternational) it.dropLast(1) else it }
            val cityAndPostcode = listOfNotNull(address.townName, address.postcode).map { it.toComparable() }
            return addressLines.filter { it.isNotBlank() && it.toComparable() !in cityAndPostcode }
        }

        // TODO PDJB-2273: International countries are free text, so may not match an ISO country name
        private fun getCountryCode(address: AddressDataModel): String? {
            if (!address.isInternational) return UK_COUNTRY_CODE
            val country = address.country.trim()
            return Locale.getISOCountries().firstOrNull { isoCode ->
                Locale.of("", isoCode).getDisplayCountry(Locale.ENGLISH).equals(country, ignoreCase = true)
            }
        }

        private fun String.toComparable() = lowercase().filter { it.isLetterOrDigit() }
    }
}

private fun String.toGovUkPayValue(maxLength: Int): String? = trim().ifBlank { null }?.take(maxLength)
