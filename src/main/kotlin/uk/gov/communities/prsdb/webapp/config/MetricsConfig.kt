package uk.gov.communities.prsdb.webapp.config

import io.micrometer.core.instrument.config.MeterFilter
import org.springframework.context.annotation.Bean
import org.springframework.data.redis.connection.RedisConnectionFactory
import org.springframework.data.redis.core.RedisTemplate
import org.springframework.data.redis.serializer.RedisSerializer
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebConfiguration

@PrsdbWebConfiguration
class MetricsConfig {
    @Bean
    fun systemHealthImages(connectionFactory: RedisConnectionFactory): RedisTemplate<String, ByteArray> =
        RedisTemplate<String, ByteArray>().apply {
            setConnectionFactory(connectionFactory)
            keySerializer = RedisSerializer.string()
            valueSerializer = RedisSerializer.byteArray()
        }

    @Bean
    fun denyHttpServerRequestMetrics(): MeterFilter = MeterFilter.denyNameStartsWith("http.server.requests")

    @Bean
    fun allowOnlyDiagnosticMetrics(): MeterFilter =
        MeterFilter.denyUnless { id ->
            val name = id.name
            name.startsWith("jvm.") ||
                name.startsWith("process.") ||
                name.startsWith("system.cpu") ||
                name.startsWith("system.load")
        }
}
