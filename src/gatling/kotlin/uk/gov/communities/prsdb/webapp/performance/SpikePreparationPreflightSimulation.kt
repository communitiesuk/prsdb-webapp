package uk.gov.communities.prsdb.webapp.performance

import io.gatling.javaapi.core.CoreDsl.atOnceUsers
import io.gatling.javaapi.core.CoreDsl.global
import io.gatling.javaapi.core.CoreDsl.scenario
import io.gatling.javaapi.core.Simulation
import io.gatling.javaapi.http.HttpDsl.http
import java.nio.file.Files
import java.nio.file.Path

class SpikePreparationPreflightSimulation : Simulation() {
    init {
        val properties = System.getProperties().stringPropertyNames().associateWith { System.getProperty(it) }
        val config = BasicRunConfig.from(properties)
        val profile = SpikeProfile.from(properties)
        SpikeFixtureManifest.validateScheduledRequirements(profile, SpikeFixtureManifest.requirements(profile))
        val expected = properties["gatling.spike.expectedConcurrent"]?.toInt()
        require(expected == SpikeLoadProfile.schedules(profile).getValue(SpikeFamily.ORGANISATION_TEAM).totalArrivals) {
            "Preparation allocation does not match the spike and recovery schedule"
        }
        val path = requireNotNull(properties["gatling.organisation.operationsFixturePath"])
        val fixture = OrganisationFixture.parse(Files.readString(Path.of(path)), 1).first()
        setUp(
            scenario("Spike preparation authentication preflight")
                .exec(OneLoginAuthentication.loginChain(config, fixture.subject, "Organisation authentication"))
                .exec(OrganisationOperationsJourney.checkTeamAccess(config))
                .injectOpen(atOnceUsers(1)),
        ).protocols(http.baseUrl(config.baseUrl).acceptHeader("text/html").userAgentHeader("PRSDB-Gatling-Performance-Tests"))
            .assertions(global().failedRequests().count().`is`(0L))
    }
}
