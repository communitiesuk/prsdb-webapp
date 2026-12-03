package uk.gov.communities.prsdb.webapp.models.viewModels.filterPanelModels

import org.junit.jupiter.api.Test
import org.springframework.mock.web.MockHttpServletRequest
import uk.gov.communities.prsdb.webapp.models.requestModels.searchModels.LandlordSearchRequestModel
import kotlin.test.assertEquals

class LandlordFilterPanelViewModelTests {
    @Test
    fun `includes the local council filter by default`() {
        val viewModel = LandlordFilterPanelViewModel(LandlordSearchRequestModel(), MockHttpServletRequest())

        assertEquals(listOf("restrictToLocalCouncil"), viewModel.filters.map { it.searchRequestProperty })
    }

    @Test
    fun `has no filters when includeLocalCouncilFilter is false`() {
        val viewModel =
            LandlordFilterPanelViewModel(LandlordSearchRequestModel(), MockHttpServletRequest(), includeLocalCouncilFilter = false)

        assertEquals(emptyList(), viewModel.filters)
    }
}
