package uk.gov.communities.prsdb.webapp.integration.localApi

import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.springframework.data.redis.connection.RedisStandaloneConfiguration
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory
import org.springframework.data.redis.core.StringRedisTemplate
import uk.gov.communities.prsdb.webapp.SharedContainers
import uk.gov.communities.prsdb.webapp.local.api.RedisMockServiceStateStore
import java.time.Duration
import java.util.UUID
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class RedisMockServiceStateStoreTests {
    private lateinit var connectionFactory: LettuceConnectionFactory
    private lateinit var redis: StringRedisTemplate
    private lateinit var store: RedisMockServiceStateStore

    @BeforeAll
    fun connect() {
        val container = SharedContainers.redis
        connectionFactory =
            LettuceConnectionFactory(RedisStandaloneConfiguration(container.host, container.getMappedPort(6379))).apply {
                afterPropertiesSet()
                start()
            }
        redis = StringRedisTemplate(connectionFactory)
        store = RedisMockServiceStateStore(redis)
    }

    @AfterAll
    fun disconnect() = connectionFactory.destroy()

    private fun key() = "prsdb:test:mock-state:{${UUID.randomUUID()}}"

    @Test
    fun `create only stores a new key and sets its expiry`() {
        val key = key()

        assertTrue(store.create(key, "first", Duration.ofMinutes(5)))
        assertFalse(store.create(key, "second", Duration.ofMinutes(5)))

        assertEquals("first", store.get(key))
        val ttl = redis.getExpire(key)
        assertTrue(ttl in 1..300, "TTL was $ttl")
    }

    @Test
    fun `take returns a value only once`() {
        val key = key()
        store.create(key, "value", Duration.ofMinutes(5))

        assertEquals("value", store.take(key))
        assertNull(store.take(key))
        assertNull(store.get(key))
    }

    @Test
    fun `replace only changes the expected value and resets its expiry`() {
        val key = key()
        store.create(key, "first", Duration.ofSeconds(30))

        assertFalse(store.replace(key, "other", "second", Duration.ofHours(1)))
        assertEquals("first", store.get(key))

        assertTrue(store.replace(key, "first", "second", Duration.ofHours(1)))
        assertEquals("second", store.get(key))
        assertTrue(redis.getExpire(key) > 30)

        assertFalse(store.replace(key(), "first", "second", Duration.ofHours(1)))
    }

    @Test
    fun `entries expire`() {
        val key = key()
        store.create(key, "value", Duration.ofMillis(50))

        Thread.sleep(200)

        assertNull(store.get(key))
    }
}
