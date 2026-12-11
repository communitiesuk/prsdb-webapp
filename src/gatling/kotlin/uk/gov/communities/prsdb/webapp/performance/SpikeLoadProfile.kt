package uk.gov.communities.prsdb.webapp.performance

import kotlin.math.floor
import kotlin.math.roundToInt

internal enum class SpikeFamily(val baselinePerMinute: Double) {
    LANDLORD(26.0),
    SAVED(4.0),
    PROPERTY(4.0),
    ORGANISATION_PROFILE(4.0),
    COMPLIANCE(1.0),
    ORGANISATION_TEAM(1.0),
    JOINT(1.0),
    AGENT(1.0),
    OPERATOR(1.0),
    PAID_REGISTRATION(26.0),
    COUNCIL_READ(1.0),
}

internal enum class SpikeProfile(val peakDurationMillis: Long) {
    SHORT(300_000),
    LONG(900_000),
    ;

    companion object {
        fun from(properties: Map<String, String>): SpikeProfile =
            when (val value = properties["gatling.spike.profile"] ?: "short") {
                "short" -> SHORT
                "long" -> LONG
                else -> throw IllegalArgumentException("Invalid gatling.spike.profile: $value")
            }
    }
}

internal enum class SpikePhase(
    val durationMillis: Long,
    val startMultiplier: Double,
    val endMultiplier: Double,
) {
    BASELINE(300_000, 1.0, 1.0),
    RAMP_UP(60_000, 1.0, 6.0),
    PEAK(300_000, 6.0, 6.0),
    RAMP_DOWN(60_000, 6.0, 1.0),
    RECOVERY(600_000, 1.0, 1.0),
    ;

    fun durationMillis(profile: SpikeProfile): Long = if (this == PEAK) profile.peakDurationMillis else durationMillis
}

internal data class SpikeFamilySchedule(
    private val phaseArrivalTimes: Map<SpikePhase, List<Long>>,
    val recoveryArrivalsMillis: List<Long>,
    private val profile: SpikeProfile,
) {
    val totalArrivals: Int = phaseArrivalTimes.values.sumOf { it.size } + recoveryArrivalsMillis.size

    fun arrivals(phase: SpikePhase): List<Long> = phaseArrivalTimes.getValue(phase)

    fun spikeArrivalTimesMillis(): List<Long> {
        var elapsedMillis = 0L
        return SpikeLoadProfile.spikePhases.flatMap { phase ->
            arrivals(phase).map { elapsedMillis + it }.also { elapsedMillis += phase.durationMillis(profile) }
        }
    }
}

internal data class SpikeRegistrationMix(val newRegistrations: Int, val returningRegistrations: Int)

internal data class SpikePaidRegistrationArrival(
    val phase: SpikePhase,
    val arrivalMillis: Long,
    val newIdentityIndex: Int?,
)

internal object SpikeLoadProfile {
    val spikePhases = SpikePhase.entries.filter { it != SpikePhase.RECOVERY }
    const val RECOVERY_DURATION_MILLIS = 600_000L
    private const val MAXIMUM_SUPPORTED_RATE_PER_MINUTE = 26.0

    fun schedules(profile: SpikeProfile = SpikeProfile.SHORT): Map<SpikeFamily, SpikeFamilySchedule> =
        SpikeFamily.entries.associateWith { scheduleForRate(it.baselinePerMinute, profile) }

    fun scheduleForRate(
        ratePerMinute: Double,
        profile: SpikeProfile = SpikeProfile.SHORT,
    ): SpikeFamilySchedule {
        require(ratePerMinute.isFinite() && ratePerMinute in 0.0..MAXIMUM_SUPPORTED_RATE_PER_MINUTE && ratePerMinute > 0) {
            "Spike rates must be finite values in (0, $MAXIMUM_SUPPORTED_RATE_PER_MINUTE]"
        }
        val phaseArrivals = schedulePhases(ratePerMinute, spikePhases, profile)
        val recovery = schedulePhases(ratePerMinute, listOf(SpikePhase.RECOVERY), profile).getValue(SpikePhase.RECOVERY)
        return SpikeFamilySchedule(phaseArrivals, recovery, profile)
    }

    fun spikePhaseCounts(): List<Int> {
        val schedules = schedules()
        return spikePhases.map { phase -> schedules.values.sumOf { it.arrivals(phase).size } }
    }

    fun recoveryCount(): Int = schedules().values.sumOf { it.recoveryArrivalsMillis.size }

    fun paidRegistrationMix(profile: SpikeProfile = SpikeProfile.SHORT): List<SpikeRegistrationMix> {
        val paid = schedules(profile).getValue(SpikeFamily.PAID_REGISTRATION)
        val startsByPhase = spikePhases.map { paid.arrivals(it).size } + paid.recoveryArrivalsMillis.size
        var cumulativeStarts = 0
        var cumulativeNew = 0
        return startsByPhase.map { starts ->
            cumulativeStarts += starts
            val newThroughPhase = (cumulativeStarts * 0.7).roundToInt()
            val newInPhase = newThroughPhase - cumulativeNew
            cumulativeNew = newThroughPhase
            SpikeRegistrationMix(newInPhase, starts - newInPhase)
        }
    }

    fun paidRegistrationArrivals(profile: SpikeProfile = SpikeProfile.SHORT): List<SpikePaidRegistrationArrival> {
        val paid = schedules(profile).getValue(SpikeFamily.PAID_REGISTRATION)
        val result = mutableListOf<SpikePaidRegistrationArrival>()
        var elapsedMillis = 0L
        var cumulativeStarts = 0
        var cumulativeNew = 0
        var linkedNewIdentityIndex = 0

        fun addArrival(
            phase: SpikePhase,
            arrivalMillis: Long,
        ) {
            cumulativeStarts += 1
            val newThroughArrival = (cumulativeStarts * 0.7).roundToInt()
            val newIdentityIndex = if (newThroughArrival > cumulativeNew) linkedNewIdentityIndex++ else null
            cumulativeNew = newThroughArrival
            result += SpikePaidRegistrationArrival(phase, arrivalMillis, newIdentityIndex)
        }

        spikePhases.forEach { phase ->
            paid.arrivals(phase).forEach { addArrival(phase, elapsedMillis + it) }
            elapsedMillis += phase.durationMillis(profile)
        }
        paid.recoveryArrivalsMillis.forEach { addArrival(SpikePhase.RECOVERY, it) }
        return result
    }

    fun linkedRegistrationData(
        subjectPrefix: String,
        profile: SpikeProfile,
    ): List<BasicIterationData> =
        (1..paidRegistrationArrivals(profile).count { it.newIdentityIndex != null }).map {
            BasicIterationData.forPass(subjectPrefix, it).copy(requestNamePrefix = "Linked paid landlord: ")
        }

    private fun schedulePhases(
        ratePerMinute: Double,
        phases: List<SpikePhase>,
        profile: SpikeProfile,
    ): Map<SpikePhase, List<Long>> {
        var cumulativeExpected = 0.0
        var threshold = 0.5
        val result = linkedMapOf<SpikePhase, List<Long>>()
        phases.forEach { phase ->
            val durationMillis = phase.durationMillis(profile)
            val phaseExpected = expectedArrivals(ratePerMinute, phase, durationMillis.toDouble(), durationMillis)
            val phaseEnd = cumulativeExpected + phaseExpected
            val arrivals = mutableListOf<Long>()
            while (threshold < phaseEnd) {
                if (threshold >= cumulativeExpected) {
                    arrivals += arrivalOffsetMillis(ratePerMinute, phase, threshold - cumulativeExpected, durationMillis)
                }
                threshold += 1.0
            }
            result[phase] = arrivals
            cumulativeExpected = phaseEnd
        }
        return result
    }

    private fun arrivalOffsetMillis(
        ratePerMinute: Double,
        phase: SpikePhase,
        targetExpectedArrivals: Double,
        durationMillis: Long,
    ): Long {
        if (targetExpectedArrivals <= 0.0) return 0
        var low = 0.0
        var high = durationMillis.toDouble()
        repeat(64) {
            val middle = (low + high) / 2.0
            if (expectedArrivals(ratePerMinute, phase, middle, durationMillis) < targetExpectedArrivals) low = middle else high = middle
        }
        return floor(low).toLong().coerceIn(0, durationMillis - 1)
    }

    private fun expectedArrivals(
        ratePerMinute: Double,
        phase: SpikePhase,
        elapsedMillis: Double,
        durationMillis: Long,
    ): Double {
        val duration = durationMillis.toDouble()
        val slope = (phase.endMultiplier - phase.startMultiplier) / duration
        val multiplierMillis = phase.startMultiplier * elapsedMillis + slope * elapsedMillis * elapsedMillis / 2.0
        return ratePerMinute * multiplierMillis / 60_000.0
    }
}

internal enum class SpikeFixturePool {
    PAID_REGISTRATION_ROWS,
    PAID_FREE_ADDRESSES,
    PAID_FREE_UPRNS,
    STANDALONE_LANDLORD_SUBJECTS,
    LINKED_NEW_SUBJECTS,
    PAID_SEEDED_OWNER_ROWS,
    SAVED_OWNERS,
    SAVED_STATES,
    PROPERTY_OWNERS,
    ORGANISATION_PROFILE_ADMINS,
    ORGANISATION_PROFILE_ORGANISATIONS,
    ORGANISATION_REGISTRATION_SUBJECTS,
    ORGANISATION_TEAM_ADMINS,
    ORGANISATION_TEAM_ORGANISATIONS,
    ORGANISATION_TEAM_ACCEPT_SUBJECTS,
    ORGANISATION_TEAM_ACCEPT_TOKENS,
    ORGANISATION_TEAM_LOAD_INVITATIONS,
    AGENT_OWNER_PROPERTY,
    AGENT_ACCESS_TOKENS,
    JOINT_OWNER_PROPERTY,
    JOINT_INVITEE_SUBJECTS,
    JOINT_ACCEPT_TOKENS,
    OPERATOR_TARGET_PAIRS,
    COUNCIL_READ_ACTOR_TARGETS,
    EXISTING_PROPERTY_WITNESSES,
    BASIC_SEEDED_PROFILE_ACTOR,
}

internal data class SpikeFixtureRequirement(
    val measuredAndRecovery: Int,
    val additionalReservations: Int,
) {
    val required: Int = measuredAndRecovery + additionalReservations
}

internal object SpikeFixtureManifest {
    val requirements =
        linkedMapOf(
            SpikeFixturePool.PAID_REGISTRATION_ROWS to SpikeFixtureRequirement(1_352, 1),
            SpikeFixturePool.PAID_FREE_ADDRESSES to SpikeFixtureRequirement(1_352, 1),
            SpikeFixturePool.PAID_FREE_UPRNS to SpikeFixtureRequirement(1_352, 1),
            SpikeFixturePool.STANDALONE_LANDLORD_SUBJECTS to SpikeFixtureRequirement(1_352, 11),
            SpikeFixturePool.LINKED_NEW_SUBJECTS to SpikeFixtureRequirement(946, 0),
            SpikeFixturePool.PAID_SEEDED_OWNER_ROWS to SpikeFixtureRequirement(1_353, 0),
            SpikeFixturePool.SAVED_OWNERS to SpikeFixtureRequirement(208, 22),
            SpikeFixturePool.SAVED_STATES to SpikeFixtureRequirement(460, 0),
            SpikeFixturePool.PROPERTY_OWNERS to SpikeFixtureRequirement(260, 22),
            SpikeFixturePool.ORGANISATION_PROFILE_ADMINS to SpikeFixtureRequirement(208, 22),
            SpikeFixturePool.ORGANISATION_PROFILE_ORGANISATIONS to SpikeFixtureRequirement(208, 22),
            SpikeFixturePool.ORGANISATION_REGISTRATION_SUBJECTS to SpikeFixtureRequirement(52, 11),
            SpikeFixturePool.ORGANISATION_TEAM_ADMINS to SpikeFixtureRequirement(52, 17),
            SpikeFixturePool.ORGANISATION_TEAM_ORGANISATIONS to SpikeFixtureRequirement(52, 17),
            SpikeFixturePool.ORGANISATION_TEAM_ACCEPT_SUBJECTS to SpikeFixtureRequirement(52, 17),
            SpikeFixturePool.ORGANISATION_TEAM_ACCEPT_TOKENS to SpikeFixtureRequirement(52, 17),
            SpikeFixturePool.ORGANISATION_TEAM_LOAD_INVITATIONS to SpikeFixtureRequirement(52, 0),
            SpikeFixturePool.AGENT_OWNER_PROPERTY to SpikeFixtureRequirement(52, 28),
            SpikeFixturePool.AGENT_ACCESS_TOKENS to SpikeFixtureRequirement(52, 28),
            SpikeFixturePool.JOINT_OWNER_PROPERTY to SpikeFixtureRequirement(52, 28),
            SpikeFixturePool.JOINT_INVITEE_SUBJECTS to SpikeFixtureRequirement(52, 28),
            SpikeFixturePool.JOINT_ACCEPT_TOKENS to SpikeFixtureRequirement(52, 28),
            SpikeFixturePool.OPERATOR_TARGET_PAIRS to SpikeFixtureRequirement(52, 11),
            SpikeFixturePool.COUNCIL_READ_ACTOR_TARGETS to SpikeFixtureRequirement(52, 1),
            SpikeFixturePool.EXISTING_PROPERTY_WITNESSES to SpikeFixtureRequirement(575, 0),
            SpikeFixturePool.BASIC_SEEDED_PROFILE_ACTOR to SpikeFixtureRequirement(1, 0),
        )

    fun requirements(profile: SpikeProfile): Map<SpikeFixturePool, SpikeFixtureRequirement> {
        if (profile == SpikeProfile.SHORT) return requirements
        return requirements +
            mapOf(
                SpikeFixturePool.PAID_REGISTRATION_ROWS to SpikeFixtureRequirement(2_912, 1),
                SpikeFixturePool.PAID_FREE_ADDRESSES to SpikeFixtureRequirement(2_912, 1),
                SpikeFixturePool.PAID_FREE_UPRNS to SpikeFixtureRequirement(2_912, 1),
                SpikeFixturePool.STANDALONE_LANDLORD_SUBJECTS to SpikeFixtureRequirement(2_912, 11),
                SpikeFixturePool.LINKED_NEW_SUBJECTS to SpikeFixtureRequirement(2_038, 0),
                SpikeFixturePool.PAID_SEEDED_OWNER_ROWS to SpikeFixtureRequirement(2_913, 0),
                SpikeFixturePool.SAVED_OWNERS to SpikeFixtureRequirement(448, 22),
                SpikeFixturePool.SAVED_STATES to SpikeFixtureRequirement(940, 0),
                SpikeFixturePool.PROPERTY_OWNERS to SpikeFixtureRequirement(560, 22),
                SpikeFixturePool.ORGANISATION_PROFILE_ADMINS to SpikeFixtureRequirement(448, 22),
                SpikeFixturePool.ORGANISATION_PROFILE_ORGANISATIONS to SpikeFixtureRequirement(448, 22),
                SpikeFixturePool.ORGANISATION_REGISTRATION_SUBJECTS to SpikeFixtureRequirement(112, 11),
                SpikeFixturePool.ORGANISATION_TEAM_ADMINS to SpikeFixtureRequirement(112, 17),
                SpikeFixturePool.ORGANISATION_TEAM_ORGANISATIONS to SpikeFixtureRequirement(112, 17),
                SpikeFixturePool.ORGANISATION_TEAM_ACCEPT_SUBJECTS to SpikeFixtureRequirement(112, 17),
                SpikeFixturePool.ORGANISATION_TEAM_ACCEPT_TOKENS to SpikeFixtureRequirement(112, 17),
                SpikeFixturePool.ORGANISATION_TEAM_LOAD_INVITATIONS to SpikeFixtureRequirement(112, 0),
                SpikeFixturePool.AGENT_OWNER_PROPERTY to SpikeFixtureRequirement(112, 28),
                SpikeFixturePool.AGENT_ACCESS_TOKENS to SpikeFixtureRequirement(112, 28),
                SpikeFixturePool.JOINT_OWNER_PROPERTY to SpikeFixtureRequirement(112, 28),
                SpikeFixturePool.JOINT_INVITEE_SUBJECTS to SpikeFixtureRequirement(112, 28),
                SpikeFixturePool.JOINT_ACCEPT_TOKENS to SpikeFixtureRequirement(112, 28),
                SpikeFixturePool.OPERATOR_TARGET_PAIRS to SpikeFixtureRequirement(112, 11),
                SpikeFixturePool.COUNCIL_READ_ACTOR_TARGETS to SpikeFixtureRequirement(112, 1),
                SpikeFixturePool.EXISTING_PROPERTY_WITNESSES to SpikeFixtureRequirement(1_115, 0),
            )
    }

    fun requireCapacity(
        available: Map<SpikeFixturePool, Int>,
        profile: SpikeProfile = SpikeProfile.SHORT,
    ) {
        val requirements = requirements(profile)
        validateScheduledRequirements(profile, requirements)
        requirements.forEach { (pool, requirement) ->
            val count = available[pool] ?: 0
            require(count >= requirement.required) {
                "$pool requires ${requirement.required} isolated fixtures; found $count"
            }
        }
    }

    fun validateScheduledRequirements(
        profile: SpikeProfile,
        requirements: Map<SpikeFixturePool, SpikeFixtureRequirement>,
    ) {
        val schedules = SpikeLoadProfile.schedules(profile)
        val pools =
            mapOf(
                SpikeFixturePool.PAID_REGISTRATION_ROWS to SpikeFamily.PAID_REGISTRATION,
                SpikeFixturePool.PAID_FREE_ADDRESSES to SpikeFamily.PAID_REGISTRATION,
                SpikeFixturePool.PAID_FREE_UPRNS to SpikeFamily.PAID_REGISTRATION,
                SpikeFixturePool.STANDALONE_LANDLORD_SUBJECTS to SpikeFamily.LANDLORD,
                SpikeFixturePool.SAVED_OWNERS to SpikeFamily.SAVED,
                SpikeFixturePool.ORGANISATION_PROFILE_ADMINS to SpikeFamily.ORGANISATION_PROFILE,
                SpikeFixturePool.ORGANISATION_PROFILE_ORGANISATIONS to SpikeFamily.ORGANISATION_PROFILE,
                SpikeFixturePool.ORGANISATION_REGISTRATION_SUBJECTS to SpikeFamily.ORGANISATION_TEAM,
                SpikeFixturePool.ORGANISATION_TEAM_ADMINS to SpikeFamily.ORGANISATION_TEAM,
                SpikeFixturePool.ORGANISATION_TEAM_ORGANISATIONS to SpikeFamily.ORGANISATION_TEAM,
                SpikeFixturePool.ORGANISATION_TEAM_ACCEPT_SUBJECTS to SpikeFamily.ORGANISATION_TEAM,
                SpikeFixturePool.ORGANISATION_TEAM_ACCEPT_TOKENS to SpikeFamily.ORGANISATION_TEAM,
                SpikeFixturePool.ORGANISATION_TEAM_LOAD_INVITATIONS to SpikeFamily.ORGANISATION_TEAM,
                SpikeFixturePool.AGENT_OWNER_PROPERTY to SpikeFamily.AGENT,
                SpikeFixturePool.AGENT_ACCESS_TOKENS to SpikeFamily.AGENT,
                SpikeFixturePool.JOINT_OWNER_PROPERTY to SpikeFamily.JOINT,
                SpikeFixturePool.JOINT_INVITEE_SUBJECTS to SpikeFamily.JOINT,
                SpikeFixturePool.JOINT_ACCEPT_TOKENS to SpikeFamily.JOINT,
                SpikeFixturePool.OFFBOARDING_OWNER_PROPERTY to SpikeFamily.OFFBOARDING,
                SpikeFixturePool.OPERATOR_TARGET_PAIRS to SpikeFamily.OPERATOR,
                SpikeFixturePool.COUNCIL_READ_ACTOR_TARGETS to SpikeFamily.COUNCIL_READ,
            )
        pools.forEach { (pool, family) ->
            require(requirements.getValue(pool).measuredAndRecovery == schedules.getValue(family).totalArrivals) {
                "$pool does not match the $family spike and recovery schedule"
            }
        }
        val propertyDemand =
            schedules.getValue(SpikeFamily.PROPERTY).totalArrivals + schedules.getValue(SpikeFamily.COMPLIANCE).totalArrivals
        require(requirements.getValue(SpikeFixturePool.PROPERTY_OWNERS).measuredAndRecovery == propertyDemand) {
            "Property fixture demand does not match the spike and recovery schedule"
        }
        val linkedDemand = SpikeLoadProfile.paidRegistrationMix(profile).sumOf { it.newRegistrations }
        require(requirements.getValue(SpikeFixturePool.LINKED_NEW_SUBJECTS).measuredAndRecovery == linkedDemand) {
            "Linked registration fixture demand does not match the spike and recovery schedule"
        }
    }
}
