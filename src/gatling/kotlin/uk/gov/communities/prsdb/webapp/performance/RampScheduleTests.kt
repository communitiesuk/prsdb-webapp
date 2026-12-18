package uk.gov.communities.prsdb.webapp.performance

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class RampScheduleTests {
    @Test
    fun `spike and baseline cover the same current journey families`() {
        val baseline = BaselineFamily.entries.map { it.name }.toSet()
        val spike = SpikeFamily.entries.map { it.name }.toSet()
        assertEquals(baseline, spike)
        assertTrue("OFFBOARDING" !in spike)
    }

    @Test
    fun `baseline schedules all supported families at their approved rates`() {
        val counts = BaselineLoadProfile.schedules(emptyMap()).mapValues { it.value.arrivalTimesMillis().size }
        assertEquals(
            mapOf(
                "LANDLORD" to 455,
                "SAVED" to 70,
                "PROPERTY" to 70,
                "ORGANISATION_PROFILE" to 70,
                "COMPLIANCE" to 17,
                "ORGANISATION_TEAM" to 17,
                "JOINT" to 17,
                "AGENT" to 17,
                "OPERATOR" to 17,
                "PAID_REGISTRATION" to 455,
                "COUNCIL_READ" to 17,
            ),
            counts.mapKeys { it.key.name },
        )
        assertEquals(1_222, counts.values.sum())
    }

    @Test
    fun `new family rates do not replace the original workload`() {
        val original = BaselineLoadProfile.schedules(emptyMap())
        val changed =
            BaselineLoadProfile.schedules(
                mapOf(
                    "gatling.ramp.paidRegistrationsPerMinute" to "2",
                    "gatling.ramp.councilReadsPerMinute" to "2",
                ),
            )
        val counts = changed.mapKeys { it.key.name }.mapValues { it.value.arrivalTimesMillis().size }
        assertEquals(35, counts["PAID_REGISTRATION"])
        assertEquals(35, counts["COUNCIL_READ"])
        original.filterKeys { it.name !in setOf("PAID_REGISTRATION", "COUNCIL_READ") }.forEach { (family, schedule) ->
            assertEquals(schedule, changed[family], "$family must retain its existing arrival schedule")
        }
    }

    @Test
    fun `new families reject zero negative nonfinite and malformed rates`() {
        for (key in listOf("gatling.ramp.paidRegistrationsPerMinute", "gatling.ramp.councilReadsPerMinute")) {
            for (value in listOf("0", "-1", "NaN", "Infinity", "invalid")) {
                assertFailsWith<IllegalArgumentException>("$key=$value must fail before starting workload") {
                    BaselineLoadProfile.schedules(mapOf(key to value))
                }
            }
        }
    }

    @Test
    fun `arrivals ramp up then hold at the target rate`() {
        val times = RampSchedule(perMinute = 26.0, rampSeconds = 300.0, holdSeconds = 900.0).arrivalTimesMillis()

        // 26/min for 15 minutes plus half of 26/min for 5 minutes, i.e. 390 + 65
        assertEquals(455, times.size)
        assertTrue(times.zipWithNext().all { (first, second) -> second >= first })
        assertTrue(times.last() <= 1_200_000)
    }

    @Test
    fun `arrivals are sparser during the ramp than during the hold`() {
        val times = RampSchedule(perMinute = 26.0, rampSeconds = 300.0, holdSeconds = 900.0).arrivalTimesMillis()

        val firstMinute = times.count { it < 60_000 }
        val lastMinute = times.count { it >= 1_140_000 }
        assertTrue(firstMinute < 3)
        assertTrue(lastMinute in 25..27)
    }

    @Test
    fun `spike profile preserves the approved phase boundaries and recovery duration`() {
        assertEquals(
            listOf(300_000L, 60_000L, 300_000L, 60_000L),
            SpikeLoadProfile.spikePhases.map { it.durationMillis },
        )
        assertEquals(
            listOf(1.0 to 1.0, 1.0 to 6.0, 6.0 to 6.0, 6.0 to 1.0),
            SpikeLoadProfile.spikePhases.map { it.startMultiplier to it.endMultiplier },
        )
        assertEquals(600_000L, SpikeLoadProfile.RECOVERY_DURATION_MILLIS)
    }

    @Test
    fun `all current spike families retain their phase counts`() {
        val schedules = SpikeLoadProfile.schedules()
        val expected =
            mapOf(
                SpikeFamily.LANDLORD to listOf(130, 91, 780, 91, 260),
                SpikeFamily.PAID_REGISTRATION to listOf(130, 91, 780, 91, 260),
                SpikeFamily.SAVED to listOf(20, 14, 120, 14, 40),
                SpikeFamily.PROPERTY to listOf(20, 14, 120, 14, 40),
                SpikeFamily.ORGANISATION_PROFILE to listOf(20, 14, 120, 14, 40),
                SpikeFamily.COMPLIANCE to listOf(5, 3, 30, 4, 10),
                SpikeFamily.ORGANISATION_TEAM to listOf(5, 3, 30, 4, 10),
                SpikeFamily.JOINT to listOf(5, 3, 30, 4, 10),
                SpikeFamily.AGENT to listOf(5, 3, 30, 4, 10),
                SpikeFamily.OPERATOR to listOf(5, 3, 30, 4, 10),
                SpikeFamily.COUNCIL_READ to listOf(5, 3, 30, 4, 10),
            )

        expected.forEach { (family, counts) ->
            val schedule = schedules.getValue(family)
            assertEquals(counts.take(4), SpikeLoadProfile.spikePhases.map { schedule.arrivals(it).size }, family.name)
            assertEquals(counts.last(), schedule.recoveryArrivalsMillis.size, family.name)
            assertTrue(SpikeLoadProfile.spikePhases.all { phase -> schedule.arrivals(phase).all { it in 0 until phase.durationMillis } })
            assertTrue(schedule.recoveryArrivalsMillis.all { it in 0 until SpikeLoadProfile.RECOVERY_DURATION_MILLIS })
        }

        assertEquals(listOf(350, 242, 2_100, 248), SpikeLoadProfile.spikePhaseCounts())
        assertEquals(700, SpikeLoadProfile.recoveryCount())
        assertEquals(3_640, schedules.values.sumOf { it.totalArrivals })
    }

    @Test
    fun `long spike retains all families with a fifteen minute peak and separate recovery`() {
        val schedules = SpikeLoadProfile.schedules(SpikeProfile.LONG)
        val paid = schedules.getValue(SpikeFamily.PAID_REGISTRATION)
        val team = schedules.getValue(SpikeFamily.ORGANISATION_TEAM)

        assertEquals(7_140, schedules.values.sumOf { it.spikeArrivalTimesMillis().size })
        assertEquals(2_340, paid.arrivals(SpikePhase.PEAK).size)
        assertEquals(2_912, paid.totalArrivals)
        assertEquals(112, team.totalArrivals)
        assertEquals(900_000L, SpikeProfile.LONG.peakDurationMillis)
        assertEquals(
            SpikeRegistrationMix(2_038, 874),
            SpikeLoadProfile.paidRegistrationMix(SpikeProfile.LONG).let { mix ->
                SpikeRegistrationMix(mix.sumOf { it.newRegistrations }, mix.sumOf { it.returningRegistrations })
            },
        )
        val longInventory = SpikeFixtureManifest.requirements(SpikeProfile.LONG)
        assertFailsWith<IllegalArgumentException> {
            SpikeFixtureManifest.validateScheduledRequirements(
                SpikeProfile.LONG,
                longInventory + (SpikeFixturePool.AGENT_OWNER_PROPERTY to SpikeFixtureRequirement(111, 28)),
            )
        }
        assertEquals(2_913, longInventory.getValue(SpikeFixturePool.PAID_REGISTRATION_ROWS).required)
        assertEquals(470, longInventory.getValue(SpikeFixturePool.SAVED_OWNERS).required)
        assertEquals(940, longInventory.getValue(SpikeFixturePool.SAVED_STATES).required)
        assertEquals(582, longInventory.getValue(SpikeFixturePool.PROPERTY_OWNERS).required)
        assertEquals(140, longInventory.getValue(SpikeFixturePool.AGENT_OWNER_PROPERTY).required)
        assertEquals(123, longInventory.getValue(SpikeFixturePool.OPERATOR_TARGET_PAIRS).required)
        assertEquals(113, longInventory.getValue(SpikeFixturePool.COUNCIL_READ_ACTOR_TARGETS).required)
        val available = longInventory.mapValues { (_, requirement) -> requirement.required }
        SpikeFixtureManifest.requireCapacity(available, SpikeProfile.LONG)
        for ((pool, required) in available) {
            assertFailsWith<IllegalArgumentException>("$pool must fail with one fewer long-profile fixture") {
                SpikeFixtureManifest.requireCapacity(available + (pool to required - 1), SpikeProfile.LONG)
            }
        }
        val paidStarts = SpikeLoadProfile.paidRegistrationArrivals(SpikeProfile.LONG)
        assertEquals((0 until 2_038).toList(), paidStarts.mapNotNull { it.newIdentityIndex })
        assertEquals(
            paid.spikeArrivalTimesMillis(),
            paidStarts.filter { it.phase != SpikePhase.RECOVERY }.map { it.arrivalMillis },
        )
        assertEquals(
            paid.recoveryArrivalsMillis,
            paidStarts.filter { it.phase == SpikePhase.RECOVERY }.map { it.arrivalMillis },
        )
    }

    @Test
    fun `linked registration identities cover every new arrival in both spike profiles`() {
        for ((profile, expected) in listOf(SpikeProfile.SHORT to 946, SpikeProfile.LONG to 2_038)) {
            val identities = SpikeLoadProfile.linkedRegistrationData("synthetic-linked", profile)
            val arrivals = SpikeLoadProfile.paidRegistrationArrivals(profile)
            assertEquals(expected, identities.size)
            assertEquals(expected, identities.map { it.registrationSubject }.toSet().size)
            arrivals.mapNotNull { it.newIdentityIndex }.forEach { index ->
                assertEquals("synthetic-linked-${index + 1}", identities[index].registrationSubject)
                assertEquals("Linked paid landlord: ", identities[index].requestNamePrefix)
            }
        }
    }

    @Test
    fun `spike profile selection is explicit and rejects unexpected values`() {
        assertEquals(SpikeProfile.SHORT, SpikeProfile.from(emptyMap()))
        assertEquals(SpikeProfile.LONG, SpikeProfile.from(mapOf("gatling.spike.profile" to "long")))
        for (value in listOf("", "LONG", "other")) {
            assertFailsWith<IllegalArgumentException> { SpikeProfile.from(mapOf("gatling.spike.profile" to value)) }
        }
    }

    @Test
    fun `paid registration mix uses cumulative nearest integer apportionment`() {
        assertEquals(
            listOf(
                SpikeRegistrationMix(91, 39),
                SpikeRegistrationMix(64, 27),
                SpikeRegistrationMix(546, 234),
                SpikeRegistrationMix(63, 28),
                SpikeRegistrationMix(182, 78),
            ),
            SpikeLoadProfile.paidRegistrationMix(),
        )
        assertEquals(946, SpikeLoadProfile.paidRegistrationMix().sumOf { it.newRegistrations })
        assertEquals(406, SpikeLoadProfile.paidRegistrationMix().sumOf { it.returningRegistrations })
    }

    @Test
    fun `paid registration arrivals retain phase timing and one distinct identity per new start`() {
        val starts = SpikeLoadProfile.paidRegistrationArrivals()

        assertEquals(1_352, starts.size)
        assertEquals(946, starts.count { it.newIdentityIndex != null })
        assertEquals((0 until 946).toList(), starts.mapNotNull { it.newIdentityIndex })
        assertEquals(
            listOf(91, 64, 546, 63, 182),
            SpikeLoadProfile.spikePhases.map { phase -> starts.count { it.phase == phase && it.newIdentityIndex != null } } +
                starts.count { it.phase == SpikePhase.RECOVERY && it.newIdentityIndex != null },
        )
        assertTrue(starts.filter { it.phase == SpikePhase.RECOVERY }.all { it.arrivalMillis in 0 until 600_000L })
        assertTrue(starts.filter { it.phase != SpikePhase.RECOVERY }.all { it.arrivalMillis in 0 until 720_000L })
    }

    @Test
    fun `recovery schedule restarts its arrival clock after drain`() {
        val schedule = SpikeLoadProfile.schedules().getValue(SpikeFamily.LANDLORD)

        assertEquals(260, schedule.recoveryArrivalsMillis.size)
        assertTrue(schedule.recoveryArrivalsMillis.first() in 1_000L..1_200L)
        assertTrue(schedule.recoveryArrivalsMillis.last() < SpikeLoadProfile.RECOVERY_DURATION_MILLIS)
    }

    @Test
    fun `spike rate scheduling rejects nonfinite nonpositive and out of range rates`() {
        for (rate in listOf(0.0, -1.0, Double.NaN, Double.POSITIVE_INFINITY, 26.01)) {
            assertFailsWith<IllegalArgumentException>("$rate must be rejected") {
                SpikeLoadProfile.scheduleForRate(rate)
            }
        }
    }

    @Test
    fun `spike fixture manifest includes full lifecycle reservations and rejects any undersized pool`() {
        assertEquals(1_353, SpikeFixtureManifest.requirements.getValue(SpikeFixturePool.PAID_REGISTRATION_ROWS).required)
        assertEquals(230, SpikeFixtureManifest.requirements.getValue(SpikeFixturePool.SAVED_OWNERS).required)
        assertEquals(460, SpikeFixtureManifest.requirements.getValue(SpikeFixturePool.SAVED_STATES).required)
        assertEquals(282, SpikeFixtureManifest.requirements.getValue(SpikeFixturePool.PROPERTY_OWNERS).required)
        assertEquals(63, SpikeFixtureManifest.requirements.getValue(SpikeFixturePool.ORGANISATION_REGISTRATION_SUBJECTS).required)
        assertEquals(69, SpikeFixtureManifest.requirements.getValue(SpikeFixturePool.ORGANISATION_TEAM_ADMINS).required)
        assertEquals(69, SpikeFixtureManifest.requirements.getValue(SpikeFixturePool.ORGANISATION_TEAM_ACCEPT_TOKENS).required)
        assertEquals(80, SpikeFixtureManifest.requirements.getValue(SpikeFixturePool.AGENT_OWNER_PROPERTY).required)
        assertEquals(80, SpikeFixtureManifest.requirements.getValue(SpikeFixturePool.AGENT_ACCESS_TOKENS).required)
        assertEquals(80, SpikeFixtureManifest.requirements.getValue(SpikeFixturePool.JOINT_INVITEE_SUBJECTS).required)
        assertEquals(80, SpikeFixtureManifest.requirements.getValue(SpikeFixturePool.JOINT_ACCEPT_TOKENS).required)
        assertEquals(63, SpikeFixtureManifest.requirements.getValue(SpikeFixturePool.OPERATOR_TARGET_PAIRS).required)
        assertEquals(53, SpikeFixtureManifest.requirements.getValue(SpikeFixturePool.COUNCIL_READ_ACTOR_TARGETS).required)

        val fullInventory = SpikeFixtureManifest.requirements.mapValues { (_, requirement) -> requirement.required }
        SpikeFixtureManifest.requireCapacity(fullInventory)
        for ((pool, required) in fullInventory) {
            assertFailsWith<IllegalArgumentException>("$pool must fail with one fewer fixture") {
                SpikeFixtureManifest.requireCapacity(fullInventory + (pool to required - 1))
            }
        }
    }
}
