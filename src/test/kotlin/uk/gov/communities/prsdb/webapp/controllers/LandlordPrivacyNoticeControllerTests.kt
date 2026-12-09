package uk.gov.communities.prsdb.webapp.controllers

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.web.servlet.get
import org.springframework.web.context.WebApplicationContext
import uk.gov.communities.prsdb.webapp.constants.LANDLORD_PRIVACY_NOTICE_URL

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

    @Test
    @WithMockUser
    fun `LandlordPrivacyNoticeController redirects authenticated user to the GOV UK landlord privacy notice`() {
        mvc.get(LandlordPrivacyNoticeController.LANDLORD_PRIVACY_NOTICE_ROUTE).andExpect {
            status { is3xxRedirection() }
            redirectedUrl(LANDLORD_PRIVACY_NOTICE_URL)
        }
    }
}
