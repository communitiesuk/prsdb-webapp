package uk.gov.communities.prsdb.webapp.models.viewModels.searchResultModels

import org.junit.jupiter.api.Test
import uk.gov.communities.prsdb.webapp.config.interceptors.BackLinkInterceptor.Companion.overrideBackLinkForUrl
import uk.gov.communities.prsdb.webapp.controllers.PropertyDetailsController
import uk.gov.communities.prsdb.webapp.models.dataModels.RegistrationNumberDataModel
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockLandlordData
import kotlin.test.assertEquals

class PropertySearchResultViewModelTests {
    @Test
    fun `fromPropertyOwnership returns a corresponding PropertySearchResultViewModel`() {
        val propertyOwnership = MockLandlordData.createPropertyOwnership()

        val expectedPropertySearchResultViewModel =
            PropertySearchResultViewModel(
                id = propertyOwnership.id,
                address = propertyOwnership.address.singleLineAddress,
                registrationNumber =
                    RegistrationNumberDataModel
                        .fromRegistrationNumber(propertyOwnership.registrationNumber)
                        .toString(),
                localCouncil =
                    propertyOwnership.address.localCouncil?.name,
                recordLink = PropertyDetailsController.getPropertyDetailsForLocalCouncilUserPath(propertyOwnership.id),
            )

        val propertySearchResultViewModel = PropertySearchResultViewModel.fromPropertyOwnership(propertyOwnership)

        assertEquals(expectedPropertySearchResultViewModel, propertySearchResultViewModel)
    }

    @Test
    fun `fromPropertyOwnership links to the system operator property details page when isSystemOperatorView is true`() {
        val propertyOwnership = MockLandlordData.createPropertyOwnership()
        val currentUrlKey = 12

        val viewModel =
            PropertySearchResultViewModel.fromPropertyOwnership(propertyOwnership, currentUrlKey, isSystemOperatorView = true)

        assertEquals(
            PropertyDetailsController.getPropertyDetailsForSystemOperatorPath(propertyOwnership.id).overrideBackLinkForUrl(currentUrlKey),
            viewModel.recordLink,
        )
    }
}
