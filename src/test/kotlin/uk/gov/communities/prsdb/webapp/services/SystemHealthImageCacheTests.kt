package uk.gov.communities.prsdb.webapp.services

import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.data.redis.core.RedisTemplate
import org.springframework.data.redis.core.ValueOperations
import java.time.Clock
import java.time.Duration
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SystemHealthImageCacheTests {
    private val redis = mock<RedisTemplate<String, ByteArray>>()
    private val values = mock<ValueOperations<String, ByteArray>>()
    private val clock = mock<Clock>()
    private val cache = SystemHealthImageCache(redis, clock)
    private val storedImages = mutableMapOf<String, ByteArray>()
    private val fetchedAt = Instant.parse("2026-01-10T12:34:56.789Z")
    private val png = byteArrayOf(-119, 80, 78, 71, 0, -1)

    init {
        whenever(clock.instant()).thenReturn(fetchedAt)
        whenever(redis.opsForValue()).thenReturn(values)
        whenever(values.get(any())).thenAnswer { storedImages[it.getArgument<String>(0)] }
        whenever(values.set(any(), any(), any<Duration>())).thenAnswer {
            storedImages[it.getArgument(0)] = it.getArgument(1)
        }
    }

    @Test
    fun `get returns null for a missing widget`() {
        cache.put("requests", png)
        assertNull(cache.get("errors"))
    }

    @Test
    fun `put and get preserve the PNG bytes and original fetch time`() {
        cache.put("requests", png)
        whenever(clock.instant()).thenReturn(fetchedAt.plusSeconds(10))

        val image = assertNotNull(cache.get("requests"))
        assertContentEquals(png, image.png)
        assertEquals(fetchedAt, image.fetchedAt)
    }

    @ParameterizedTest
    @CsvSource("59, false", "60, true", "899, true")
    fun `get marks images stale after one minute until expiry`(
        ageSeconds: Long,
        expectedStale: Boolean,
    ) {
        cache.put("requests", png)
        whenever(clock.instant()).thenReturn(fetchedAt.plusSeconds(ageSeconds))

        assertEquals(expectedStale, assertNotNull(cache.get("requests")).stale)
    }

    @Test
    fun `get rejects an image at 15 minutes even if Redis still returns it`() {
        cache.put("requests", png)
        whenever(clock.instant()).thenReturn(fetchedAt.plusSeconds(900))

        assertNull(cache.get("requests"))
    }

    @Test
    fun `put sets a 15 minute Redis expiry`() {
        cache.put("requests", png)

        verify(values).set(eq("system-health:requests"), any(), eq(Duration.ofMinutes(15)))
    }
}
