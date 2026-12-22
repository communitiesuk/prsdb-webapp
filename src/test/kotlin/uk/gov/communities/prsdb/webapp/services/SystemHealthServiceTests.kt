package uk.gov.communities.prsdb.webapp.services

import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import software.amazon.awssdk.core.exception.SdkClientException
import tools.jackson.databind.ObjectMapper
import uk.gov.communities.prsdb.webapp.clients.CloudWatchMetricsClient
import uk.gov.communities.prsdb.webapp.services.SystemHealthImageCache.CachedImage
import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SystemHealthServiceTests {
    private val client = mock<CloudWatchMetricsClient>()
    private val cache = mock<SystemHealthImageCache>()
    private val mapper = ObjectMapper()
    private val service = SystemHealthService(client, mapper, cache)
    private val png = byteArrayOf(42)
    private val timeout = Duration.ofSeconds(10)

    init {
        whenever(client.getDashboard("SystemHealthOverview", timeout)).thenReturn(dashboard("Requests"))
    }

    private fun dashboard(title: String) = """{"widgets":[{"type":"metric","properties":{"title":"$title","region":"us-east-1"}}]}"""

    @Test
    fun `widget IDs are stable until the time range or dashboard definition changes`() {
        whenever(cache.get(any())).thenReturn(CachedImage(Instant.EPOCH, stale = false, png))

        val id = service.getDashboardWidgets(3).single().id
        assertEquals(id, service.getDashboardWidgets(3).single().id)
        assertNotEquals(id, service.getDashboardWidgets(6).single().id)

        whenever(client.getDashboard("SystemHealthOverview", timeout)).thenReturn(dashboard("Errors"))
        assertNotEquals(id, service.getDashboardWidgets(3).single().id)
    }

    @Test
    fun `a fresh cache hit avoids requesting a new image`() {
        whenever(cache.get(any())).thenReturn(CachedImage(Instant.EPOCH, stale = false, png))

        val widget = service.getDashboardWidgets(3).single()

        verify(cache).get(widget.id)
        verify(client, never()).getMetricWidgetImage(any(), any(), any())
        assertEquals(Instant.EPOCH, widget.fetchedAt)
        assertFalse(widget.stale)
    }

    @Test
    fun `a cache miss requests the selected range in the widget region and stores the image`() {
        whenever(client.getMetricWidgetImage(any(), any(), any())).thenReturn(png)
        whenever(cache.put(any(), eq(png))).thenReturn(Instant.EPOCH)

        val widget = service.getDashboardWidgets(6).single()

        val json = argumentCaptor<String>()
        verify(client).getMetricWidgetImage(json.capture(), eq("us-east-1"), eq(timeout))
        assertEquals("-PT6H", mapper.readTree(json.firstValue).path("start").asString())
        verify(cache).put(widget.id, png)
        assertEquals(Instant.EPOCH, widget.fetchedAt)
    }

    @Test
    fun `a successful refresh replaces a stale image`() {
        whenever(cache.get(any())).thenReturn(CachedImage(Instant.EPOCH, stale = true, png))
        val newPng = byteArrayOf(43)
        val refreshedAt = Instant.ofEpochSecond(120)
        whenever(client.getMetricWidgetImage(any(), any(), any())).thenReturn(newPng)
        whenever(cache.put(any(), eq(newPng))).thenReturn(refreshedAt)

        val widget = service.getDashboardWidgets(3).single()

        verify(cache).put(widget.id, newPng)
        assertEquals(refreshedAt, widget.fetchedAt)
        assertFalse(widget.stale)
    }

    @Test
    fun `failed refresh falls back to the stale image with its original fetch time`() {
        whenever(cache.get(any())).thenReturn(CachedImage(Instant.EPOCH, stale = true, png))
        whenever(client.getMetricWidgetImage(any(), any(), any())).thenThrow(SdkClientException.create("offline"))

        val widget = service.getDashboardWidgets(3).single()

        assertEquals(Instant.EPOCH, widget.fetchedAt)
        assertTrue(widget.stale)
        verify(cache, never()).put(any(), any())
    }

    @Test
    fun `failed refresh without a cached image marks the chart unavailable`() {
        whenever(client.getMetricWidgetImage(any(), any(), any())).thenThrow(SdkClientException.create("offline"))

        val widget = service.getDashboardWidgets(3).single()

        assertNull(widget.fetchedAt)
        assertFalse(widget.stale)
    }
}
