package uk.gov.communities.prsdb.webapp.local.api

import java.time.Clock
import java.time.Duration
import java.time.Instant

class InMemoryMockServiceStateStore(
    private val clock: Clock = Clock.systemUTC(),
) : MockServiceStateStore {
    private class Entry(
        val value: String,
        val expiresAt: Instant,
        val ttl: Duration,
    )

    private val entries = HashMap<String, Entry>()

    val keys: Set<String>
        @Synchronized get() = live().keys.toSet()

    @Synchronized
    fun ttl(key: String): Duration? = live()[key]?.ttl

    @Synchronized
    override fun create(
        key: String,
        value: String,
        ttl: Duration,
    ): Boolean {
        if (live().containsKey(key)) return false
        entries[key] = entry(value, ttl)
        return true
    }

    @Synchronized
    override fun get(key: String): String? = live()[key]?.value

    @Synchronized
    override fun take(key: String): String? = live().remove(key)?.value

    @Synchronized
    override fun replace(
        key: String,
        expected: String,
        value: String,
        ttl: Duration,
    ): Boolean {
        if (live()[key]?.value != expected) return false
        entries[key] = entry(value, ttl)
        return true
    }

    private fun entry(
        value: String,
        ttl: Duration,
    ): Entry {
        require(ttl.isPositive) { "Mock state must expire" }
        return Entry(value, clock.instant().plus(ttl), ttl)
    }

    private fun live(): MutableMap<String, Entry> {
        val now = clock.instant()
        entries.values.removeIf { !it.expiresAt.isAfter(now) }
        return entries
    }
}
