package uk.gov.communities.prsdb.webapp.models.viewModels.filterPanelModels

import org.junit.jupiter.api.Test
import org.springframework.mock.web.MockHttpServletRequest
import uk.gov.communities.prsdb.webapp.models.requestModels.searchModels.PropertySearchRequestModel
import kotlin.test.assertEquals

class PropertyFilterPanelViewModelTests {
    @Test
    fun `includes the local council and licence filters by default`() {
        val viewModel = PropertyFilterPanelViewModel(PropertySearchRequestModel(), MockHttpServletRequest())

        assertEquals(
            listOf("restrictToLocalCouncil", "restrictToLicenses"),
            viewModel.filters.map { it.searchRequestProperty },
        )
    }

    @Test
    fun `only has the licence filter when includeLocalCouncilFilter is false`() {
        val viewModel =
            PropertyFilterPanelViewModel(PropertySearchRequestModel(), MockHttpServletRequest(), includeLocalCouncilFilter = false)

        assertEquals(listOf("restrictToLicenses"), viewModel.filters.map { it.searchRequestProperty })
    }
}
