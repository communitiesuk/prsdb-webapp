package uk.gov.communities.prsdb.webapp.models.dataModels

import kotlinx.serialization.Serializable
import uk.gov.communities.prsdb.webapp.constants.ENGLAND
import uk.gov.communities.prsdb.webapp.database.entity.Address
import uk.gov.communities.prsdb.webapp.helpers.AddressHelper

@Serializable
data class AddressDataModel(
    val singleLineAddress: String,
    val localCouncilId: Int? = null,
    val uprn: Long? = null,
    val organisation: String? = null,
    val subBuilding: String? = null,
    val buildingName: String? = null,
    val buildingNumber: String? = null,
    val streetName: String? = null,
    val locality: String? = null,
    val townName: String? = null,
    val postcode: String? = null,
    val country: String = ENGLAND,
    val gss: String? = null,
    val isInternational: Boolean = false,
) {
    fun toMultiLineAddress(): String = AddressHelper.appendCountry(multiLineAddressWithoutCountry(), country)

    // Notify requires the last line to be a UK postcode or a non-UK country
    // TODO PDJB-2273: Restrict country to Notify's accepted country names (alphagov/notifications-utils countries data).
    //  Notify rejects letters whose last line isn't one of these, and the failure is only logged.
    fun toLetterAddressLines(): List<String> {
        val multiLineAddress = multiLineAddressWithoutCountry()
        return (if (isInternational) AddressHelper.appendCountry(multiLineAddress, country) else multiLineAddress).lines()
    }

    private fun multiLineAddressWithoutCountry(): String {
        val multiLineFromComponents = buildMultiLineAddressFromComponents()
        val multiLineAddress =
            if (significantCharacters(multiLineFromComponents) == significantCharacters(singleLineAddress)) {
                multiLineFromComponents
            } else {
                // The stored components don't fully reconstruct the single-line address (e.g. a building number is
                // stored but the street name isn't), so fall back to the single-line address to avoid dropping parts
                // of the address.
                singleLineAddress.replace(", ", "\n")
            }
        return appendPostcodeIfMissing(multiLineAddress)
    }

    private fun appendPostcodeIfMissing(multiLineAddress: String): String {
        val postcode = postcode?.trim()?.ifBlank { null } ?: return multiLineAddress
        // A postcode is always known separately, so make sure the multi-line address ends with it even when the
        // single-line address it was built from doesn't include the postcode.
        return if (comparableCharacters(multiLineAddress).contains(comparableCharacters(postcode))) {
            multiLineAddress
        } else {
            "$multiLineAddress\n${postcode.trim()}"
        }
    }

    private fun comparableCharacters(value: String): String = value.lowercase().filter { it.isLetterOrDigit() }

    private fun buildMultiLineAddressFromComponents(): String =
        listOfNotNull(
            organisation,
            subBuilding,
            *buildingAndStreetLines(),
            locality,
            townName,
            postcode,
        ).joinToString("\n")

    private fun buildingAndStreetLines(): Array<String> =
        if (buildingName != null) {
            listOfNotNull(buildingNumber, buildingName, streetName).toTypedArray()
        } else {
            listOfNotNull(
                listOfNotNull(buildingNumber, streetName).joinToString(" ").ifBlank { null },
            ).toTypedArray()
        }

    private fun significantCharacters(value: String): List<Char> =
        value
            .lowercase()
            .filter { it.isLetterOrDigit() }
            .toList()
            .sorted()

    companion object {
        fun fromManualAddressData(
            addressLineOne: String,
            townOrCity: String,
            postcode: String,
            addressLineTwo: String? = null,
            county: String? = null,
            localCouncilId: Int? = null,
            country: String? = null,
        ): AddressDataModel =
            AddressDataModel(
                singleLineAddress =
                    manualAddressDataToSingleLineAddress(addressLineOne, townOrCity, postcode, addressLineTwo, county),
                townName = townOrCity,
                postcode = postcode,
                localCouncilId = localCouncilId,
                country = country ?: ENGLAND,
                // TODO PDJB-2258: Match up a GSS code for manual addresses
                gss = null,
            )

        fun manualAddressDataToSingleLineAddress(
            addressLineOne: String,
            townOrCity: String,
            postcode: String,
            addressLineTwo: String? = null,
            county: String? = null,
        ) = listOf(addressLineOne, addressLineTwo, townOrCity, county, postcode)
            .filterNot { it.isNullOrBlank() }
            .joinToString(", ")

        fun fromAddress(address: Address) =
            AddressDataModel(
                singleLineAddress = address.singleLineAddress,
                localCouncilId = address.localCouncil?.id,
                uprn = address.uprn,
                organisation = address.organisation,
                subBuilding = address.subBuilding,
                buildingName = address.buildingName,
                buildingNumber = address.buildingNumber,
                streetName = address.streetName,
                locality = address.locality,
                townName = address.townName,
                postcode = address.postcode,
                country = address.country,
                gss = address.gss,
                isInternational = address.isInternational,
            )
    }
}
