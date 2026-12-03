package uk.gov.communities.prsdb.webapp.models.viewModels.filterPanelModels

import jakarta.servlet.http.HttpServletRequest
import uk.gov.communities.prsdb.webapp.models.requestModels.searchModels.LandlordSearchRequestModel
import uk.gov.communities.prsdb.webapp.models.viewModels.formModels.CheckboxButtonViewModel

class LandlordFilterPanelViewModel(
    searchRequestModel: LandlordSearchRequestModel,
    httpServletRequest: HttpServletRequest,
    includeLocalCouncilFilter: Boolean = true,
) : FilterPanelViewModel(
        filters =
            listOfNotNull(
                FilterViewModel(
                    headingMsgKey = "landlordSearch.filter.localCouncil.heading",
                    searchRequestProperty = "restrictToLocalCouncil",
                    options = listOf(CheckboxButtonViewModel(value = true, labelMsgKey = "landlordSearch.filter.localCouncil.label")),
                ).takeIf { includeLocalCouncilFilter },
            ),
        searchRequestModel = searchRequestModel,
        httpServletRequest = httpServletRequest,
    )
