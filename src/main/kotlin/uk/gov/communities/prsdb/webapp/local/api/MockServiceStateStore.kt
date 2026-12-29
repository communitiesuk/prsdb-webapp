package uk.gov.communities.prsdb.webapp.local.api

import org.springframework.context.annotation.Profile
import org.springframework.data.redis.core.StringRedisTemplate
import org.springframework.data.redis.core.script.DefaultRedisScript
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebComponent
import java.time.Duration

/**
 * Shared state for the mock third-party services, so that a flow can move between app tasks behind the load balancer.
 *
 * Every operation uses a single key, so it is safe on a Redis cluster. Keys should hash-tag their identifier, e.g.
 * `prsdb:mock:{id}:part`, so that any keys for the same identifier are kept on one cluster slot.
 */
interface MockServiceStateStore {
    /** Stores [value] only if [key] doesn't exist, returning whether it was stored. */
    fun create(
        key: String,
        value: String,
        ttl: Duration,
    ): Boolean

    fun get(key: String): String?

    /** Atomically reads and deletes [key], so the value can only be taken once. */
    fun take(key: String): String?

    /** Replaces the value of [key] only if it is still [expected], returning whether it was replaced. */
    fun replace(
        key: String,
        expected: String,
        value: String,
        ttl: Duration,
    ): Boolean

    companion object {
        private val SAFE_KEY_PART = Regex("[A-Za-z0-9_-]{1,128}")

        fun isSafeKeyPart(value: String) = SAFE_KEY_PART.matches(value)
    }
}

@Profile("local | (performance-test & nft & !production)")
@PrsdbWebComponent
class RedisMockServiceStateStore(
    private val redis: StringRedisTemplate,
) : MockServiceStateStore {
    override fun create(
        key: String,
        value: String,
        ttl: Duration,
    ) = redis.opsForValue().setIfAbsent(key, value, ttl.atLeastOneMillisecond()) == true

    override fun get(key: String): String? = redis.opsForValue().get(key)

    override fun take(key: String): String? = redis.opsForValue().getAndDelete(key)

    override fun replace(
        key: String,
        expected: String,
        value: String,
        ttl: Duration,
    ) = redis.execute(REPLACE_SCRIPT, listOf(key), expected, value, ttl.atLeastOneMillisecond().toMillis().toString()) == 1L

    private fun Duration.atLeastOneMillisecond() = if (this < MINIMUM_TTL) MINIMUM_TTL else this

    companion object {
        private val MINIMUM_TTL = Duration.ofMillis(1)

        private val REPLACE_SCRIPT =
            DefaultRedisScript(
                """
                if redis.call('GET', KEYS[1]) == ARGV[1] then
                    redis.call('SET', KEYS[1], ARGV[2], 'PX', ARGV[3])
                    return 1
                end
                return 0
                """.trimIndent(),
                Long::class.javaObjectType,
            )
    }
}
