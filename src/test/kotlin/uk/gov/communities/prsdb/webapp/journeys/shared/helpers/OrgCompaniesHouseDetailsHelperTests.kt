package uk.gov.communities.prsdb.webapp.journeys.shared.helpers

import kotlinx.datetime.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import uk.gov.communities.prsdb.webapp.constants.enums.GoverningBodyMemberType
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.states.OrgGovBodyMembersState
import uk.gov.communities.prsdb.webapp.journeys.landlordRegistration.stepConfig.OrgGovBodyMemberListStep
import uk.gov.communities.prsdb.webapp.journeys.shared.states.CheckYourAnswersJourneyState
import uk.gov.communities.prsdb.webapp.models.dataModels.AddressDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.GoverningBodyMemberDataModel

class OrgCompaniesHouseDetailsHelperTests {
    private val helper = OrgCompaniesHouseDetailsHelper()

    private lateinit var state: CheckYourAnswersJourneyState
    private lateinit var membersTask: OrgGovBodyMembersState

    @BeforeEach
    fun setUp() {
        val memberListStep = mock<OrgGovBodyMemberListStep> { on { urlPath } doReturn "organisation-governing-body-member-list" }
        state = mock { on { getCyaJourneyId(any()) } doReturn "cya-journey-id" }
        membersTask =
            mock {
                on { governingBodyMembersMap } doReturn mapOf(1 to member("Test Member", GoverningBodyMemberType.TRUSTEE))
                on { orgGovBodyMemberListStep } doReturn memberListStep
            }
    }

    @Test
    fun `getGovBodyMemberCards uses the role key as the title and shows a name row by default`() {
        val card = helper.getGovBodyMemberCards(state, membersTask).single()

        assertEquals("landlordDetails.org.governingBody.memberCardTitle.trustee", card.title)
        assertEquals(
            listOf("Test Member"),
            card.summaryList.filter { it.fieldHeading == "landlordDetails.org.governingBody.memberName" }.map { it.fieldValue },
        )
    }

    @Test
    fun `getGovBodyMemberCards uses the member name as the title and omits the name row when useMemberNameAsTitle is true`() {
        val card = helper.getGovBodyMemberCards(state, membersTask, useMemberNameAsTitle = true).single()

        assertEquals("Test Member", card.title)
        assertEquals(
            emptyList<Any?>(),
            card.summaryList.filter { it.fieldHeading == "landlordDetails.org.governingBody.memberName" },
        )
    }

    @Test
    fun `getGovBodyMemberCards shows the role row whether or not the name is the title`() {
        val roleHeading = "landlordDetails.org.governingBody.role"

        val defaultCard = helper.getGovBodyMemberCards(state, membersTask).single()
        val nameTitleCard = helper.getGovBodyMemberCards(state, membersTask, useMemberNameAsTitle = true).single()

        assertEquals(1, defaultCard.summaryList.count { it.fieldHeading == roleHeading })
        assertEquals(1, nameTitleCard.summaryList.count { it.fieldHeading == roleHeading })
    }

    @Test
    fun `getGovBodyMemberCards returns no cards when no governing body members have been provided`() {
        val emptyMembersTask = mock<OrgGovBodyMembersState> { on { governingBodyMembersMap } doReturn null }

        assertEquals(emptyList<Any>(), helper.getGovBodyMemberCards(state, emptyMembersTask))
        assertEquals(emptyList<Any>(), helper.getGovBodyMemberCards(state, emptyMembersTask, useMemberNameAsTitle = true))
    }

    private fun member(
        name: String,
        type: GoverningBodyMemberType,
    ) = GoverningBodyMemberDataModel(
        name = name,
        type = type,
        dateOfBirth = LocalDate(1980, 1, 1),
        address = AddressDataModel(singleLineAddress = "1 Test Street, London, SW1A 1AA"),
    )
}
