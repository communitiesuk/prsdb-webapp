package uk.gov.communities.prsdb.webapp.controllers

import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mockito.verify
import org.mockito.kotlin.any
import org.mockito.kotlin.never
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.http.MediaType
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.web.context.WebApplicationContext
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.services.PropertyRegistrationConfirmationService
import uk.gov.communities.prsdb.webapp.services.UsersIncompletePropertyService

@WebMvcTest(IncompletePropertiesController::class)
class IncompletePropertiesControllerTests(
    @Autowired val webContext: WebApplicationContext,
) : ControllerTest(webContext) {
    @MockitoBean
    private lateinit var confirmationService: PropertyRegistrationConfirmationService

    @MockitoBean
    private lateinit var usersIncompletePropertyService: UsersIncompletePropertyService

    // TODO PDJB-2149: Remove this mock when the ACTIVE_INACTIVE feature flag is removed
    @MockitoBean
    private lateinit var featureFlagManager: FeatureFlagManager

    @Test
    fun `landlordIncompleteProperties returns a redirect for unauthenticated user`() {
        mvc
            .get(LandlordController.INCOMPLETE_PROPERTIES_URL)
            .andExpect {
                status { is3xxRedirection() }
            }
    }

    @Test
    @WithMockUser
    fun `landlordIncompleteProperties returns 403 for unauthorized user`() {
        mvc
            .get(LandlordController.INCOMPLETE_PROPERTIES_URL)
            .andExpect {
                status { isForbidden() }
            }
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"], username = "user")
    fun `landlordIncompleteProperties returns 200 for authorised landlord user`() {
        whenever(
            usersIncompletePropertyService.getCurrentUsersIncompleteProperties(0),
        ).thenReturn(PageImpl(emptyList()))
        mvc
            .get(LandlordController.INCOMPLETE_PROPERTIES_URL)
            .andExpect {
                status { isOk() }
            }
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"], username = "user")
    fun `landlordIncompleteProperties redirects when page exceeds total pages`() {
        whenever(
            usersIncompletePropertyService.getCurrentUsersIncompleteProperties(2),
        ).thenReturn(PageImpl(emptyList(), PageRequest.of(2, 3), 3))

        mvc
            .get("${LandlordController.INCOMPLETE_PROPERTIES_URL}?page=3")
            .andExpect {
                status { is3xxRedirection() }
            }
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `landlordIncompleteProperties returns 404 when page is less than 1`() {
        mvc
            .get("${LandlordController.INCOMPLETE_PROPERTIES_URL}?page=0")
            .andExpect {
                status { isNotFound() }
            }
    }

    @Nested
    inner class DeleteIncompleteProperty {
        private val defaultContextId = "1"

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `posting Yes to AreYouSure deletes the form context, adds the id to the session and redirects to the confirmation page`() {
            mvc
                .post(IncompletePropertiesController.getDeleteIncompletePropertyPath(defaultContextId)) {
                    contentType = MediaType.APPLICATION_FORM_URLENCODED
                    content = "wantsToProceed=true"
                    with(SecurityMockMvcRequestPostProcessors.csrf())
                }.andExpect {
                    status { is3xxRedirection() }
                    redirectedUrl(IncompletePropertiesController.getDeleteIncompletePropertyConfirmationPath((defaultContextId)))
                }

            verify(usersIncompletePropertyService).deleteIncompleteProperty(anyString(), anyString())
            verify(confirmationService).addIncompletePropertyFormContextsDeletedThisSession(defaultContextId)
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `posting No to deleteIncompletePropertyAreYouSure redirects to Incomplete Properties page without deleting`() {
            mvc
                .post(IncompletePropertiesController.getDeleteIncompletePropertyPath(defaultContextId)) {
                    contentType = MediaType.APPLICATION_FORM_URLENCODED
                    content = "wantsToProceed=false"
                    with(SecurityMockMvcRequestPostProcessors.csrf())
                }.andExpect {
                    status { is3xxRedirection() }
                    redirectedUrl(LandlordController.INCOMPLETE_PROPERTIES_URL)
                }

            verify(usersIncompletePropertyService, never())
                .deleteIncompleteProperty(anyString(), anyString())
            verify(confirmationService, never()).addIncompletePropertyFormContextsDeletedThisSession(any())
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `Posting an unconvertible value to deleteIncompletePropertyAreYouSure shows the missing answer error`() {
            // Arrange
            whenever(usersIncompletePropertyService.getAddressData(any(), any())).thenReturn("1 Example Street")

            // Act, Assert
            mvc
                .post(IncompletePropertiesController.getDeleteIncompletePropertyPath(defaultContextId)) {
                    contentType = MediaType.APPLICATION_FORM_URLENCODED
                    content = "wantsToProceed=maybe"
                    with(SecurityMockMvcRequestPostProcessors.csrf())
                }.andExpect {
                    status { isOk() }
                    view { name("deleteIncompletePropertyRegistration") }
                    model { attributeHasFieldErrorCode("formModel", "wantsToProceed", "NotNull") }
                }

            verify(usersIncompletePropertyService, never())
                .deleteIncompleteProperty(anyString(), anyString())
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `deleteIncompletePropertyConfirmation returns 404 if the requested form context id is not in the session`() {
            whenever(confirmationService.wasIncompletePropertyDeletedThisSession(defaultContextId))
                .thenReturn(false)

            mvc
                .get(
                    IncompletePropertiesController.getDeleteIncompletePropertyConfirmationPath(
                        defaultContextId,
                    ),
                ).andExpect {
                    status { isNotFound() }
                }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `deleteIncompletePropertyConfirmation returns 500 if the requested form context is still in the database`() {
            whenever(confirmationService.wasIncompletePropertyDeletedThisSession(defaultContextId))
                .thenReturn(true)

            whenever(usersIncompletePropertyService.isIncompletePropertyAvailable(defaultContextId, "user")).thenReturn(true)

            mvc
                .get(
                    IncompletePropertiesController.getDeleteIncompletePropertyConfirmationPath(
                        defaultContextId,
                    ),
                ).andExpect {
                    status { isInternalServerError() }
                }
        }

        @Test
        @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
        fun `deleteIncompletePropertyConfirmation returns 200 if the requested form context was deleted in this session`() {
            whenever(confirmationService.wasIncompletePropertyDeletedThisSession(defaultContextId))
                .thenReturn(true)

            mvc
                .get(
                    IncompletePropertiesController.getDeleteIncompletePropertyConfirmationPath(
                        defaultContextId,
                    ),
                ).andExpect {
                    status { isOk() }
                }
        }
    }
}
