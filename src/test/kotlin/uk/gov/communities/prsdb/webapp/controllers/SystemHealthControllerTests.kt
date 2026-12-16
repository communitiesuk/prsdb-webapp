package uk.gov.communities.prsdb.webapp.controllers

import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.not
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.mock.web.MockHttpSession
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.get
import org.springframework.web.context.WebApplicationContext
import software.amazon.awssdk.core.exception.SdkClientException
import uk.gov.communities.prsdb.webapp.config.MessageSourceConfig
import uk.gov.communities.prsdb.webapp.constants.enums.SystemOperatorRole
import uk.gov.communities.prsdb.webapp.models.viewModels.SystemHealthWidgetViewModel
import uk.gov.communities.prsdb.webapp.services.SystemHealthService
import uk.gov.communities.prsdb.webapp.services.SystemOperatorService
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockSystemOperatorData
import java.time.Instant
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@WebMvcTest(SystemHealthController::class)
@Import(MessageSourceConfig::class)
@WithMockUser(roles = ["SYSTEM_OPERATOR_ADMIN", "SYSTEM_OPERATOR"])
class SystemHealthControllerTests(
    @Autowired webContext: WebApplicationContext,
) : ControllerTest(webContext) {
    @MockitoBean
    private lateinit var service: SystemHealthService

    @MockitoBean
    private lateinit var systemOperatorService: SystemOperatorService

    private val url = "/system-operator/system-health"
    private val id = "a".repeat(64)

    @BeforeTest
    fun setUpAdmin() {
        whenever(systemOperatorService.findSystemOperator("user"))
            .thenReturn(MockSystemOperatorData.createSystemOperator(role = SystemOperatorRole.ADMIN))
    }

    @Test
    fun `a removed operator cannot load the page with an existing admin session`() {
        whenever(systemOperatorService.findSystemOperator("user")).thenReturn(null)
        val adminSession = MockHttpSession()

        mvc.get(url) { session = adminSession }.andExpect { status { isForbidden() } }

        assertTrue(adminSession.isInvalid)
        verifyNoInteractions(service)
    }

    @Test
    fun `refreshing after demotion invalidates the admin session without loading charts`() {
        whenever(systemOperatorService.findSystemOperator("user")).thenReturn(MockSystemOperatorData.createSystemOperator())
        val adminSession = MockHttpSession()

        mvc.get("$url/grid") { session = adminSession }.andExpect { status { isForbidden() } }

        assertTrue(adminSession.isInvalid)
        verifyNoInteractions(service)
    }

    @Test
    fun `requesting an image after demotion invalidates the admin session without reading the cache`() {
        whenever(systemOperatorService.findSystemOperator("user")).thenReturn(MockSystemOperatorData.createSystemOperator())
        val adminSession = MockHttpSession()

        mvc.get("$url/images/$id") { session = adminSession }.andExpect { status { isForbidden() } }

        assertTrue(adminSession.isInvalid)
        verifyNoInteractions(service)
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `non-admin operators cannot access the page, grid or images`() {
        listOf(url, "$url/grid", "$url/images/$id").forEach { mvc.get(it).andExpect { status { isForbidden() } } }
    }

    @Test
    fun `only the full page allows fullscreen and the grid contains the requested images`() {
        whenever(service.getDashboardWidgets(3)).thenReturn(listOf(SystemHealthWidgetViewModel(id, "Requests", Instant.EPOCH, false)))
        mvc.get(url).andExpect {
            status { isOk() }
            header { string("Permissions-Policy", containsString("fullscreen=(self)")) }
            content { string(containsString("System health")) }
            content { string(containsString("data-access-error=\"Dashboard refresh has stopped.")) }
            content { string(containsString("/assets/js/systemHealth.js")) }
            content { string(containsString("/assets/css/systemHealth.css")) }
        }
        mvc.get("$url/grid").andExpect {
            status { isOk() }
            header { string("Permissions-Policy", containsString("fullscreen=()")) }
            content { string(containsString("$url/images/$id")) }
            content { string(not(containsString("<h1"))) }
            content { string(not(containsString("/assets/"))) }
        }
    }

    @Test
    fun `dashboard read failures show a warning on first load and return 503 on refresh`() {
        whenever(service.getDashboardWidgets(3)).thenThrow(SdkClientException.create("offline"))
        mvc.get(url).andExpect {
            status { isOk() }
            match { result ->
                val error = Regex("Unable to refresh the dashboard")
                assertEquals(1, error.findAll(result.response.contentAsString).count())
            }
        }
        mvc.get("$url/grid").andExpect { status { isServiceUnavailable() } }
    }

    @Test
    fun `invalid ranges and missing images are rejected`() {
        mvc.get("$url/grid?hours=2").andExpect { status { isBadRequest() } }
        mvc.get("$url/images/$id").andExpect { status { isNotFound() } }
    }

    @Test
    fun `admin gets cached PNG data`() {
        whenever(service.getCachedWidgetImage(id)).thenReturn(byteArrayOf(42))
        mvc.get("$url/images/$id").andExpect {
            status { isOk() }
            content { bytes(byteArrayOf(42)) }
        }
    }
}
