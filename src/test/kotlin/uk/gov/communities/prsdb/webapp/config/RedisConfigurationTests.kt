package uk.gov.communities.prsdb.webapp.config

import org.junit.jupiter.api.Test
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.context.config.ConfigDataEnvironmentPostProcessor
import org.springframework.boot.data.redis.autoconfigure.DataRedisAutoConfiguration
import org.springframework.boot.test.context.runner.ApplicationContextRunner
import org.springframework.core.env.SystemEnvironmentPropertySource
import org.springframework.data.redis.connection.RedisNode
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory
import org.springframework.mock.env.MockEnvironment
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RedisConfigurationTests {
    private fun runner(
        variables: Map<String, Any> = emptyMap(),
        profiles: Array<String> = arrayOf("default"),
    ): ApplicationContextRunner {
        val environment =
            MockEnvironment()
                .withProperty("spring.config.location", "file:src/main/resources/application.yml")
                .withProperty("ELASTICACHE_URL", "redis.example.test")
                .withProperty("ELASTICACHE_PORT", "6379")
                .withProperty("ELASTICACHE_PASSWORD", "synthetic-password")
        environment.setActiveProfiles(*profiles)
        environment.propertySources.addFirst(SystemEnvironmentPropertySource("synthetic-systemEnvironment", variables))

        return ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(DataRedisAutoConfiguration::class.java))
            .withInitializer { context ->
                context.environment = environment
                ConfigDataEnvironmentPostProcessor.applyTo(context.environment)
            }
    }

    @Test
    fun `default profile retains standalone Redis without cluster opt in`() {
        listOf(
            emptyMap<String, Any>(),
            mapOf<String, Any>("ELASTICACHE_CLUSTER_NODES" to ""),
            mapOf<String, Any>("ELASTICACHE_CLUSTER_NODES" to "ignored.example.test:6379"),
        ).forEach { variables ->
            runner(variables).run { context ->
                assertNull(context.startupFailure)
                val factory = context.getBean(LettuceConnectionFactory::class.java)
                assertNull(factory.clusterConfiguration)
                assertEquals("redis.example.test", factory.hostName)
                assertEquals(6379, factory.port)
                assertTrue(factory.clientConfiguration.isUseSsl)
            }
        }
    }

    @Test
    fun `cluster profile binds application nodes and preserves authentication and TLS`() {
        runner(
            variables =
                mapOf(
                    "ELASTICACHE_CLUSTER_NODES" to "valkey-a.example.test:6379,valkey-b.example.test:6379",
                    "ELASTICACHE_USERNAME" to "cache-user",
                ),
            profiles = arrayOf("default", "redis-cluster"),
        ).run { context ->
            assertNull(context.startupFailure)
            val factory = context.getBean(LettuceConnectionFactory::class.java)
            val cluster = assertNotNull(factory.clusterConfiguration)
            assertEquals(
                setOf(RedisNode("valkey-a.example.test", 6379), RedisNode("valkey-b.example.test", 6379)),
                cluster.clusterNodes,
            )
            assertEquals("cache-user", cluster.username)
            assertEquals("synthetic-password", String(cluster.password.get()))
            assertTrue(factory.clientConfiguration.isUseSsl)
        }
    }

    @Test
    fun `cluster profile requires the application node variable`() {
        runner(profiles = arrayOf("default", "redis-cluster")).run { context ->
            assertNotNull(context.startupFailure)
        }
    }

    @Test
    fun `empty cluster nodes do not fall back to standalone Redis`() {
        runner(
            variables = mapOf("ELASTICACHE_CLUSTER_NODES" to ""),
            profiles = arrayOf("default", "redis-cluster"),
        ).run { context ->
            assertNotNull(context.startupFailure)
        }
    }

    @Test
    fun `native Spring cluster variable remains supported`() {
        runner(variables = mapOf("SPRING_DATA_REDIS_CLUSTER_NODES" to "native.example.test:6379")).run { context ->
            assertNull(context.startupFailure)
            val cluster = assertNotNull(context.getBean(LettuceConnectionFactory::class.java).clusterConfiguration)
            assertEquals(setOf(RedisNode("native.example.test", 6379)), cluster.clusterNodes)
        }
    }

    @Test
    fun `native Spring cluster variable overrides the YAML mapping`() {
        runner(
            variables =
                mapOf(
                    "ELASTICACHE_CLUSTER_NODES" to "alias.example.test:6379",
                    "SPRING_DATA_REDIS_CLUSTER_NODES" to "native.example.test:6379",
                ),
            profiles = arrayOf("default", "redis-cluster"),
        ).run { context ->
            assertNull(context.startupFailure)
            val cluster = assertNotNull(context.getBean(LettuceConnectionFactory::class.java).clusterConfiguration)
            assertEquals(setOf(RedisNode("native.example.test", 6379)), cluster.clusterNodes)
        }
    }

    @Test
    fun `native Spring cluster variable works with the cluster profile when the alias is absent`() {
        runner(
            variables = mapOf("SPRING_DATA_REDIS_CLUSTER_NODES" to "native.example.test:6379"),
            profiles = arrayOf("default", "redis-cluster"),
        ).run { context ->
            assertNull(context.startupFailure)
            val cluster = assertNotNull(context.getBean(LettuceConnectionFactory::class.java).clusterConfiguration)
            assertEquals(setOf(RedisNode("native.example.test", 6379)), cluster.clusterNodes)
        }
    }

    @Test
    fun `local profile retains standalone Redis configuration`() {
        runner(
            variables = mapOf("REDIS_PORT" to "6385"),
            profiles = arrayOf("local"),
        ).run { context ->
            assertNull(context.startupFailure)
            val factory = context.getBean(LettuceConnectionFactory::class.java)
            assertNull(factory.clusterConfiguration)
            assertEquals("localhost", factory.hostName)
            assertEquals(6385, factory.port)
            assertFalse(factory.clientConfiguration.isUseSsl)
        }
    }
}
