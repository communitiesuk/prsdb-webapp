package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.kotlin.whenever
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean
import uk.gov.communities.prsdb.webapp.constants.enums.LicensingType
import uk.gov.communities.prsdb.webapp.controllers.SearchRegisterController
import uk.gov.communities.prsdb.webapp.exceptions.RepositoryQueryTimeoutException
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BaseComponent.Companion.assertThat
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.LocalCouncilDashboardPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.LocalCouncilViewLandlordDetailsPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.PropertyDetailsPageLocalCouncilView
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.PropertyDetailsPageSystemOperatorView
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.SearchLandlordRegisterPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.SearchLandlordRegisterPage.Companion.ADDRESS_COL_INDEX
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.SearchLandlordRegisterPage.Companion.CONTACT_INFO_COL_INDEX
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.SearchLandlordRegisterPage.Companion.LANDLORD_COL_INDEX
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.SearchLandlordRegisterPage.Companion.LISTED_PROPERTY_COL_INDEX
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.SearchPropertyRegisterPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.SearchPropertyRegisterPage.Companion.LOCAL_COUNCIL_COL_INDEX
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.SearchPropertyRegisterPage.Companion.PROPERTY_COL_INDEX
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.SearchPropertyRegisterPage.Companion.REG_NUM_COL_INDEX
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.SystemOperatorDashboardPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.SystemOperatorSearchLandlordRegisterPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.SystemOperatorSearchPropertyRegisterPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.SystemOperatorViewLandlordDetailsPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage.Companion.assertPageIs
import uk.gov.communities.prsdb.webapp.services.LandlordService
import uk.gov.communities.prsdb.webapp.services.PropertyOwnershipService
import kotlin.collections.mapOf
import kotlin.test.assertContains
import kotlin.test.assertTrue

class SearchRegisterTests : IntegrationTestWithImmutableData("data-search.sql") {
    @MockitoSpyBean
    private lateinit var landlordService: LandlordService

    @MockitoSpyBean
    private lateinit var propertyOwnershipService: PropertyOwnershipService

    private val localCouncilUserBaseId = "ia-mock-user-12345"

    @Nested
    inner class LandlordSearchTests {
        @Test
        fun `results table does not show before search has been requested`() {
            val searchLandlordRegisterPage = navigator.goToLandlordSearchPage()

            assertThat(searchLandlordRegisterPage.resultTable).isHidden()
        }

        @Test
        fun `results table does not show when blank search term requested`() {
            val searchLandlordRegisterPage = navigator.goToLandlordSearchPage()
            searchLandlordRegisterPage.searchBar.search("")

            assertThat(searchLandlordRegisterPage.resultTable).isHidden()
        }

        @Test
        fun `results table shows after (LRN) search has been requested`() {
            val searchLandlordRegisterPage = navigator.goToLandlordSearchPage()
            searchLandlordRegisterPage.searchBar.search("L-CKSQ-3SX9")
            val resultTable = searchLandlordRegisterPage.resultTable

            assertThat(resultTable.headerRow.getCell(LANDLORD_COL_INDEX)).containsText("Landlord")
            assertThat(resultTable.getCell(0, LANDLORD_COL_INDEX)).containsText("Alexander Smith\nL-CKSQ-3SX9")

            assertThat(resultTable.headerRow.getCell(ADDRESS_COL_INDEX)).containsText("Contact address")
            assertThat(resultTable.getCell(0, ADDRESS_COL_INDEX)).containsText("1 Fictional Road")

            assertThat(resultTable.headerRow.getCell(CONTACT_INFO_COL_INDEX)).containsText("Contact information")
            assertThat(
                resultTable.getCell(0, CONTACT_INFO_COL_INDEX),
            ).containsText("7111111111\nalex.surname@example.com")

            assertThat(resultTable.headerRow.getCell(LISTED_PROPERTY_COL_INDEX)).containsText("Listed properties")
            assertThat(resultTable.getCell(0, LISTED_PROPERTY_COL_INDEX)).containsText("30")

            assertTrue(searchLandlordRegisterPage.noResultErrorMessage.isHidden)
        }

        @Test
        fun `landlord search shows a blank for a missing email`() {
            val searchLandlordRegisterPage = navigator.goToLandlordSearchPage()
            searchLandlordRegisterPage.searchBar.search("Landlord Without Email")

            assertEquals(
                "7111111111",
                searchLandlordRegisterPage.resultTable
                    .getCell(0, CONTACT_INFO_COL_INDEX)
                    .text
                    .trim(),
            )
        }

        @Test
        fun `fuzzy search functionality produces table of matching results in expected order`() {
            val searchLandlordRegisterPage = navigator.goToLandlordSearchPage()
            searchLandlordRegisterPage.searchBar.search("Alex")
            val resultTable = searchLandlordRegisterPage.resultTable

            assertThat(resultTable.getCell(0, LANDLORD_COL_INDEX)).containsText("Alexander Smith")
            assertThat(resultTable.getCell(1, LANDLORD_COL_INDEX)).containsText("Alexandra Davies")
            assertThat(resultTable.getCell(2, LANDLORD_COL_INDEX)).containsText("Evan Alenandrescu")
        }

        @Test
        fun `landlord link goes to landlord details page`(page: Page) {
            val searchLandlordRegisterPage = navigator.goToLandlordSearchPage()
            searchLandlordRegisterPage.searchBar.search("L-CKSQ-3SX9")
            searchLandlordRegisterPage.getLandlordLink(rowIndex = 0).clickAndWait()

            assertPageIs(page, LocalCouncilViewLandlordDetailsPage::class, mapOf("id" to "1"))
        }

        @Test
        fun `error shows if search has no results`() {
            val searchLandlordRegisterPage = navigator.goToLandlordSearchPage()
            searchLandlordRegisterPage.searchBar.search("non-matching searchTerm")

            assertContains(searchLandlordRegisterPage.errorMessageText!!, "No landlord record found")
        }

        @Test
        fun `error shows if search times out`(page: Page) {
            whenever(
                landlordService.searchForLandlords("any term", localCouncilUserBaseId),
            ).thenThrow(RepositoryQueryTimeoutException("Query timed out"))

            val searchLandlordRegisterPage = navigator.goToLandlordSearchPage()
            searchLandlordRegisterPage.searchBar.search("any term")
            assertThat(searchLandlordRegisterPage.noResultErrorMessage).containsText("The search took too long to complete.")
        }

        @Test
        fun `property search link shows if search has no results`(page: Page) {
            val searchLandlordRegisterPage = navigator.goToLandlordSearchPage()
            searchLandlordRegisterPage.searchBar.search("non-matching searchTerm")
            searchLandlordRegisterPage.getPropertySearchLink().clickAndWait()

            assertPageIs(page, SearchPropertyRegisterPage::class)
        }

        @Test
        fun `pagination component does not show if there is only one page of results`(page: Page) {
            val searchLandlordRegisterPage = navigator.goToLandlordSearchPage()
            searchLandlordRegisterPage.searchBar.search("Alex")

            assertThat(searchLandlordRegisterPage.paginationComponent).isHidden()
        }

        @Test
        fun `pagination links lead to the intended pages`(page: Page) {
            val searchLandlordRegisterPage = navigator.goToLandlordSearchPage()
            searchLandlordRegisterPage.searchBar.search("PRSDB")

            searchLandlordRegisterPage.paginationComponent.nextLink.clickAndWait()
            assertContains(page.url(), "page=2")
            val nextPage = assertPageIs(page, SearchLandlordRegisterPage::class)

            nextPage.paginationComponent.previousLink.clickAndWait()
            assertContains(page.url(), "page=1")
            val previousPage = assertPageIs(page, SearchLandlordRegisterPage::class)

            previousPage.paginationComponent.getPageNumberLink(2).clickAndWait()
            assertContains(page.url(), "page=2")
            assertPageIs(page, SearchLandlordRegisterPage::class)
        }

        @Test
        fun `filter panel can be toggled and used to refine search results`(page: Page) {
            val searchLandlordRegisterPage = navigator.goToLandlordSearchPage()
            searchLandlordRegisterPage.searchBar.search("Alex")

            val filter = searchLandlordRegisterPage.filterPanel

            // Toggle filter
            filter.closeFilterPanelButton.clickAndWait()
            assertThat(filter.panel).isHidden()

            filter.showFilterPanelButton.clickAndWait()
            assertThat(filter.panel).isVisible()

            // Apply LA filter
            val localCouncilFilter = filter.getFilterCheckboxes("Show landlords operating in my council")
            localCouncilFilter.checkCheckbox("true")
            filter.clickApplyFiltersButton()

            val localCouncilFilterSelectedHeadingText = filter.selectedHeadings.first().innerText()
            assertContains(localCouncilFilterSelectedHeadingText, "Show landlords operating in my council")
            val resultTable = searchLandlordRegisterPage.resultTable
            assertEquals(1, resultTable.rows.count())

            // Remove LA filter
            filter.getRemoveFilterTag("Landlords in my council").clickAndWait()
            assertThat(filter.selectedHeadings).hasCount(0)
            assertThat(resultTable.rows).not().hasCount(0)

            // Clear all filters
            localCouncilFilter.checkCheckbox("true")
            filter.clickApplyFiltersButton()

            filter.clearFiltersLink.clickAndWait()
            assertThat(filter.clearFiltersLink).isHidden()
            assertThat(filter.noFiltersSelectedTextNode).isVisible()
            assertThat(resultTable.rows).not().hasCount(0)
        }

        @Test
        fun `selected filters persist across searches`(page: Page) {
            // Search
            val searchLandlordRegisterPage = navigator.goToLandlordSearchPage()
            searchLandlordRegisterPage.searchBar.search("Alex")

            // Apply LA filter
            val filter = searchLandlordRegisterPage.filterPanel
            val localCouncilFilter = filter.getFilterCheckboxes("Show landlords operating in my council")
            localCouncilFilter.checkCheckbox("true")
            filter.clickApplyFiltersButton()

            // Search again
            searchLandlordRegisterPage.searchBar.search("PRSD")
            assertThat(filter.getRemoveFilterTag("Landlords in my council")).isVisible()
        }

        @Test
        fun `Back link returns to the LocalCouncil dashboard page`(page: Page) {
            val searchLandlordRegisterPage = navigator.goToLandlordSearchPage()
            searchLandlordRegisterPage.backLink.clickAndWait()
            assertPageIs(page, LocalCouncilDashboardPage::class)
        }

        @Test
        fun `Back link on a landlord returns to the search`(page: Page) {
            val searchLandlordRegisterPage = navigator.goToLandlordSearchPage()
            searchLandlordRegisterPage.searchBar.search("L-CKSQ-3SX9")
            val resultTable = searchLandlordRegisterPage.resultTable

            resultTable.getClickableCell(0, LANDLORD_COL_INDEX).link.clickAndWait()

            val landlordPage = assertPageIs(page, LocalCouncilViewLandlordDetailsPage::class, mapOf("id" to "1"))
            landlordPage.backLink.clickAndWait()

            assertPageIs(page, SearchLandlordRegisterPage::class)
            assertThat(resultTable.getCell(0, LANDLORD_COL_INDEX)).containsText("Alexander Smith\nL-CKSQ-3SX9")
        }

        // TODO PDJB-1280: Update this test once the LC search includes org LLs
        @Test
        fun `searching by an organisation landlord LRN returns no results`() {
            val searchLandlordRegisterPage = navigator.goToLandlordSearchPage()
            searchLandlordRegisterPage.searchBar.search("L-DGHK-QSQT")

            assertTrue(searchLandlordRegisterPage.noResultErrorMessage.isVisible)
        }

        // TODO PDJB-1280: Update this test once the LC search includes org LLs
        @Test
        fun `organisation landlords do not appear in fuzzy search results`() {
            val searchLandlordRegisterPage = navigator.goToLandlordSearchPage()
            searchLandlordRegisterPage.searchBar.search("Test Org Landlord Corp")

            assertTrue(searchLandlordRegisterPage.noResultErrorMessage.isVisible)
        }

        // %FF: cannot appear by itself in a valid UTF-8 string
        // %ZZ: not valid hex so not a valid decoding
        // %00: NUL character which postgres will reject
        @ParameterizedTest
        @ValueSource(strings = ["%FF", "%ZZ", "%00"])
        fun `searching with an undecodable search term returns 400`(encodedCharacter: String) {
            navigator.goToLandlordSearchPage()

            val response = navigator.navigate("${SearchRegisterController.SEARCH_LANDLORD_URL}?searchTerm=a${encodedCharacter}b")

            assertEquals(400, response?.status())
        }
    }

    @Nested
    inner class PropertySearchTests {
        @Test
        fun `results table does not show before search has been requested`() {
            val searchPropertyRegisterPage = navigator.goToPropertySearchPage()

            assertThat(searchPropertyRegisterPage.resultTable).isHidden()
        }

        @Test
        fun `results table does not show when blank search term requested`() {
            val searchPropertyRegisterPage = navigator.goToPropertySearchPage()
            searchPropertyRegisterPage.searchBar.search("")

            assertThat(searchPropertyRegisterPage.resultTable).isHidden()
        }

        @Test
        fun `results table shows after (PRN) search has been requested`() {
            val searchPropertyRegisterPage = navigator.goToPropertySearchPage()
            searchPropertyRegisterPage.searchBar.search("P-CCCT-GRKQ")
            val resultTable = searchPropertyRegisterPage.resultTable

            assertThat(resultTable.headerRow.getCell(PROPERTY_COL_INDEX)).containsText("Property address")
            assertThat(resultTable.getCell(0, PROPERTY_COL_INDEX)).containsText("11 PRSDB Square, EG1 2AK")

            assertThat(resultTable.headerRow.getCell(REG_NUM_COL_INDEX)).containsText("Registration number")
            assertThat(resultTable.getCell(0, ADDRESS_COL_INDEX)).containsText("P-CCCT-GRKQ")

            assertThat(resultTable.headerRow.getCell(LOCAL_COUNCIL_COL_INDEX)).containsText("Local council")
            assertThat(resultTable.getCell(0, LOCAL_COUNCIL_COL_INDEX)).containsText("BATH AND NORTH EAST SOMERSET COUNCIL")

            assertTrue(searchPropertyRegisterPage.noResultErrorMessage.isHidden)
        }

        @Test
        fun `UPRN search produces an exact result`() {
            val searchPropertyRegisterPage = navigator.goToPropertySearchPage()
            searchPropertyRegisterPage.searchBar.search("1123456")
            val resultTable = searchPropertyRegisterPage.resultTable

            assertThat(resultTable.getCell(0, PROPERTY_COL_INDEX)).containsText("1, Example Road, EG")
        }

        @Test
        fun `Fuzzy search produces table of matching results`(page: Page) {
            val searchPropertyRegisterPage = navigator.goToPropertySearchPage()
            searchPropertyRegisterPage.searchBar.search("Fake Way")
            val resultTable = searchPropertyRegisterPage.resultTable

            assertThat(resultTable.getCell(0, PROPERTY_COL_INDEX)).containsText("3 Fake Way")
            assertThat(resultTable.getCell(1, PROPERTY_COL_INDEX)).containsText("5 Fake Crescent Way")
        }

        @Test
        fun `property link goes to property details page`(page: Page) {
            val searchPropertyRegisterPage = navigator.goToPropertySearchPage()
            searchPropertyRegisterPage.searchBar.search("P-C5YY-J34H")
            searchPropertyRegisterPage.getPropertyLink(rowIndex = 0).clickAndWait()
            assertPageIs(page, PropertyDetailsPageLocalCouncilView::class, mapOf("propertyOwnershipId" to "1"))
        }

        @Test
        fun `error shows if search has no results`() {
            val searchPropertyRegisterPage = navigator.goToPropertySearchPage()
            searchPropertyRegisterPage.searchBar.search("non-matching searchTerm")

            assertContains(searchPropertyRegisterPage.errorMessageText!!, "No property record found")
        }

        @Test
        fun `error shows if search times out`(page: Page) {
            whenever(
                propertyOwnershipService.searchForProperties("any term", localCouncilUserBaseId),
            ).thenThrow(RepositoryQueryTimeoutException("Query timed out"))

            val searchPropertyRegisterPage = navigator.goToPropertySearchPage()
            searchPropertyRegisterPage.searchBar.search("any term")
            assertThat(searchPropertyRegisterPage.noResultErrorMessage).containsText("The search took too long to complete.")
        }

        @Test
        fun `landlord search link shows if search has no results`(page: Page) {
            val searchPropertyRegisterPage = navigator.goToPropertySearchPage()
            searchPropertyRegisterPage.searchBar.search("non-matching searchTerm")
            searchPropertyRegisterPage.getLandlordSearchLink().clickAndWait()

            assertPageIs(page, SearchLandlordRegisterPage::class)
        }

        @Test
        fun `pagination component does not show if there is only one page of results`(page: Page) {
            val searchPropertyRegisterPage = navigator.goToPropertySearchPage()
            searchPropertyRegisterPage.searchBar.search("Way")

            assertThat(searchPropertyRegisterPage.paginationComponent).isHidden()
        }

        @Test
        fun `pagination links lead to the intended pages`(page: Page) {
            val searchPropertyRegisterPage = navigator.goToPropertySearchPage()
            searchPropertyRegisterPage.searchBar.search("PRSDB")

            searchPropertyRegisterPage.paginationComponent.nextLink.clickAndWait()
            assertContains(page.url(), "page=2")
            val nextPage = assertPageIs(page, SearchPropertyRegisterPage::class)

            nextPage.paginationComponent.previousLink.clickAndWait()
            assertContains(page.url(), "page=1")
            val previousPage = assertPageIs(page, SearchPropertyRegisterPage::class)

            previousPage.paginationComponent.getPageNumberLink(2).clickAndWait()
            assertContains(page.url(), "page=2")
            assertPageIs(page, SearchPropertyRegisterPage::class)
        }

        @Test
        fun `filter panel can be toggled and used to refine search results`(page: Page) {
            val expectedMatchingPropertyCount = 5
            val expectedPropertyInLocalCouncilCount = 4
            val expectedPropertyInLocalCouncilWithSelectiveLicenseCount = 1
            val expectedPropertyInLocalCouncilWithSelectiveOrNoLicenseCount = 3
            val expectedPropertyWithSelectiveOrNoLicenseCount = 4

            // Initial search
            val searchPropertyRegisterPage = navigator.goToPropertySearchPage()
            searchPropertyRegisterPage.searchBar.search("Way")

            val resultTable = searchPropertyRegisterPage.resultTable
            assertEquals(expectedMatchingPropertyCount, resultTable.rows.count())

            // Toggle filter
            val filter = searchPropertyRegisterPage.filterPanel
            filter.closeFilterPanelButton.clickAndWait()
            assertTrue(filter.panel.isHidden)

            filter.showFilterPanelButton.clickAndWait()
            assertTrue(filter.panel.isVisible)

            // Apply LA filter
            val localCouncilFilter = filter.getFilterCheckboxes("Show properties in my council")
            localCouncilFilter.checkCheckbox("true")
            filter.clickApplyFiltersButton()

            val localCouncilFilterSelectedHeadingText = filter.selectedHeadings.nth(0).innerText()
            assertContains(localCouncilFilterSelectedHeadingText, "Show properties in my council")
            assertEquals(expectedPropertyInLocalCouncilCount, resultTable.rows.count())

            // Apply Selective license filter
            val licenseFilter = filter.getFilterCheckboxes("Property licence")
            licenseFilter.checkCheckbox(LicensingType.SELECTIVE_LICENCE.name)
            filter.clickApplyFiltersButton()

            val licenseFilterSelectedHeadingText = filter.selectedHeadings.nth(1).innerText()
            assertContains(licenseFilterSelectedHeadingText, "Property licence")
            assertEquals(expectedPropertyInLocalCouncilWithSelectiveLicenseCount, resultTable.rows.count())

            // Apply No license filter
            licenseFilter.checkCheckbox(LicensingType.NO_LICENSING.name)
            filter.clickApplyFiltersButton()
            assertEquals(expectedPropertyInLocalCouncilWithSelectiveOrNoLicenseCount, resultTable.rows.count())

            // Remove LA filter
            filter.getRemoveFilterTag("Properties in my council").clickAndWait()
            assertEquals(1, filter.selectedHeadings.count())
            assertEquals(expectedPropertyWithSelectiveOrNoLicenseCount, resultTable.rows.count())

            // Clear all filters
            filter.clearFiltersLink.clickAndWait()
            assertThat(filter.clearFiltersLink).isHidden()
            assertThat(filter.noFiltersSelectedTextNode).isVisible()
            assertEquals(expectedMatchingPropertyCount, resultTable.rows.count())
        }

        @Test
        fun `selected filters persist across searches`(page: Page) {
            // Search
            val searchPropertyRegisterPage = navigator.goToPropertySearchPage()
            searchPropertyRegisterPage.searchBar.search("Way")

            // Apply LA filter
            val filter = searchPropertyRegisterPage.filterPanel
            val localCouncilFilter = filter.getFilterCheckboxes("Show properties in my council")
            localCouncilFilter.checkCheckbox("true")
            filter.clickApplyFiltersButton()

            // Search again
            searchPropertyRegisterPage.searchBar.search("PRSD")
            assertThat(filter.getRemoveFilterTag("Properties in my council")).isVisible()
        }

        @Test
        fun `Back link returns to the LocalCouncil dashboard page`(page: Page) {
            val searchPropertyRegisterPage = navigator.goToLandlordSearchPage()
            searchPropertyRegisterPage.backLink.clickAndWait()
            assertPageIs(page, LocalCouncilDashboardPage::class)
        }

        @Test
        fun `Back link on a property returns to the search`(page: Page) {
            val searchPropertyRegisterPage = navigator.goToPropertySearchPage()
            searchPropertyRegisterPage.searchBar.search("P-CCCT-GRKQ")
            val resultTable = searchPropertyRegisterPage.resultTable

            resultTable.getClickableCell(0, PROPERTY_COL_INDEX).link.clickAndWait()

            val landlordPage =
                assertPageIs(
                    page,
                    PropertyDetailsPageLocalCouncilView::class,
                    mapOf("propertyOwnershipId" to "18"),
                )
            landlordPage.backLink.clickAndWait()

            assertPageIs(page, SearchPropertyRegisterPage::class)
            assertThat(resultTable.getCell(0, PROPERTY_COL_INDEX)).containsText("11 PRSDB Square, EG1 2AK")
        }

        @ParameterizedTest
        @ValueSource(strings = ["%FF", "%ZZ"])
        fun `searching with an undecodable search term returns 400`(encodedCharacter: String) {
            navigator.goToPropertySearchPage()

            val response = navigator.navigate("${SearchRegisterController.SEARCH_PROPERTY_URL}?searchTerm=a${encodedCharacter}b")

            assertEquals(400, response?.status())
        }

        @ParameterizedTest
        @ValueSource(
            strings = [
                "restrictToLicenses%5B256%5D",
                "restrictToLicenses%5B-1%5D",
                "restrictToLicenses%5Babc%5D",
                "restrictToLicenses%5B0%5D%5B0%5D",
            ],
        )
        fun `searching with an invalid list index returns 400`(encodedParamName: String) {
            navigator.goToPropertySearchPage()

            val response =
                navigator.navigate("${SearchRegisterController.SEARCH_PROPERTY_URL}?searchTerm=PRSDB&$encodedParamName=SELECTIVE_LICENCE")

            assertEquals(400, response?.status())
        }
    }

    @Nested
    inner class SystemOperatorSearchTests :
        NestedIntegrationTestWithImmutableData(listOf("data-search.sql", "data-overlay-mockuser-is-system-operator.sql")) {
        @Test
        fun `system operator landlord search has no filter panel`() {
            val searchPage = navigator.goToSystemOperatorLandlordSearchPage()
            searchPage.searchBar.search("Alexander")

            assertThat(searchPage.filterPanel).isHidden()
            assertThat(searchPage.resultTable).isVisible()
        }

        @Test
        fun `system operator landlord link goes to the system operator landlord details page`(page: Page) {
            val searchPage = navigator.goToSystemOperatorLandlordSearchPage()
            searchPage.searchBar.search("L-CKSQ-3SX9")
            searchPage.getLandlordLink(rowIndex = 0).clickAndWait()

            assertPageIs(page, SystemOperatorViewLandlordDetailsPage::class, mapOf("id" to "1"))
        }

        @Test
        fun `system operator property search shows results from all councils without a council filter`(page: Page) {
            val searchPage = navigator.goToSystemOperatorPropertySearchPage()
            searchPage.searchBar.search("Way")

            assertEquals(5, searchPage.resultTable.rows.count())
            assertThat(searchPage.filterPanel.getFilterCheckboxes("Show properties in my council")).hasCount(0)
            assertThat(searchPage.filterPanel.getFilterCheckboxes("Property licence")).isAttached()
        }

        @Test
        fun `system operator property link goes to the system operator property details page`(page: Page) {
            val searchPage = navigator.goToSystemOperatorPropertySearchPage()
            searchPage.searchBar.search("P-C5YY-J34H")
            searchPage.getPropertyLink(rowIndex = 0).clickAndWait()

            assertPageIs(page, PropertyDetailsPageSystemOperatorView::class, mapOf("propertyOwnershipId" to "1"))
        }

        @Test
        fun `property search link on a landlord search with no results goes to the system operator property search`(page: Page) {
            val searchPage = navigator.goToSystemOperatorLandlordSearchPage()
            searchPage.searchBar.search("non-matching searchTerm")
            searchPage.getPropertySearchLink().clickAndWait()

            assertPageIs(page, SystemOperatorSearchPropertyRegisterPage::class)
        }

        @Test
        fun `landlord search link on a property search with no results goes to the system operator landlord search`(page: Page) {
            val searchPage = navigator.goToSystemOperatorPropertySearchPage()
            searchPage.searchBar.search("non-matching searchTerm")
            searchPage.getLandlordSearchLink().clickAndWait()

            assertPageIs(page, SystemOperatorSearchLandlordRegisterPage::class)
        }

        @Test
        fun `back link returns to the system operator dashboard`(page: Page) {
            val searchPage = navigator.goToSystemOperatorLandlordSearchPage()
            searchPage.backLink.clickAndWait()

            assertPageIs(page, SystemOperatorDashboardPage::class)
        }

        @Test
        fun `system operator fuzzy search includes matching organisation landlords`() {
            val searchPage = navigator.goToSystemOperatorLandlordSearchPage()
            searchPage.searchBar.search("Test Org Landlord Corp")

            val resultTable = searchPage.resultTable
            assertThat(resultTable.getCell(0, LANDLORD_COL_INDEX)).containsText("Test Org Landlord Corp\nL-DGHK-QSQT")
            assertThat(resultTable.getCell(0, ADDRESS_COL_INDEX)).containsText("99 Org Street, EG1 9ZZ")
            assertThat(resultTable.getCell(0, CONTACT_INFO_COL_INDEX)).containsText("org@example.com")
        }

        @Test
        fun `system operator LRN search finds an organisation landlord`(page: Page) {
            val searchPage = navigator.goToSystemOperatorLandlordSearchPage()
            searchPage.searchBar.search("L-DGHK-QSQT")
            searchPage.getLandlordLink(rowIndex = 0).clickAndWait()

            assertPageIs(page, SystemOperatorViewLandlordDetailsPage::class, mapOf("id" to "34"))
        }
    }
}
