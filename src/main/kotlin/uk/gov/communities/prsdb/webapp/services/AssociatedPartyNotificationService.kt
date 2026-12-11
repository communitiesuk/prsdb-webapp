package uk.gov.communities.prsdb.webapp.services

import org.springframework.beans.factory.annotation.Value
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.constants.ASSOCIATED_PARTY_PRIVACY_NOTICE_URL
import uk.gov.communities.prsdb.webapp.constants.enums.AssociatedPartyNotificationOutcome
import uk.gov.communities.prsdb.webapp.database.entity.PropertyOwnership
import uk.gov.communities.prsdb.webapp.exceptions.PrsdbWebException
import uk.gov.communities.prsdb.webapp.helpers.extensions.LandlordExtensions.Companion.getDisplayEmail
import uk.gov.communities.prsdb.webapp.models.dataModels.AddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.FreeholderDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.LetterAddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.PropertyManagerDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.SuperiorLandlordDataModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.EmailTemplateModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.FreeholderAddedToPropertyEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.PropertyManagerAddedToPropertyEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.SuperiorLandlordAddedToPropertyEmail
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.FreeholderAddedToPropertyLetter
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplateModel
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.SuperiorLandlordAddedToPropertyLetter

@PrsdbWebService
class AssociatedPartyNotificationService(
    private val emailNotificationService: EmailNotificationService<EmailTemplateModel>,
    private val letterNotificationService: LetterNotificationService<LetterTemplateModel>,
    @Value("\${gds.start-page-url}") private val gdsStartPageUrl: String,
) {
    fun sendNotificationToFreeholderAddedToProperty(
        freeholder: FreeholderDataModel,
        propertyOwnership: PropertyOwnership,
    ): AssociatedPartyNotificationOutcome {
        if (freeholder.suppressNotification) {
            return AssociatedPartyNotificationOutcome.NOT_SENT_IS_LANDLORD
        }

        return sendNotificationToAssociatedParty(
            name = freeholder.name,
            emailAddress = freeholder.email,
            postalAddress = freeholder.address,
            buildEmail = { buildFreeholderAddedToPropertyEmail(freeholder, propertyOwnership) },
            buildLetter = { buildFreeholderAddedToPropertyLetter(freeholder, propertyOwnership) },
        )
    }

    internal fun buildFreeholderAddedToPropertyLetter(
        freeholder: FreeholderDataModel,
        propertyOwnership: PropertyOwnership,
    ): FreeholderAddedToPropertyLetter =
        FreeholderAddedToPropertyLetter(
            freeholderName = freeholder.name.orEmpty(),
            propertyAddress = propertyOwnership.address.toMultiLineAddress(),
            landlords = landlordsRentingOutProperty(propertyOwnership),
            freeholderAddress = freeholder.address?.toMultiLineAddress().orEmpty(),
            privacyNoticeUrl = ASSOCIATED_PARTY_PRIVACY_NOTICE_LETTER_DISPLAY_URL,
        )

    private fun buildFreeholderAddedToPropertyEmail(
        freeholder: FreeholderDataModel,
        propertyOwnership: PropertyOwnership,
    ): FreeholderAddedToPropertyEmail =
        FreeholderAddedToPropertyEmail(
            freeholderName = freeholder.name.orEmpty(),
            freeholderEmail = freeholder.email.orEmpty(),
            propertyAddress = propertyOwnership.address.toMultiLineAddress(),
            landlords = landlordsRentingOutProperty(propertyOwnership),
            gdsStartPageUrl = gdsStartPageUrl,
            privacyNoticeUrl = ASSOCIATED_PARTY_PRIVACY_NOTICE_URL,
        )

    fun sendNotificationToSuperiorLandlordAddedToProperty(
        superiorLandlord: SuperiorLandlordDataModel,
        propertyOwnership: PropertyOwnership,
    ): AssociatedPartyNotificationOutcome =
        sendNotificationToAssociatedParty(
            name = superiorLandlord.name,
            emailAddress = superiorLandlord.email,
            postalAddress = superiorLandlord.address,
            buildEmail = { buildSuperiorLandlordAddedToPropertyEmail(superiorLandlord, propertyOwnership) },
            buildLetter = { buildSuperiorLandlordAddedToPropertyLetter(superiorLandlord, propertyOwnership) },
        )

    internal fun buildSuperiorLandlordAddedToPropertyLetter(
        superiorLandlord: SuperiorLandlordDataModel,
        propertyOwnership: PropertyOwnership,
    ): SuperiorLandlordAddedToPropertyLetter =
        SuperiorLandlordAddedToPropertyLetter(
            superiorLandlordName = superiorLandlord.name.orEmpty(),
            propertyAddress = propertyOwnership.address.toMultiLineAddress(),
            landlords = landlordsRentingOutProperty(propertyOwnership),
            superiorLandlordAddress = superiorLandlord.address?.toMultiLineAddress().orEmpty(),
            privacyNoticeUrl = ASSOCIATED_PARTY_PRIVACY_NOTICE_LETTER_DISPLAY_URL,
        )

    private fun buildSuperiorLandlordAddedToPropertyEmail(
        superiorLandlord: SuperiorLandlordDataModel,
        propertyOwnership: PropertyOwnership,
    ): SuperiorLandlordAddedToPropertyEmail =
        SuperiorLandlordAddedToPropertyEmail(
            superiorLandlordName = superiorLandlord.name.orEmpty(),
            superiorLandlordEmail = superiorLandlord.email.orEmpty(),
            propertyAddress = propertyOwnership.address.toMultiLineAddress(),
            landlords = landlordsRentingOutProperty(propertyOwnership),
            gdsStartPageUrl = gdsStartPageUrl,
            privacyNoticeUrl = ASSOCIATED_PARTY_PRIVACY_NOTICE_URL,
        )

    private fun landlordsRentingOutProperty(propertyOwnership: PropertyOwnership): List<String> =
        propertyOwnership.landlords.sortedBy { it.name }.map { landlord ->
            // TODO PDJB-1952: Decide what contact details to include when a landlord has no email.
            landlord.getDisplayEmail()?.let { "${landlord.name} ($it)" } ?: landlord.name
        }

    fun sendNotificationToPropertyManagerAddedToProperty(
        propertyManager: PropertyManagerDataModel,
        propertyOwnership: PropertyOwnership,
    ) {
        emailNotificationService.sendEmail(
            propertyManager.email,
            buildPropertyManagerAddedToPropertyEmail(propertyManager, propertyOwnership),
        )
    }

    internal fun buildPropertyManagerAddedToPropertyEmail(
        propertyManager: PropertyManagerDataModel,
        propertyOwnership: PropertyOwnership,
    ): PropertyManagerAddedToPropertyEmail =
        PropertyManagerAddedToPropertyEmail(
            propertyManagerName = propertyManager.name,
            propertyManagerEmail = propertyManager.email,
            propertyAddress = propertyOwnership.address.toMultiLineAddress(),
            landlords = landlordsRentingOutProperty(propertyOwnership),
            gdsStartPageUrl = gdsStartPageUrl,
            privacyNoticeUrl = ASSOCIATED_PARTY_PRIVACY_NOTICE_URL,
        )

    internal fun sendNotificationToAssociatedParty(
        name: String?,
        emailAddress: String?,
        postalAddress: AddressDataModel?,
        buildEmail: () -> EmailTemplateModel,
        buildLetter: () -> LetterTemplateModel,
    ): AssociatedPartyNotificationOutcome {
        if (name.isNullOrBlank()) {
            return AssociatedPartyNotificationOutcome.NOT_SENT_FULLY_REDACTED
        }

        if (!emailAddress.isNullOrBlank() && postalAddress != null) {
            throw PrsdbWebException("Associated party has both an email address and a postal address")
        }

        if (!emailAddress.isNullOrBlank()) {
            emailNotificationService.sendEmail(emailAddress, buildEmail())
            return AssociatedPartyNotificationOutcome.EMAIL_SENT
        }

        if (postalAddress != null) {
            letterNotificationService.sendLetter(letterAddress(name, postalAddress), buildLetter())
            return AssociatedPartyNotificationOutcome.LETTER_SENT
        }

        throw PrsdbWebException("Associated party has a name but no email address or postal address")
    }

    private fun letterAddress(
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
        if (addressLines.size <= LetterAddressDataModel.MAX_ADDRESS_LINES) {
            return addressLines
        }

        val leadingLinesToKeepSeparate = LetterAddressDataModel.MAX_ADDRESS_LINES - finalLinesToKeepSeparate - 1
        val linesToCondense =
            addressLines
                .drop(leadingLinesToKeepSeparate)
                .dropLast(finalLinesToKeepSeparate)
        return addressLines.take(leadingLinesToKeepSeparate) +
            linesToCondense.joinToString(", ") +
            addressLines.takeLast(finalLinesToKeepSeparate)
    }

    companion object {
        // Printed letters show the URL without the scheme and "www." so it's easier to type
        private val ASSOCIATED_PARTY_PRIVACY_NOTICE_LETTER_DISPLAY_URL =
            ASSOCIATED_PARTY_PRIVACY_NOTICE_URL.removePrefix("https://www.")
    }
}
