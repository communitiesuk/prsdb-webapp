package uk.gov.communities.prsdb.webapp.controllers

import org.hamcrest.Matchers.contains
import org.hamcrest.Matchers.empty
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.hasProperty
import org.mockito.kotlin.eq
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.get
import org.springframework.web.context.WebApplicationContext
import uk.gov.communities.prsdb.webapp.config.security.DefaultSecurityConfig.Companion.NUL_CHARACTER
import uk.gov.communities.prsdb.webapp.constants.MAX_ENTRIES_IN_LANDLORDS_SEARCH_PAGE
import uk.gov.communities.prsdb.webapp.constants.MAX_ENTRIES_IN_PROPERTIES_SEARCH_PAGE
import uk.gov.communities.prsdb.webapp.constants.enums.LicensingType
import uk.gov.communities.prsdb.webapp.controllers.SystemOperatorDashboardController.Companion.SYSTEM_OPERATOR_DASHBOARD_URL
import uk.gov.communities.prsdb.webapp.exceptions.RepositoryQueryTimeoutException
import uk.gov.communities.prsdb.webapp.models.viewModels.filterPanelModels.FilterPanelViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.filterPanelModels.FilterViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.searchResultModels.LandlordSearchResultViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.searchResultModels.PropertySearchResultViewModel
import uk.gov.communities.prsdb.webapp.services.LandlordService
import uk.gov.communities.prsdb.webapp.services.PropertyOwnershipService
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData
import kotlin.test.Test

@WebMvcTest(SearchRegisterController::class)
class SearchRegisterControllerTests(
    @Autowired val webContext: WebApplicationContext,
) : ControllerTest(webContext) {
    @MockitoBean
    private lateinit var landlordService: LandlordService

    @MockitoBean
    private lateinit var propertyOwnershipService: PropertyOwnershipService

    @Test
    fun `SearchRegisterController returns a redirect for unauthenticated user`() {
        mvc.get(SearchRegisterController.SEARCH_LANDLORD_URL).andExpect {
            status { is3xxRedirection() }
        }
    }

    @Test
    @WithMockUser
    fun `SearchRegisterController returns 403 for unauthorized user`() {
        mvc
            .get(SearchRegisterController.SEARCH_LANDLORD_URL)
            .andExpect {
                status { isForbidden() }
            }
    }

    @Test
    @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
    fun `SearchRegisterController returns 200 for authorized user`() {
        mvc
            .get(SearchRegisterController.SEARCH_LANDLORD_URL)
            .andExpect {
                status { isOk() }
            }
    }

    @Test
    @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
    fun `searchForLandlords returns 200 for a valid page request`() {
        whenever(landlordService.searchForLandlords("PRSDB", "user", requestedPageIndex = 1))
            .thenReturn(
                PageImpl(
                    listOf(
                        LandlordSearchResultViewModel(
                            123.toLong(),
                            "Test name",
                            "L-123ABC",
                            "1 Street Address",
                            "test@example.com",
                            "01223 123456",
                            "/landlord/123/details",
                            0,
                        ),
                    ),
                    PageRequest.of(
                        1,
                        MAX_ENTRIES_IN_LANDLORDS_SEARCH_PAGE,
                    ),
                    2,
                ),
            )

        mvc.get("${SearchRegisterController.SEARCH_LANDLORD_URL}?searchTerm=PRSDB&page=2").andExpect {
            status { isOk() }
        }
    }

    @Test
    @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
    fun `searchForLandlords returns 200 for a valid page request that times out`() {
        whenever(
            landlordService.searchForLandlords("PRSDB", "user"),
        ).thenThrow(RepositoryQueryTimeoutException("Query timed out"))

        mvc.get("${SearchRegisterController.SEARCH_LANDLORD_URL}?searchTerm=PRSDB").andExpect {
            status { isOk() }
            model { attribute("searchTimedOut", true) }
        }
    }

    @Test
    @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
    fun `searchForLandlords returns 404 if the requested page number is less than 1`() {
        mvc.get("${SearchRegisterController.SEARCH_LANDLORD_URL}?searchTerm=PRSDB&page=0").andExpect {
            status { isNotFound() }
        }
    }

    @Test
    @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
    fun `searchForLandlords redirects if the requested page number is more than the total pages`() {
        whenever(landlordService.searchForLandlords("PRSDB", "user", requestedPageIndex = 2))
            .thenReturn(
                PageImpl(
                    emptyList<LandlordSearchResultViewModel>(),
                    PageRequest.of(
                        2,
                        MAX_ENTRIES_IN_LANDLORDS_SEARCH_PAGE,
                    ),
                    1,
                ),
            )

        mvc.get("${SearchRegisterController.SEARCH_LANDLORD_URL}?searchTerm=PRSDB&page=3").andExpect {
            status { is3xxRedirection() }
        }
    }

    @Test
    @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
    fun `searchForProperties returns 200 for a valid page request`() {
        whenever(
            propertyOwnershipService.searchForProperties(
                searchTerm = "PRSDB",
                localCouncilBaseUserId = "user",
                requestedPageIndex = 1,
            ),
        ).thenReturn(
            PageImpl(
                listOf(PropertySearchResultViewModel.fromPropertyOwnership(MockLandlordData.createPropertyOwnership())),
                PageRequest.of(1, MAX_ENTRIES_IN_PROPERTIES_SEARCH_PAGE),
                2,
            ),
        )

        mvc.get("${SearchRegisterController.SEARCH_PROPERTY_URL}?searchTerm=PRSDB&page=2").andExpect {
            status { isOk() }
        }
    }

    @Test
    @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
    fun `searchForProperties returns 200 for a valid page request that times out`() {
        whenever(
            propertyOwnershipService.searchForProperties("PRSDB", "user"),
        ).thenThrow(RepositoryQueryTimeoutException("Query timed out"))

        mvc.get("${SearchRegisterController.SEARCH_PROPERTY_URL}?searchTerm=PRSDB").andExpect {
            status { isOk() }
            model { attribute("searchTimedOut", true) }
        }
    }

    @Test
    @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
    fun `searchForProperties returns 404 if the requested page number is less than 1`() {
        mvc.get("${SearchRegisterController.SEARCH_PROPERTY_URL}?searchTerm=PRSDB&page=0").andExpect {
            status { isNotFound() }
        }
    }

    @Test
    @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
    fun `searchForProperties redirects if the requested page number is more than the total pages`() {
        whenever(
            propertyOwnershipService.searchForProperties(
                searchTerm = "PRSDB",
                localCouncilBaseUserId = "user",
                requestedPageIndex = 2,
            ),
        ).thenReturn(
            PageImpl(
                emptyList<PropertySearchResultViewModel>(),
                PageRequest.of(2, MAX_ENTRIES_IN_LANDLORDS_SEARCH_PAGE),
                1,
            ),
        )

        mvc.get("${SearchRegisterController.SEARCH_PROPERTY_URL}?searchTerm=PRSDB&page=3").andExpect {
            status { is3xxRedirection() }
        }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `system operator landlord search returns 200 for a system operator`() {
        mvc.get(SearchRegisterController.SYSTEM_OPERATOR_SEARCH_LANDLORD_URL).andExpect {
            status { isOk() }
            view { name("searchLandlord") }
            model {
                attribute("backURL", SYSTEM_OPERATOR_DASHBOARD_URL)
                attribute("filterPanelViewModel", hasProperty<FilterPanelViewModel>("filters", empty<Any>()))
            }
        }
    }

    @Test
    @WithMockUser(roles = ["LOCAL_COUNCIL_USER", "LOCAL_COUNCIL_ADMIN"])
    fun `system operator landlord search returns 403 for a local council user`() {
        mvc.get(SearchRegisterController.SYSTEM_OPERATOR_SEARCH_LANDLORD_URL).andExpect {
            status { isForbidden() }
        }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `local council landlord search returns 403 for a system operator`() {
        mvc.get(SearchRegisterController.SEARCH_LANDLORD_URL).andExpect {
            status { isForbidden() }
        }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"], username = "user")
    fun `system operator landlord search searches all councils with system operator links even if restrictToLocalCouncil is requested`() {
        whenever(
            landlordService.searchForLandlords(
                "PRSDB",
                "user",
                restrictToLocalCouncil = false,
                requestedPageIndex = 0,
                isSystemOperatorView = true,
            ),
        ).thenReturn(Page.empty())

        mvc
            .get("${SearchRegisterController.SYSTEM_OPERATOR_SEARCH_LANDLORD_URL}?searchTerm=PRSDB&restrictToLocalCouncil=true")
            .andExpect {
                status { isOk() }
                model { attribute("propertySearchURL", SearchRegisterController.SYSTEM_OPERATOR_SEARCH_PROPERTY_URL) }
            }

        verify(landlordService).searchForLandlords(
            eq("PRSDB"),
            eq("user"),
            eq(false),
            eq(0),
            eq(MAX_ENTRIES_IN_LANDLORDS_SEARCH_PAGE),
            eq(true),
        )
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `system operator landlord search redirects to the same route when the search term is blank`() {
        mvc.get("${SearchRegisterController.SYSTEM_OPERATOR_SEARCH_LANDLORD_URL}?searchTerm=").andExpect {
            status { is3xxRedirection() }
            redirectedUrl("landlord")
        }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"], username = "user")
    fun `system operator landlord search returns 404 for a page index less than 1`() {
        mvc.get("${SearchRegisterController.SYSTEM_OPERATOR_SEARCH_LANDLORD_URL}?searchTerm=PRSDB&page=0").andExpect {
            status { isNotFound() }
        }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `system operator property search returns 200 for a system operator without the council filter`() {
        mvc.get(SearchRegisterController.SYSTEM_OPERATOR_SEARCH_PROPERTY_URL).andExpect {
            status { isOk() }
            view { name("searchProperty") }
            model {
                attribute("backURL", SYSTEM_OPERATOR_DASHBOARD_URL)
                attribute(
                    "filterPanelViewModel",
                    hasProperty<FilterPanelViewModel>(
                        "filters",
                        contains(hasProperty<FilterViewModel>("searchRequestProperty", equalTo("restrictToLicenses"))),
                    ),
                )
            }
        }
    }

    @Test
    @WithMockUser(roles = ["LOCAL_COUNCIL_USER", "LOCAL_COUNCIL_ADMIN"])
    fun `system operator property search returns 403 for a local council user`() {
        mvc.get(SearchRegisterController.SYSTEM_OPERATOR_SEARCH_PROPERTY_URL).andExpect {
            status { isForbidden() }
        }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `local council property search returns 403 for a system operator`() {
        mvc.get(SearchRegisterController.SEARCH_PROPERTY_URL).andExpect {
            status { isForbidden() }
        }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"], username = "user")
    fun `system operator property search searches all councils with system operator links even if restrictToLocalCouncil is requested`() {
        whenever(
            propertyOwnershipService.searchForProperties(
                "PRSDB",
                "user",
                restrictToLocalCouncil = false,
                requestedPageIndex = 0,
                isSystemOperatorView = true,
            ),
        ).thenReturn(Page.empty())

        mvc
            .get("${SearchRegisterController.SYSTEM_OPERATOR_SEARCH_PROPERTY_URL}?searchTerm=PRSDB&restrictToLocalCouncil=true")
            .andExpect {
                status { isOk() }
                model { attribute("landlordSearchURL", SearchRegisterController.SYSTEM_OPERATOR_SEARCH_LANDLORD_URL) }
            }

        verify(propertyOwnershipService).searchForProperties(
            eq("PRSDB"),
            eq("user"),
            eq(false),
            eq(LicensingType.entries),
            eq(0),
            eq(MAX_ENTRIES_IN_PROPERTIES_SEARCH_PAGE),
            eq(true),
        )
    }

    @Test
    @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
    fun `searchForLandlords returns 400 when the search term contains a NUL character`() {
        mvc.get(SearchRegisterController.SEARCH_LANDLORD_URL) { param("searchTerm", "a\u0000b") }.andExpect {
            status { isBadRequest() }
        }
    }

    @Test
    @WithMockUser(roles = ["LOCAL_COUNCIL_USER"])
    fun `searchForProperties returns 400 when the search term contains a NUL character`() {
        mvc.get(SearchRegisterController.SEARCH_PROPERTY_URL) { param("searchTerm", "a${NUL_CHARACTER}0b") }.andExpect {
            status { isBadRequest() }
        }
    }
}
