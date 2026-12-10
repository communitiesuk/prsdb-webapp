package uk.gov.communities.prsdb.webapp.controllers

import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.constraints.Min
import org.springframework.data.domain.Page
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.ui.Model
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestParam
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.AvailableWhenFeatureEnabled
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbController
import uk.gov.communities.prsdb.webapp.constants.ACT_AS_LANDLORD
import uk.gov.communities.prsdb.webapp.constants.LANDLORD_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.LOCAL_COUNCIL_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.PROPERTY_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.SEARCH_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.SYSTEM_OPERATOR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.enums.LicensingType
import uk.gov.communities.prsdb.webapp.controllers.LocalCouncilDashboardController.Companion.LOCAL_COUNCIL_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.controllers.SystemOperatorDashboardController.Companion.SYSTEM_OPERATOR_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.exceptions.RepositoryQueryTimeoutException
import uk.gov.communities.prsdb.webapp.helpers.URIQueryBuilder
import uk.gov.communities.prsdb.webapp.models.requestModels.searchModels.LandlordSearchRequestModel
import uk.gov.communities.prsdb.webapp.models.requestModels.searchModels.PropertySearchRequestModel
import uk.gov.communities.prsdb.webapp.models.viewModels.PaginationViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.filterPanelModels.LandlordFilterPanelViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.filterPanelModels.PropertyFilterPanelViewModel
import uk.gov.communities.prsdb.webapp.services.LandlordService
import uk.gov.communities.prsdb.webapp.services.PropertyOwnershipService
import java.security.Principal

enum class SearchRegisterViewType {
    LocalCouncilView,
    SystemOperatorView,
}

@PrsdbController
class SearchRegisterController(
    private val landlordService: LandlordService,
    private val propertyOwnershipService: PropertyOwnershipService,
) {
    @PreAuthorize("hasAnyRole('LOCAL_COUNCIL_USER', 'LOCAL_COUNCIL_ADMIN')")
    @GetMapping(SEARCH_LANDLORD_URL)
    fun searchForLandlords(
        model: Model,
        principal: Principal,
        httpServletRequest: HttpServletRequest,
        searchRequest: LandlordSearchRequestModel,
        @RequestParam(value = "page", required = false) @Min(1) page: Int = 1,
    ): String = renderLandlordSearch(SearchRegisterViewType.LocalCouncilView, model, principal, httpServletRequest, searchRequest, page)

    // TODO PDJB-2288: Remove the feature flag annotation when the ACT_AS_LANDLORD flag is removed
    @AvailableWhenFeatureEnabled(ACT_AS_LANDLORD)
    @PreAuthorize("hasRole('SYSTEM_OPERATOR')")
    @GetMapping(SYSTEM_OPERATOR_SEARCH_LANDLORD_URL)
    fun searchForLandlordsAsSystemOperator(
        model: Model,
        principal: Principal,
        httpServletRequest: HttpServletRequest,
        searchRequest: LandlordSearchRequestModel,
        @RequestParam(value = "page", required = false) @Min(1) page: Int = 1,
    ): String = renderLandlordSearch(SearchRegisterViewType.SystemOperatorView, model, principal, httpServletRequest, searchRequest, page)

    @PreAuthorize("hasAnyRole('LOCAL_COUNCIL_USER', 'LOCAL_COUNCIL_ADMIN')")
    @GetMapping(SEARCH_PROPERTY_URL)
    fun searchForProperties(
        model: Model,
        principal: Principal,
        httpServletRequest: HttpServletRequest,
        searchRequest: PropertySearchRequestModel,
        @RequestParam(value = "page", required = false) @Min(1) page: Int = 1,
    ): String = renderPropertySearch(SearchRegisterViewType.LocalCouncilView, model, principal, httpServletRequest, searchRequest, page)

    // TODO PDJB-2288: Remove the feature flag annotation when the ACT_AS_LANDLORD flag is removed
    @AvailableWhenFeatureEnabled(ACT_AS_LANDLORD)
    @PreAuthorize("hasRole('SYSTEM_OPERATOR')")
    @GetMapping(SYSTEM_OPERATOR_SEARCH_PROPERTY_URL)
    fun searchForPropertiesAsSystemOperator(
        model: Model,
        principal: Principal,
        httpServletRequest: HttpServletRequest,
        searchRequest: PropertySearchRequestModel,
        @RequestParam(value = "page", required = false) @Min(1) page: Int = 1,
    ): String = renderPropertySearch(SearchRegisterViewType.SystemOperatorView, model, principal, httpServletRequest, searchRequest, page)

    private fun renderLandlordSearch(
        viewType: SearchRegisterViewType,
        model: Model,
        principal: Principal,
        httpServletRequest: HttpServletRequest,
        searchRequest: LandlordSearchRequestModel,
        page: Int,
    ): String {
        if (searchRequest.searchTerm?.isBlank() == true) {
            return "redirect:landlord"
        }

        val isSystemOperatorView = viewType == SearchRegisterViewType.SystemOperatorView
        if (isSystemOperatorView) {
            // System operators always search every council, so ignore any requested council restriction
            searchRequest.restrictToLocalCouncil = null
        }

        model.addAttribute("searchRequest", searchRequest)
        model.addAttribute(
            "filterPanelViewModel",
            LandlordFilterPanelViewModel(searchRequest, httpServletRequest, includeLocalCouncilFilter = !isSystemOperatorView),
        )
        model.addAttribute("backURL", getDashboardUrl(viewType))

        if (searchRequest.searchTerm == null) {
            return "searchLandlord"
        }

        val pagedLandlordList =
            try {
                landlordService.searchForLandlords(
                    searchRequest.searchTerm!!,
                    principal.name,
                    searchRequest.restrictToLocalCouncil ?: false,
                    requestedPageIndex = page - 1,
                    isSystemOperatorView = isSystemOperatorView,
                )
            } catch (queryTimeoutException: RepositoryQueryTimeoutException) {
                println(queryTimeoutException.message)
                model.addAttribute("searchTimedOut", true)
                Page.empty()
            }

        if (isPageOutOfBounds(pagedLandlordList, page)) {
            return getRedirectForPageOutOfBounds(httpServletRequest)
        }

        model.addAttribute("searchResults", pagedLandlordList.content)
        model.addAttribute("paginationViewModel", PaginationViewModel(page, pagedLandlordList.totalPages, httpServletRequest))
        model.addAttribute(
            "propertySearchURL",
            if (isSystemOperatorView) SYSTEM_OPERATOR_SEARCH_PROPERTY_URL else SEARCH_PROPERTY_URL,
        )

        return "searchLandlord"
    }

    private fun renderPropertySearch(
        viewType: SearchRegisterViewType,
        model: Model,
        principal: Principal,
        httpServletRequest: HttpServletRequest,
        searchRequest: PropertySearchRequestModel,
        page: Int,
    ): String {
        if (searchRequest.searchTerm?.isBlank() == true) {
            return "redirect:property"
        }

        val isSystemOperatorView = viewType == SearchRegisterViewType.SystemOperatorView
        if (isSystemOperatorView) {
            // System operators always search every council, so ignore any requested council restriction
            searchRequest.restrictToLocalCouncil = null
        }

        model.addAttribute("searchRequest", searchRequest)
        model.addAttribute(
            "filterPanelViewModel",
            PropertyFilterPanelViewModel(searchRequest, httpServletRequest, includeLocalCouncilFilter = !isSystemOperatorView),
        )
        model.addAttribute("backURL", getDashboardUrl(viewType))

        if (searchRequest.searchTerm == null) {
            return "searchProperty"
        }

        val pagedSearchResults =
            try {
                propertyOwnershipService.searchForProperties(
                    searchRequest.searchTerm!!,
                    principal.name,
                    searchRequest.restrictToLocalCouncil ?: false,
                    searchRequest.restrictToLicenses ?: LicensingType.entries,
                    requestedPageIndex = page - 1,
                    isSystemOperatorView = isSystemOperatorView,
                )
            } catch (queryTimeoutException: RepositoryQueryTimeoutException) {
                println(queryTimeoutException.message)
                model.addAttribute("searchTimedOut", true)
                Page.empty()
            }

        if (isPageOutOfBounds(pagedSearchResults, page)) {
            return getRedirectForPageOutOfBounds(httpServletRequest)
        }

        model.addAttribute("searchResults", pagedSearchResults.content)
        model.addAttribute("paginationViewModel", PaginationViewModel(page, pagedSearchResults.totalPages, httpServletRequest))
        model.addAttribute("landlordSearchURL", if (isSystemOperatorView) SYSTEM_OPERATOR_SEARCH_LANDLORD_URL else "landlord")

        return "searchProperty"
    }

    private fun getDashboardUrl(viewType: SearchRegisterViewType) =
        when (viewType) {
            SearchRegisterViewType.LocalCouncilView -> LOCAL_COUNCIL_DASHBOARD_URL
            SearchRegisterViewType.SystemOperatorView -> SYSTEM_OPERATOR_DASHBOARD_URL
        }

    private fun isPageOutOfBounds(
        pagedList: Page<out Any>,
        page: Int,
    ) = pagedList.totalPages != 0 && pagedList.totalPages < page

    private fun getRedirectForPageOutOfBounds(httpServletRequest: HttpServletRequest) =
        "redirect:${
            URIQueryBuilder.fromHTTPServletRequest(httpServletRequest).removeParam("page").build().toUriString()
        }"

    companion object {
        const val SEARCH_ROUTE = "/$LOCAL_COUNCIL_PATH_SEGMENT/$SEARCH_PATH_SEGMENT"
        const val SEARCH_LANDLORD_URL = "$SEARCH_ROUTE/$LANDLORD_PATH_SEGMENT"
        const val SEARCH_PROPERTY_URL = "$SEARCH_ROUTE/$PROPERTY_PATH_SEGMENT"
        const val SYSTEM_OPERATOR_SEARCH_ROUTE = "/$SYSTEM_OPERATOR_PATH_SEGMENT/$SEARCH_PATH_SEGMENT"
        const val SYSTEM_OPERATOR_SEARCH_LANDLORD_URL = "$SYSTEM_OPERATOR_SEARCH_ROUTE/$LANDLORD_PATH_SEGMENT"
        const val SYSTEM_OPERATOR_SEARCH_PROPERTY_URL = "$SYSTEM_OPERATOR_SEARCH_ROUTE/$PROPERTY_PATH_SEGMENT"
    }
}
