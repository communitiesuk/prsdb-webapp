package uk.gov.communities.prsdb.webapp.journeys.propertyRegistration

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mock
import org.mockito.junit.jupiter.MockitoExtension
import org.mockito.kotlin.whenever
import org.springframework.context.support.StaticMessageSource
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps.PropertyRegistrationCyaStep
import uk.gov.communities.prsdb.webapp.journeys.propertyRegistration.steps.PropertyRegistrationCyaStepConfig
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.SummaryLetterTextRenderer
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryCardViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryListRowViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.UploadedFileUrl
import java.time.LocalDate
import java.util.Locale

@ExtendWith(MockitoExtension::class)
class PropertyRegistrationCyaLetterTextHelperTests {
    @Mock
    private lateinit var mockState: PropertyRegistrationJourneyState

    @Mock
    private lateinit var mockCyaStepConfig: PropertyRegistrationCyaStepConfig

    private val messageSource =
        StaticMessageSource().apply {
            mapOf(
                "forms.checkPropertyAnswers.propertyDetails.heading" to "Property details",
                "forms.checkPropertyAnswers.jointLandlordsDetails.heading" to "Joint landlords",
                "propertyDetails.peopleResponsible.ownership.heading" to "Ownership",
                "forms.checkPropertyAnswers.peopleResponsibleForThisProperty.otherPeopleInOwnershipChain.heading" to
                    "Other people in the ownership chain",
                "forms.checkPropertyAnswers.peopleResponsibleForThisProperty.propertyManager.heading" to "Property manager",
                "registerProperty.taskList.aboutYourProperty.correspondence" to "Who the council should contact",
                "forms.checkPropertyAnswers.occupancy.heading" to "Occupancy",
                "forms.checkPropertyAnswers.lettingAgentDelegation.subheading" to "Who will provide these details",
                "forms.checkPropertyAnswers.lettingAgentDelegation.bodyText" to "We will ask your letting agent",
                "forms.checkPropertyAnswers.lettingAgentDelegation.unoccupiedBodyText" to "You will provide these later",
                "checkGasSafety.certSubHeading" to "Your gas safety certificate",
            ).forEach { (code, message) -> addMessage(code, Locale.getDefault(), message) }
        }

    private val helper = PropertyRegistrationCyaLetterTextHelper(SummaryLetterTextRenderer(messageSource))

    @Test
    fun `getLetterText renders every check your answers section in order for a non-delegated registration`() {
        // Arrange
        stubContent(
            aboutYourPropertyContent() +
                rentedOutContent() +
                mapOf(
                    "lettingAgentDelegation" to listOf(row("Who will provide the details?", "Me")),
                    "lettingAgentDelegationBodyText" to false,
                    "showLettingAgentDelegationUnoccupiedPanel" to false,
                ),
        )

        // Act
        val letterText = helper.getLetterText(mockState)

        // Assert
        val expectedDelegationText =
            """
            # Who will provide these details

            Who will provide the details? Me
            """.trimIndent()
        assertEquals("$EXPECTED_ABOUT_YOUR_PROPERTY_TEXT\n\n$expectedDelegationText\n\n$EXPECTED_RENTED_OUT_TEXT", letterText)
    }

    @Test
    fun `getLetterText shows the delegation body text and hides the rented out sections when delegated to a letting agent`() {
        // Arrange
        stubContent(
            aboutYourPropertyContent() +
                mapOf(
                    "lettingAgentDelegation" to
                        listOf(
                            row("Who will provide the details?", "Letting agent"),
                            row("Letting agent email", "agent@example.com"),
                        ),
                    "lettingAgentDelegationBodyText" to true,
                    "hideDelegatedSections" to true,
                ),
        )

        // Act
        val letterText = helper.getLetterText(mockState)

        // Assert
        val expectedDelegationText =
            """
            # Who will provide these details

            We will ask your letting agent

            Who will provide the details? Letting agent
            Letting agent email: agent@example.com
            """.trimIndent()
        assertEquals("$EXPECTED_ABOUT_YOUR_PROPERTY_TEXT\n\n$expectedDelegationText", letterText)
    }

    @Test
    fun `getLetterText shows the unoccupied delegation and tenancy text for an unoccupied property`() {
        // Arrange
        stubContent(
            aboutYourPropertyContent() +
                rentedOutContent() +
                mapOf(
                    "showLettingAgentDelegationUnoccupiedPanel" to true,
                    "rentedOutTenancyRows" to emptyList<SummaryListRowViewModel>(),
                    "tenancyUnoccupiedBodyTextKey" to "The property is unoccupied",
                ),
        )

        // Act
        val letterText = helper.getLetterText(mockState)

        // Assert
        assertThat(letterText).contains("# Who will provide these details\n\nYou will provide these later\n\n# Licensing")
        assertThat(letterText).endsWith("# Tenancy\n\nThe property is unoccupied")
    }

    @Test
    fun `getLetterText shows freeholder, superior landlord and property manager cards under their sub-headings`() {
        // Arrange
        stubContent(
            aboutYourPropertyContent() - "propertyManagerRows" +
                rentedOutContent() +
                mapOf(
                    "freeholdersHeadingKey" to "Freeholders",
                    "freeholdersCards" to listOf(card("Freeholder 1", row("Name", "Sarah Thompson"))),
                    "superiorLandlordsCards" to listOf(card("Superior landlord 1", row("Name", "Daniel Roberts"))),
                    "propertyManagerCards" to listOf(card("Prop Co", row("Email address", "manager@example.com"))),
                ),
        )

        // Act
        val letterText = helper.getLetterText(mockState)

        // Assert
        val expectedPeopleResponsibleText =
            """
            # People responsible

            Joint landlords
            Are there any joint landlords? No

            Ownership
            Ownership type: Freehold

            Freeholders
            Freeholder 1
            Name: Sarah Thompson

            Other people in the ownership chain
            Superior landlord 1
            Name: Daniel Roberts

            Property manager
            Prop Co
            Email address: manager@example.com

            # Who the council should contact
            """.trimIndent()
        assertThat(letterText).contains(expectedPeopleResponsibleText)
    }

    @Test
    fun `getLetterText shows the EPC texts and rows in order when there is no EPC card`() {
        // Arrange
        stubContent(
            aboutYourPropertyContent() +
                rentedOutContent() +
                mapOf(
                    "epcCardTitle" to null,
                    "epcExpiredTextKey" to "The EPC has expired",
                    "tenancyCheckRows" to listOf(row("Did the tenancy start before it expired?", "Yes")),
                    "lowRatingTextKey" to "The rating is low",
                    "exemptionReasonRows" to listOf(row("Exemption reason", "Listed building")),
                    "nonEpcRows" to listOf(row("Other EPC detail", "Provided")),
                    "epcInsetTextKey" to "Check the EPC register",
                ),
        )

        // Act
        val letterText = helper.getLetterText(mockState)

        // Assert
        val expectedEpcText =
            """
            # EPC

            The EPC has expired

            Did the tenancy start before it expired? Yes

            The rating is low

            Exemption reason: Listed building

            Other EPC detail: Provided

            Check the EPC register

            # Tenancy
            """.trimIndent()
        assertThat(letterText).contains(expectedEpcText)
    }

    private fun stubContent(content: Map<String, Any?>) {
        whenever(mockState.cyaStep).thenReturn(PropertyRegistrationCyaStep(mockCyaStepConfig))
        whenever(mockCyaStepConfig.getStepSpecificContent(mockState)).thenReturn(content)
    }

    private fun row(
        label: String,
        value: Any?,
    ) = SummaryListRowViewModel(label, value)

    private fun card(
        title: String,
        vararg rows: SummaryListRowViewModel,
    ) = SummaryCardViewModel(title = title, summaryList = rows.toList())

    private fun aboutYourPropertyContent() =
        mapOf<String, Any?>(
            "propertyDetails" to
                listOf(
                    row("Address", listOf("1 Example Road", "AB1 2CD")),
                    row("Property type", "Detached house"),
                ),
            "peopleResponsibleForThisPropertyHeadingKey" to "People responsible",
            "jointLandlordsRows" to listOf(row("Are there any joint landlords?", "No")),
            "ownershipRows" to listOf(row("Ownership type", "Freehold")),
            "propertyManagerRows" to listOf(row("Are you using a property manager?", "No")),
            "correspondenceRows" to listOf(row("Email address", "landlord@example.com")),
            "occupancyDetails" to listOf(row("Is the property occupied?", "Yes")),
            "rentedOutLicensingHeadingKey" to "Licensing",
            "rentedOutGasHeadingKey" to "Gas safety",
            "rentedOutElectricalHeadingKey" to "Electrical safety",
            "rentedOutEpcHeadingKey" to "EPC",
            "rentedOutTenancyHeadingKey" to "Tenancy",
        )

    private fun rentedOutContent() =
        mapOf<String, Any?>(
            "rentedOutLicensingRows" to listOf(row("Licence", "None")),
            "gasSupplyRows" to listOf(row("Is there a gas supply?", "Yes")),
            "gasCertRows" to
                listOf(
                    row("Issue date", LocalDate.of(2025, 3, 1)),
                    row("Your certificate", listOf(UploadedFileUrl("file.key", "gas.pdf"))),
                ),
            "gasInsetTextKey" to "Keep your certificate",
            "electricalRows" to listOf(row("Certificate type", "EICR")),
            "electricalInsetTextKey" to null,
            "epcCardTitle" to "Your EPC",
            "epcCardRows" to listOf(row("Energy rating", "C")),
            "epcExpiredTextKey" to null,
            "tenancyCheckRows" to emptyList<SummaryListRowViewModel>(),
            "lowRatingTextKey" to null,
            "exemptionReasonRows" to emptyList<SummaryListRowViewModel>(),
            "nonEpcRows" to emptyList<SummaryListRowViewModel>(),
            "epcInsetTextKey" to null,
            "rentedOutTenancyRows" to listOf(row("Households", 1)),
            "tenancyUnoccupiedBodyTextKey" to null,
        )

    companion object {
        private val EXPECTED_ABOUT_YOUR_PROPERTY_TEXT =
            """
            # Property details

            Address: 1 Example Road
            AB1 2CD
            Property type: Detached house

            # People responsible

            Joint landlords
            Are there any joint landlords? No

            Ownership
            Ownership type: Freehold

            Property manager
            Are you using a property manager? No

            # Who the council should contact

            Email address: landlord@example.com

            # Occupancy

            Is the property occupied? Yes
            """.trimIndent()

        private val EXPECTED_RENTED_OUT_TEXT =
            """
            # Licensing

            Licence: None

            # Gas safety

            Is there a gas supply? Yes

            Your gas safety certificate
            Issue date: 1 March 2025

            Keep your certificate

            # Electrical safety

            Certificate type: EICR

            # EPC

            Your EPC
            Energy rating: C

            # Tenancy

            Households: 1
            """.trimIndent()
    }
}
