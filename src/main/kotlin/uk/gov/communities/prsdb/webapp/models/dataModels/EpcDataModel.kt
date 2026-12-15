package uk.gov.communities.prsdb.webapp.models.dataModels

import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import kotlinx.serialization.Serializable
import org.json.JSONObject
import uk.gov.communities.prsdb.webapp.constants.EPC_ACCEPTABLE_RATING_RANGE
import uk.gov.communities.prsdb.webapp.helpers.CertificateExpiryHelper
import java.util.Locale

@Serializable
data class EpcDataModel(
    val certificateNumber: String,
    val singleLineAddress: String,
    val energyRating: String,
    val expiryDate: LocalDate,
    val latestCertificateNumberForThisProperty: String? = null,
) {
    val energyRatingUppercase: String
        get() = energyRating.uppercase(Locale.getDefault())

    val expiryDateAsJavaLocalDate: java.time.LocalDate
        get() = expiryDate.toJavaLocalDate()

    // Address lines for the address returned by the EPC register (not an address from our database).
    // Relies on singleLineAddress being built from the EPC response's address fields in fromJsonObject.
    val addressLines: List<String>
        get() = singleLineAddress.split(", ")

    fun isLatestCertificateForThisProperty() =
        certificateNumber == latestCertificateNumberForThisProperty ||
            latestCertificateNumberForThisProperty == null

    fun isPastExpiryDate(): Boolean = CertificateExpiryHelper.isEpcExpiryDateExpired(expiryDateAsJavaLocalDate)

    fun isEnergyRatingEOrBetter(): Boolean = energyRatingUppercase in EPC_ACCEPTABLE_RATING_RANGE

    companion object {
        fun parseCertificateNumberOrNull(certificateNumber: String): String? {
            val certNumberNoHyphens = certificateNumber.replace("-", "")
            if (!(certNumberNoHyphens.all { it.isDigit() }) || certNumberNoHyphens.length != 20) {
                // Certificate number should be of the form XXXX-XXXX-XXXX-XXXX-XXXX
                return null
            }

            return certNumberNoHyphens
                .chunked(4)
                .joinToString("-")
        }

        fun fromJsonObject(jsonResponse: JSONObject): EpcDataModel {
            val epcData = jsonResponse.getJSONObject("data")
            val epcDataAddress = epcData.getJSONObject("address")
            val singleLineAddress =
                AddressDataModel.manualAddressDataToSingleLineAddress(
                    addressLineOne = epcDataAddress.getString("addressLine1"),
                    townOrCity = epcDataAddress.getString("town"),
                    postcode = epcDataAddress.getString("postcode"),
                    addressLineTwo = epcDataAddress.optString("addressLine2"),
                )

            return EpcDataModel(
                certificateNumber = epcData.getString("epcRrn"),
                singleLineAddress = singleLineAddress,
                energyRating = epcData.getString("currentEnergyEfficiencyBand"),
                expiryDate = LocalDate.parse(epcData.getString("expiryDate")),
                latestCertificateNumberForThisProperty = epcData.getString("latestEpcRrnForAddress"),
            )
        }
    }
}
