package uk.gov.communities.prsdb.webapp.services

import org.springframework.data.redis.core.RedisTemplate
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import java.nio.ByteBuffer
import java.time.Clock
import java.time.Duration
import java.time.Instant

@PrsdbWebService
class SystemHealthImageCache(
    private val systemHealthImages: RedisTemplate<String, ByteArray>,
    private val clock: Clock = Clock.systemUTC(),
) {
    class CachedImage(
        val fetchedAt: Instant,
        val stale: Boolean,
        val png: ByteArray,
    )

    private val freshFor = Duration.ofMinutes(1)
    private val expireAfter = Duration.ofMinutes(15)

    fun get(id: String): CachedImage? {
        val bytes = systemHealthImages.opsForValue().get("system-health:$id") ?: return null
        val buffer = ByteBuffer.wrap(bytes)
        val fetchedAt = Instant.ofEpochMilli(buffer.getLong())
        val age = Duration.between(fetchedAt, clock.instant())
        if (age >= expireAfter) return null

        val png = ByteArray(buffer.remaining())
        buffer.get(png)
        return CachedImage(fetchedAt, stale = age >= freshFor, png)
    }

    fun put(
        id: String,
        png: ByteArray,
    ): Instant {
        val fetchedAt = clock.instant()
        // Store the timestamp and PNG together so concurrent refreshes cannot mix the two.
        val buffer = ByteBuffer.allocate(Long.SIZE_BYTES + png.size)
        buffer.putLong(fetchedAt.toEpochMilli())
        buffer.put(png)
        systemHealthImages.opsForValue().set("system-health:$id", buffer.array(), expireAfter)
        return fetchedAt
    }
}
