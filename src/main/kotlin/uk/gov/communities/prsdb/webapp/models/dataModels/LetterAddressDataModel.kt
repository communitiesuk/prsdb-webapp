package uk.gov.communities.prsdb.webapp.models.dataModels

data class LetterAddressDataModel(
    val addressLines: List<String>,
) {
    init {
        require(addressLines.size <= MAX_ADDRESS_LINES) {
            "Notify letter addresses cannot have more than $MAX_ADDRESS_LINES lines"
        }
    }

    // Notify takes the address as personalisation - see LetterNotificationService.sendLetter
    fun toPersonalisation(): Map<String, String> = addressLines.mapIndexed { index, line -> "address_line_${index + 1}" to line }.toMap()

    companion object {
        const val MAX_ADDRESS_LINES = 7

        fun fromNameAndAddress(
            name: String,
            address: AddressDataModel,
        ): LetterAddressDataModel {
            val addressLines = listOf(name) + address.toLetterAddressLines()
            // The postcode must stay on its own line, followed by the country on its own line for international addresses
            val finalLinesToKeepSeparate = if (address.isInternational) 2 else 1
            return LetterAddressDataModel(condenseToNotifyLineLimit(addressLines, finalLinesToKeepSeparate))
        }

        // Notify accepts at most seven address lines, so any overflow is joined into a single comma-separated line
        // just before the final lines that must stay separate
        private fun condenseToNotifyLineLimit(
            addressLines: List<String>,
            finalLinesToKeepSeparate: Int,
        ): List<String> {
            if (addressLines.size <= MAX_ADDRESS_LINES) {
                return addressLines
            }

            val leadingLinesToKeepSeparate = MAX_ADDRESS_LINES - finalLinesToKeepSeparate - 1
            val linesToCondense =
                addressLines
                    .drop(leadingLinesToKeepSeparate)
                    .dropLast(finalLinesToKeepSeparate)
            return addressLines.take(leadingLinesToKeepSeparate) +
                linesToCondense.joinToString(", ") +
                addressLines.takeLast(finalLinesToKeepSeparate)
        }
    }
}
