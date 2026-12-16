package uk.gov.communities.prsdb.webapp.controllers

import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.not
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.get
import org.springframework.web.context.WebApplicationContext
import software.amazon.awssdk.core.exception.SdkClientException
import uk.gov.communities.prsdb.webapp.config.MessageSourceConfig
import uk.gov.communities.prsdb.webapp.services.SystemHealthService
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

@WebMvcTest(SystemHealthController::class)
@Import(MessageSourceConfig::class)
@WithMockUser(roles = ["SYSTEM_OPERATOR_ADMIN", "SYSTEM_OPERATOR"])
class SystemHealthControllerTests(
    @Autowired webContext: WebApplicationContext,
) : ControllerTest(webContext) {
    @MockitoBean
    private lateinit var service: SystemHealthService

    private val url = "/system-operator/system-health"
    private val id = "a".repeat(64)

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `non-admin operators cannot access the page, grid or images`() {
        listOf(url, "$url/grid", "$url/images/$id").forEach { mvc.get(it).andExpect { status { isForbidden() } } }
    }

    @Test
    fun `only the full page allows fullscreen and the grid contains the requested images`() {
        whenever(service.getDashboardWidgets(3)).thenReturn(listOf(SystemHealthService.Widget(id, "Requests", Instant.EPOCH, false)))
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
