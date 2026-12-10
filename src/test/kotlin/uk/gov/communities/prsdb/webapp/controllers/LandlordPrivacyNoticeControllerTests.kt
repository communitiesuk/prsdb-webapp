package uk.gov.communities.prsdb.webapp.controllers

import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.web.servlet.get
import org.springframework.web.context.WebApplicationContext
import uk.gov.communities.prsdb.webapp.constants.LANDLORD_PRIVACY_NOTICE_URL
import uk.gov.communities.prsdb.webapp.constants.PRIVACY_NOTICE_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.ROLE_INDIVIDUAL_LANDLORD
import uk.gov.communities.prsdb.webapp.constants.SYSTEM_OPERATOR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.testHelpers.ActingAsLandlordTestHelper.Companion.createActingSession

@WebMvcTest(LandlordPrivacyNoticeController::class)
class LandlordPrivacyNoticeControllerTests(
    @Autowired val webContext: WebApplicationContext,
) : ControllerTest(webContext) {
    @Test
    fun `LandlordPrivacyNoticeController redirects unauthenticated user to the GOV UK landlord privacy notice`() {
        mvc.get(LandlordPrivacyNoticeController.LANDLORD_PRIVACY_NOTICE_ROUTE).andExpect {
            status { is3xxRedirection() }
            redirectedUrl(LANDLORD_PRIVACY_NOTICE_URL)
        }
    }

    @Test
    fun `LandlordPrivacyNoticeController returns 308 for unauthenticated user with trailing slash`() {
        mvc.get("${LandlordPrivacyNoticeController.LANDLORD_PRIVACY_NOTICE_ROUTE}/").andExpect {
            status { isPermanentRedirect() }
        }
    }

    @ParameterizedTest
    @ValueSource(
        strings = [
            LandlordPrivacyNoticeController.LANDLORD_PRIVACY_NOTICE_ROUTE,
            "/$PRIVACY_NOTICE_PATH_SEGMENT",
        ],
    )
    @WithMockUser
    fun `LandlordPrivacyNoticeController redirects authenticated user to the GOV UK landlord privacy notice`(route: String) {
        mvc.get(route).andExpect {
            status { is3xxRedirection() }
            redirectedUrl(LANDLORD_PRIVACY_NOTICE_URL)
        }
    }

    @Test
    fun `LandlordPrivacyNoticeController redirects a system operator acting as a landlord to the GOV UK landlord privacy notice`() {
        whenever(userRolesService.getLandlordRolesForSubjectId(LANDLORD_USER_ID)).thenReturn(listOf(ROLE_INDIVIDUAL_LANDLORD))

        mvc
            .get("/$SYSTEM_OPERATOR_PATH_SEGMENT${LandlordPrivacyNoticeController.LANDLORD_PRIVACY_NOTICE_ROUTE}") {
                session = createActingSession(SYSTEM_OPERATOR_USER_ID, LANDLORD_USER_ID)
            }.andExpect {
                status { is3xxRedirection() }
                redirectedUrl(LANDLORD_PRIVACY_NOTICE_URL)
            }
    }

    companion object {
        private const val SYSTEM_OPERATOR_USER_ID = "system-operator-user-id"
        private const val LANDLORD_USER_ID = "landlord-user-id"
    }
}
