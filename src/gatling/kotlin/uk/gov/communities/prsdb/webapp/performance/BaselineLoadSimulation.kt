package uk.gov.communities.prsdb.webapp.performance

import io.gatling.javaapi.core.CoreDsl.atOnceUsers
import io.gatling.javaapi.core.CoreDsl.details
import io.gatling.javaapi.core.CoreDsl.global
import io.gatling.javaapi.core.CoreDsl.nothingFor
import io.gatling.javaapi.core.CoreDsl.scenario
import io.gatling.javaapi.core.PopulationBuilder
import io.gatling.javaapi.core.ScenarioBuilder
import io.gatling.javaapi.core.Simulation
import io.gatling.javaapi.http.HttpDsl.flushCookieJar
import io.gatling.javaapi.http.HttpDsl.http
import java.nio.file.Files
import java.nio.file.Path
import java.time.Duration

internal enum class BaselineSimulationStage {
    BASELINE,
    SPIKE,
    RECOVERY,
}

open class BaselineLoadSimulation internal constructor(private val simulationStage: BaselineSimulationStage) : Simulation() {
    constructor() : this(BaselineSimulationStage.BASELINE)

    init {
        val properties = System.getProperties().stringPropertyNames().associateWith { System.getProperty(it) }
        val config = BasicRunConfig.from(properties).copy(thinkTime = Duration.ofSeconds(2))
        val registrationSubject =
            requireNotNull(properties["gatling.basic.registrationSubject"]?.takeIf { it.isNotBlank() }) {
                "gatling.basic.registrationSubject must be provided for the registration journey"
            }
        val spikeProfile = SpikeProfile.from(properties)
        val spikeSchedules =
            if (simulationStage == BaselineSimulationStage.BASELINE) emptyMap() else SpikeLoadProfile.schedules(spikeProfile)
        val spikeCounts = spikeSchedules.mapValues { (_, schedule) -> SpikeLoadProfile.spikePhases.sumOf { schedule.arrivals(it).size } }
        val recoveryCounts = spikeSchedules.mapValues { (_, schedule) -> schedule.recoveryArrivalsMillis.size }
        val schedules =
            when (simulationStage) {
                BaselineSimulationStage.BASELINE -> BaselineLoadProfile.schedules(properties).mapValues { it.value.arrivalTimesMillis() }
                BaselineSimulationStage.SPIKE -> spikeSchedules.mapValues { it.value.spikeArrivalTimesMillis() }
                BaselineSimulationStage.RECOVERY -> spikeSchedules.mapValues { it.value.recoveryArrivalsMillis }
            }.mapKeys { (family, _) -> BaselineFamily.valueOf(family.name) }

        fun times(family: BaselineFamily) = schedules.getValue(family)

        fun allCount(family: BaselineFamily): Int =
            if (simulationStage == BaselineSimulationStage.BASELINE) {
                times(family).size
            } else {
                spikeCounts.getValue(SpikeFamily.valueOf(family.name)) + recoveryCounts.getValue(SpikeFamily.valueOf(family.name))
            }

        fun precedingSpikeCount(family: BaselineFamily): Int =
            if (simulationStage == BaselineSimulationStage.RECOVERY) spikeCounts.getValue(SpikeFamily.valueOf(family.name)) else 0

        val registrationTimes = times(BaselineFamily.LANDLORD)
        val updateTimes = times(BaselineFamily.SAVED)
        val propertyTimes = times(BaselineFamily.PROPERTY)
        val profileTimes = times(BaselineFamily.ORGANISATION_PROFILE)
        val complianceTimes = times(BaselineFamily.COMPLIANCE)
        val teamTimes = times(BaselineFamily.ORGANISATION_TEAM)
        val jointTimes = times(BaselineFamily.JOINT)
        val agentTimes = times(BaselineFamily.AGENT)
        val operatorTimes = times(BaselineFamily.OPERATOR)
        val offboardingTimes = times(BaselineFamily.OFFBOARDING)
        val paidRegistrationTimes = times(BaselineFamily.PAID_REGISTRATION)
        val councilReadTimes = times(BaselineFamily.COUNCIL_READ)
        val offset = properties["gatling.ramp.fixtureOffset"]?.toInt() ?: 22
        require(offset >= 22) { "Baseline ramp fixtures must skip the correctness-stage allocations" }
        val operatorOffset = properties["gatling.ramp.operatorFixtureOffset"]?.toInt() ?: config.iterations + 1
        require(operatorOffset >= config.iterations + 1) { "Operator ramp fixtures must skip correctness-stage targets" }
        val paidOffset = properties["gatling.registration.fixtureOffset"]?.toInt() ?: 1
        val councilOffset = properties["gatling.council.fixtureOffset"]?.toInt() ?: 1
        require(paidOffset >= 1 && councilOffset >= 1) { "Paid and council ramp fixtures must skip their warmup allocations" }
        val paymentBase =
            PaymentJourney.baseUrl(
                properties["gatling.registration.paymentBaseUrl"] ?: "${config.baseUrl}/local/gov-uk-pay",
                config.target,
                config.baseUrl,
            )
        val councilSimulator =
            requireNotNull(properties["gatling.council.simulatorUrl"]?.takeIf { it.isNotBlank() }) {
                "gatling.council.simulatorUrl must identify the internal-access mock"
            }
        require(properties["gatling.council.emailDeliveryStub"] == "true") {
            "Operator invitations require gatling.council.emailDeliveryStub=true"
        }
        val password = requireNotNull(properties["gatling.agent.password"]?.takeIf { it.isNotBlank() })
        val runId =
            requireNotNull(properties["gatling.organisation.runId"]?.takeIf { it.matches(Regex("[a-z0-9-]{1,40}")) })
        val certificatePath =
            requireNotNull(properties["gatling.registration.certificatePath"]?.takeIf { Files.isRegularFile(Path.of(it)) }) {
                "A synthetic PDF certificate is required for compliance uploads"
            }

        fun fixtureJson(key: String) =
            Files.readString(
                Path.of(requireNotNull(properties[key]?.takeIf { it.isNotBlank() }) { "$key must identify a read-only fixture export" }),
            )

        val savedPool = SavedRegistrationFixture.parse(fixtureJson("gatling.saved.fixturePath"), offset + allCount(BaselineFamily.SAVED))
        val savedFixtures = WorkloadReservations.window(savedPool, offset + precedingSpikeCount(BaselineFamily.SAVED), updateTimes.size)
        val propertyPool =
            CompletedPropertyFixture.parse(
                fixtureJson("gatling.property.fixturePath"),
                offset + allCount(BaselineFamily.PROPERTY) + allCount(BaselineFamily.COMPLIANCE),
            )
        val propertyFixtures =
            WorkloadReservations.window(
                propertyPool,
                offset + precedingSpikeCount(BaselineFamily.PROPERTY) + precedingSpikeCount(BaselineFamily.COMPLIANCE),
                propertyTimes.size + complianceTimes.size,
            )
        val organisationPool =
            OrganisationFixture.parse(
                fixtureJson("gatling.organisation.fixturePath"),
                offset + allCount(BaselineFamily.ORGANISATION_PROFILE),
            )
        val organisationFixtures =
            WorkloadReservations.window(
                organisationPool,
                offset + precedingSpikeCount(BaselineFamily.ORGANISATION_PROFILE),
                profileTimes.size,
            )
        val teamPool =
            OrganisationFixture.parse(fixtureJson("gatling.organisation.operationsFixturePath"), allCount(BaselineFamily.ORGANISATION_TEAM))
        val teamFixtures =
            WorkloadReservations.window(
                teamPool,
                precedingSpikeCount(BaselineFamily.ORGANISATION_TEAM),
                teamTimes.size,
            )
        require(teamFixtures.all { it.invitationToken != null }) { "Organisation team invitations must be prepared via HTTP" }
        val jointPool = JointLandlordFixture.parseInvitations(fixtureJson("gatling.joint.fixturePath"), allCount(BaselineFamily.JOINT))
        val jointFixtures = WorkloadReservations.window(jointPool, precedingSpikeCount(BaselineFamily.JOINT), jointTimes.size)
        val agentPool =
            AgentFixture.parseAccessFixtures(fixtureJson("gatling.agent.accessFixturePath"), allCount(BaselineFamily.AGENT), false)
        val agentFixtures = WorkloadReservations.window(agentPool, precedingSpikeCount(BaselineFamily.AGENT), agentTimes.size)
        val operatorPool =
            OperatorFixture.parse(fixtureJson("gatling.operator.fixturePath"), operatorOffset + allCount(BaselineFamily.OPERATOR))
        val operatorFixtures =
            WorkloadReservations.window(operatorPool, operatorOffset + precedingSpikeCount(BaselineFamily.OPERATOR), operatorTimes.size)
        val offboardingPool = OffboardingFixture.parse(fixtureJson("gatling.offboarding.fixturePath"), allCount(BaselineFamily.OFFBOARDING))
        val offboardingFixtures =
            WorkloadReservations.window(offboardingPool, precedingSpikeCount(BaselineFamily.OFFBOARDING), offboardingTimes.size)
        val paidFixtureJson = fixtureJson("gatling.registration.fixturePath")
        val paidFixtureCount = paidOffset + allCount(BaselineFamily.PAID_REGISTRATION)
        val paidPool =
            if (simulationStage == BaselineSimulationStage.BASELINE) {
                RegistrationFixture.parse(paidFixtureJson, paidFixtureCount)
            } else {
                val maximumFixtures = if (spikeProfile == SpikeProfile.LONG) 2_913 else 1_353
                RegistrationFixture.parse(paidFixtureJson, paidFixtureCount, maximumFixtures)
            }
        val paidFixtures =
            WorkloadReservations.window(
                paidPool,
                paidOffset + precedingSpikeCount(BaselineFamily.PAID_REGISTRATION),
                paidRegistrationTimes.size,
            )
        val activePaidStarts =
            when (simulationStage) {
                BaselineSimulationStage.BASELINE -> emptyList()
                BaselineSimulationStage.SPIKE ->
                    SpikeLoadProfile.paidRegistrationArrivals(spikeProfile).filter { it.phase != SpikePhase.RECOVERY }
                BaselineSimulationStage.RECOVERY ->
                    SpikeLoadProfile.paidRegistrationArrivals(spikeProfile).filter { it.phase == SpikePhase.RECOVERY }
            }
        if (simulationStage != BaselineSimulationStage.BASELINE) {
            require(activePaidStarts.map { it.arrivalMillis } == paidRegistrationTimes) {
                "Paid registration arrivals must match the selected spike stage schedule"
            }
        }
        val councilPool =
            CouncilFixture.parseReads(fixtureJson("gatling.council.fixturePath"), councilOffset + allCount(BaselineFamily.COUNCIL_READ))
        val councilFixtures =
            WorkloadReservations.window(
                councilPool,
                councilOffset + precedingSpikeCount(BaselineFamily.COUNCIL_READ),
                councilReadTimes.size,
            )
        val reservations = WorkloadReservations()
        reservations.reserve(subjects = savedPool.map { it.subject })
        reservations.reserve(
            subjects = propertyPool.map { it.subject },
            properties = propertyPool.map { it.propertyOwnershipId },
            addresses = propertyPool.map { it.address },
        )
        reservations.reserve(
            subjects = organisationPool.map { it.subject },
            organisations = organisationPool.map { it.organisationId },
        )
        reservations.reserve(
            subjects =
                teamFixtures.flatMap {
                    listOf(
                        it.subject,
                        OrganisationOperationsJourney.acceptSubject(runId, it),
                        "$registrationSubject-organisation-${it.organisationId}",
                    )
                },
            organisations = teamFixtures.map { it.organisationId },
            invitations = teamFixtures.map { it.invitationToken },
        )
        reservations.reserve(
            subjects = jointFixtures.flatMap { listOf(it.ownerSubject, requireNotNull(it.inviteeSubject)) },
            properties = jointFixtures.map { it.propertyOwnershipId },
            addresses = jointFixtures.map { it.address },
            invitations = jointFixtures.map { it.token },
        )
        reservations.reserve(
            subjects = agentFixtures.map { it.ownerSubject },
            properties = agentFixtures.map { it.propertyOwnershipId },
            addresses = agentFixtures.map { it.address },
            invitations = agentFixtures.map { it.token },
        )
        reservations.reserve(subjects = operatorPool.flatMap { listOf(it.subject, it.targetSubject) })
        reservations.reserve(
            subjects = offboardingFixtures.map { it.subject },
            properties = offboardingFixtures.map { it.propertyOwnershipId },
            addresses = offboardingFixtures.map { it.address },
        )
        val allRegistrationsData = (1..allCount(BaselineFamily.LANDLORD)).map { BasicIterationData.forPass(registrationSubject, it) }
        val registrationsData =
            WorkloadReservations.window(
                allRegistrationsData,
                precedingSpikeCount(BaselineFamily.LANDLORD),
                registrationTimes.size,
            )
        reservations.reserve(subjects = allRegistrationsData.map { it.registrationSubject })
        val linkedRegistrationData =
            if (simulationStage == BaselineSimulationStage.BASELINE) {
                emptyList()
            } else {
                val linkedSubjectPrefix =
                    requireNotNull(properties["gatling.spike.linkedRegistrationSubject"]?.takeIf { it.isNotBlank() }) {
                        "gatling.spike.linkedRegistrationSubject must be provided for linked paid registrations"
                    }
                SpikeLoadProfile.linkedRegistrationData(linkedSubjectPrefix, spikeProfile)
            }

        reservations.reserve(subjects = linkedRegistrationData.map { it.registrationSubject })
        reservations.reserve(
            subjects = paidPool.map { it.subject },
            addresses =
                paidPool.flatMap {
                    listOf(it.address, "NFT registration ${it.uprn}, Performance Town, ${it.postcode}").distinct()
                },
            uprns = paidPool.map { it.uprn },
        )
        reservations.reserve(subjects = councilPool.map { it.subject })
        reservations.observe(
            subjects = councilPool.map { requireNotNull(it.landlordSubject) },
            properties = councilPool.map { it.propertyId },
            addresses = councilPool.map { it.address },
            uprns = councilPool.map { it.uprn.toLong() },
        )

        val registrations =
            registrationsData.zip(registrationTimes).mapIndexed { index, (data, at) ->
                scenario("Baseline landlord registration ${index + 1}")
                    .exec(OneLoginAuthentication.loginChain(config, data.registrationSubject, "Registration authentication", ""))
                    .exec(IndividualLandlordRegistrationJourney.chain(config, data))
                    .arrive(at)
            }
        val saved =
            savedFixtures.zip(updateTimes) { fixture, at ->
                scenario("Baseline saved registration ${fixture.subject}")
                    .exec(OneLoginAuthentication.loginChain(config, fixture.subject, "Saved registration authentication", ""))
                    .exec(SavedRegistrationJourney.chain(config, fixture, ""))
                    .arrive(at)
            }
        val completed =
            propertyFixtures.take(propertyTimes.size).zip(propertyTimes) { fixture, at ->
                scenario("Baseline completed property ${fixture.subject}")
                    .exec(OneLoginAuthentication.loginChain(config, fixture.subject, "Completed property authentication", ""))
                    .exec(PropertyBranchJourney.chain(config, fixture, ""))
                    .exec(CompletedPropertyUpdateJourney.chain(config, fixture, ""))
                    .arrive(at)
            }
        val organisations =
            organisationFixtures.zip(profileTimes) { fixture, at ->
                scenario("Baseline organisation profile ${fixture.subject}")
                    .exec(OneLoginAuthentication.loginChain(config, fixture.subject, "Organisation authentication", ""))
                    .exec(OrganisationProfileJourney.chain(config, fixture, ""))
                    .arrive(at)
            }
        val compliance =
            propertyFixtures.drop(propertyTimes.size).zip(complianceTimes) { fixture, at ->
                scenario("Baseline compliance ${fixture.subject}")
                    .exec(OneLoginAuthentication.loginChain(config, fixture.subject, "Compliance authentication", ""))
                    .exec(ComplianceUpdateJourney.completedPropertyChain(config, fixture, certificatePath, COMPLIANCE_PREFIX))
                    .arrive(at)
            }
        val teams =
            teamFixtures.zip(teamTimes) { fixture, at ->
                val subject = "$registrationSubject-organisation-${fixture.organisationId}"
                scenario("Baseline organisation team ${fixture.subject}")
                    .exec(OneLoginAuthentication.loginChain(config, subject, "Organisation registration authentication", ""))
                    .exec(OrganisationRegistrationJourney.journey(config, subject, "company", TEAM_PREFIX))
                    .exec(flushCookieJar())
                    .exec(OneLoginAuthentication.loginChain(config, fixture.subject, "Organisation team authentication", ""))
                    .exec(OrganisationOperationsJourney.team(config, fixture, "$runId-load", TEAM_PREFIX))
                    .exec(OrganisationOperationsJourney.changeAccessLevel(config, TEAM_PREFIX))
                    .exec(flushCookieJar())
                    .exec(OrganisationOperationsJourney.accept(config, fixture, runId, TEAM_PREFIX))
                    .arrive(at)
            }
        val joints =
            jointFixtures.zip(jointTimes) { fixture, at ->
                scenario("Baseline joint invitation ${fixture.inviteeSubject}")
                    .exec(OneLoginAuthentication.loginChain(config, requireNotNull(fixture.inviteeSubject), "Joint authentication", ""))
                    .exec(JointLandlordJourney.decisionChain(config, fixture, JOINT_PREFIX))
                    .arrive(at)
            }
        val agents =
            agentFixtures.zip(agentTimes) { fixture, at ->
                scenario("Baseline agent ${fixture.ownerSubject}")
                    .exec(AgentJourney.accessAndUpdateChain(config, fixture, password, AGENT_PREFIX))
                    .arrive(at)
            }
        val operators =
            operatorFixtures.zip(operatorTimes) { fixture, at ->
                scenario("Baseline operator ${fixture.subject}")
                    .exec(OneLoginAuthentication.loginChain(config, fixture.subject, "Operator authentication", ""))
                    .exec(OperatorJourney.operations(config, fixture, OPERATOR_PREFIX))
                    .arrive(at)
            }
        val offboarding =
            offboardingFixtures.zip(offboardingTimes) { fixture, at ->
                scenario("Baseline offboarding ${fixture.subject}")
                    .exec(OneLoginAuthentication.loginChain(config, fixture.subject, "Offboarding authentication", ""))
                    .exec(OffboardingJourney.chain(config, fixture, OFFBOARDING_PREFIX))
                    .arrive(at)
            }
        val paidRegistrations =
            paidFixtures.zip(paidRegistrationTimes).mapIndexed { index, (fixture, at) ->
                val linkedData = activePaidStarts.getOrNull(index)?.newIdentityIndex?.let(linkedRegistrationData::get)
                val paidFixture = linkedData?.let { fixture.copy(subject = it.registrationSubject) } ?: fixture
                val journey =
                    scenario("Baseline paid registration ${index + 1}")
                        .exec(
                            OneLoginAuthentication.loginChain(
                                config,
                                paidFixture.subject,
                                "Paid registration authentication",
                                PAID_PREFIX,
                            ),
                        )
                val linkedJourney =
                    linkedData?.let { journey.exec(IndividualLandlordRegistrationJourney.chain(config, it)) } ?: journey
                linkedJourney.exec(
                    RegistrationJourney.chain(
                        config,
                        paidFixture,
                        RegistrationVariant.VACANT_MANUAL_EXEMPT,
                        paymentBase,
                        null,
                        PAID_PREFIX,
                    ),
                )
                    .arrive(at)
            }
        val councilReads =
            councilFixtures.zip(councilReadTimes).mapIndexed { index, (fixture, at) ->
                scenario("Baseline council read ${index + 1}")
                    .exec(CouncilAuthentication.chain(config, fixture.subject, councilSimulator, COUNCIL_PREFIX))
                    .exec(CouncilReadJourney.basicChain(config, fixture, COUNCIL_PREFIX))
                    .arrive(at)
            }
        val coverage =
            listOf(
                details("$TEAM_PREFIX${OrganisationRegistrationJourney.requestNames("company").last()}")
                    .successfulRequests().count().`is`(teamTimes.size.toLong()),
                details("$TEAM_PREFIX${OrganisationOperationsJourney.teamRequestNames.last()}")
                    .successfulRequests().count().`is`(teamTimes.size.toLong()),
                details("$TEAM_PREFIX${OrganisationOperationsJourney.accessLevelRequestNames.last()}")
                    .successfulRequests().count().`is`(teamTimes.size.toLong()),
                details("$TEAM_PREFIX${OrganisationOperationsJourney.acceptRequestNames.last()}")
                    .successfulRequests().count().`is`(teamTimes.size.toLong()),
                details("$JOINT_PREFIX${JointLandlordJourney.decisionRequestNames.last()}")
                    .successfulRequests().count().`is`(jointTimes.size.toLong()),
                details("$AGENT_PREFIX${AgentJourney.accessRequestNames(false).last()}")
                    .successfulRequests().count().`is`(agentTimes.size.toLong()),
                details("$OFFBOARDING_PREFIX${OffboardingJourney.requestNames.last()}")
                    .successfulRequests().count().`is`(offboardingTimes.size.toLong()),
            ) +
                OperatorJourney.operationRequestNames.map {
                    details("$OPERATOR_PREFIX$it").successfulRequests().count().`is`(operatorTimes.size.toLong())
                } +
                ComplianceUpdateJourney.completedPropertyKinds.map {
                    details("$COMPLIANCE_PREFIX${ComplianceUpdateJourney.requestNames(it).last()}")
                        .successfulRequests().count().`is`(complianceTimes.size.toLong())
                } +
                RegistrationJourney.requiredRequests.map {
                    details("$PAID_PREFIX$it").successfulRequests().count().`is`(paidRegistrationTimes.size.toLong())
                } +
                CouncilReadJourney.basicRequestNames.map {
                    details("$COUNCIL_PREFIX$it").successfulRequests().count().`is`(councilReadTimes.size.toLong())
                }
        val measured =
            registrations + saved + completed + organisations + compliance + teams + joints + agents + operators + offboarding +
                paidRegistrations + councilReads
        val warmup =
            scenario("Baseline paid and council warmup")
                .exec(
                    OneLoginAuthentication.loginChain(
                        config,
                        paidPool[paidOffset - 1].subject,
                        "Paid registration authentication",
                        "Warm-up: $PAID_PREFIX",
                    ),
                )
                .exec(
                    RegistrationJourney.chain(
                        config,
                        paidPool[paidOffset - 1],
                        RegistrationVariant.VACANT_MANUAL_EXEMPT,
                        paymentBase,
                        null,
                        "Warm-up: $PAID_PREFIX",
                    ),
                )
                .exec(flushCookieJar())
                .exec(
                    CouncilAuthentication.chain(
                        config,
                        councilPool[councilOffset - 1].subject,
                        councilSimulator,
                        "Warm-up: $COUNCIL_PREFIX",
                    ),
                )
                .exec(CouncilReadJourney.basicChain(config, councilPool[councilOffset - 1], "Warm-up: $COUNCIL_PREFIX"))
                .injectOpen(atOnceUsers(1))
        val measuredWithAnchor =
            if (simulationStage == BaselineSimulationStage.SPIKE) {
                listOf(scenario("Spike phase anchor").exec { session -> session }.injectOpen(atOnceUsers(1))) + measured
            } else {
                measured
            }
        val populations =
            if (simulationStage == BaselineSimulationStage.RECOVERY) {
                measured
            } else {
                listOf(warmup.andThen(*measuredWithAnchor.toTypedArray()))
            }
        setUp(*populations.toTypedArray())
            .protocols(http.baseUrl(config.baseUrl).acceptHeader("text/html").userAgentHeader("PRSDB-Gatling-Performance-Tests"))
            .assertions(
                listOf(
                    global().failedRequests().percent().`is`(0.0),
                    details(IndividualLandlordRegistrationJourney.DASHBOARD_REQUEST)
                        .successfulRequests().count().`is`(registrationTimes.size.toLong()),
                    details("Linked paid landlord: ${IndividualLandlordRegistrationJourney.DASHBOARD_REQUEST}")
                        .successfulRequests().count().`is`(activePaidStarts.count { it.newIdentityIndex != null }.toLong()),
                    details(SavedRegistrationJourney.requestNames.last()).successfulRequests().count().`is`(updateTimes.size.toLong()),
                    details(CompletedPropertyUpdateJourney.requestNames.last())
                        .successfulRequests().count().`is`(propertyTimes.size.toLong()),
                    details(OrganisationProfileJourney.requestNames.last()).successfulRequests().count().`is`(profileTimes.size.toLong()),
                ) + coverage,
            )
    }

    private fun ScenarioBuilder.arrive(millis: Long): PopulationBuilder = injectOpen(nothingFor(Duration.ofMillis(millis)), atOnceUsers(1))

    private companion object {
        const val TEAM_PREFIX = "Concurrent organisation team: "
        const val COMPLIANCE_PREFIX = "Concurrent compliance: "
        const val JOINT_PREFIX = "Concurrent joint: "
        const val AGENT_PREFIX = "Concurrent agent: "
        const val OPERATOR_PREFIX = "Concurrent operator: "
        const val OFFBOARDING_PREFIX = "Concurrent offboarding: "
        const val PAID_PREFIX = "Concurrent paid registration: "
        const val COUNCIL_PREFIX = "Concurrent council read: "
    }
}

class SpikeLoadSimulation : BaselineLoadSimulation(BaselineSimulationStage.SPIKE)

class SpikeRecoverySimulation : BaselineLoadSimulation(BaselineSimulationStage.RECOVERY)
