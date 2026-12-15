package uk.gov.communities.prsdb.webapp.performance

import com.sun.net.httpserver.HttpServer
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.nio.file.Path
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CompletedPropertyHttpContractTests {
    @TempDir
    lateinit var outputDirectory: Path

    @Test
    fun `updates owned property details with correlated forms and checks persisted summaries`() {
        PropertyServer().use { server ->
            val result = runSimulation(server)
            assertEquals(0, result.exitCode, result.output)
            assertEquals(
                setOf("SELECTIVE_LICENCE"),
                server.posts.mapNotNull { it["licensingType"] }.toSet(),
            )
            assertEquals(46, server.posts.size)
            assertTrue(server.posts.all { it["_csrf"] == "property-csrf" && it["version"] == "property-version" })
            assertEquals(setOf("LEASEHOLD"), server.posts.mapNotNull { it["ownershipKinds[1]"] }.toSet())
            assertEquals(setOf("false", "true"), server.posts.mapNotNull { it["anyoneInOwnershipChain"] }.toSet())
        }
    }

    @Test
    fun `property updates accept the country shown with the full property address`() {
        PropertyServer(addressSuffix = ", England").use { server ->
            val result = runSimulation(server)
            assertEquals(0, result.exitCode, result.output)
        }
    }

    @Test
    fun `property updates reject an unrelated property address`() {
        PropertyServer(addressSuffix = ", Wales").use { server ->
            val result = runSimulation(server)
            assertEquals(2, result.exitCode, result.output)
            assertTrue(server.posts.isEmpty())
        }
    }

    @Test
    fun `missing CSRF or a different property redirect stops before mutation`() {
        for (wrongProperty in listOf(false, true)) {
            PropertyServer(includeCsrf = wrongProperty, wrongProperty = wrongProperty).use { server ->
                val result = runSimulation(server)
                assertEquals(2, result.exitCode, result.output)
                assertTrue(server.posts.isEmpty())
            }
        }
    }

    @Test
    fun `successful statuses cannot hide unsaved property values`() {
        PropertyServer(save = false).use { server ->
            val result = runSimulation(server)
            assertEquals(2, result.exitCode, result.output)
            assertEquals(7, server.posts.size)
        }
    }

    @Test
    fun `rent checks reject incorrect review answers and unsaved rent`() {
        for (wrongReview in listOf(false, true)) {
            PropertyServer(wrongRentReview = wrongReview, saveRent = wrongReview).use { server ->
                val result = runSimulation(server)
                assertEquals(2, result.exitCode, result.output)
                assertTrue(server.posts.any { it["rentAmount"] == "200" })
                assertTrue(server.posts.none { "rentIncludesBills" in it })
            }
        }
    }

    @Test
    fun `ownership update rejects changed contact details for an existing party`() {
        PropertyServer(wrongSavedParty = true).use { server ->
            val result = runSimulation(server)
            assertEquals(2, result.exitCode, result.output)
            assertEquals(setOf("11", "12"), server.ownershipConfirmed.toSet())
            assertEquals(1, server.posts.count { it["numberOfBedrooms"] == "4" })
        }
    }

    @Test
    fun `ownership update rejects an incorrect ownership chain on review`() {
        PropertyServer(wrongChainReview = true).use { server ->
            val result = runSimulation(server)
            assertEquals(2, result.exitCode, result.output)
            assertTrue(server.ownershipConfirmed.isEmpty())
        }
    }

    private fun runSimulation(server: PropertyServer): GatlingTestRunner.Result =
        GatlingTestRunner(outputDirectory).run(
            BasicContractSimulation::class.java,
            mapOf(
                "gatling.contract.journey" to "completed-property",
                "gatling.target" to "local",
                "gatling.baseUrl" to server.baseUrl,
                "gatling.simulatorUrl" to server.baseUrl,
                "gatling.basic.landlordSubject" to "synthetic-landlord",
                "gatling.basic.mode" to "baseline",
                "gatling.basic.iterations" to "1",
            ),
        )

    private class PropertyServer(
        private val includeCsrf: Boolean = true,
        private val wrongProperty: Boolean = false,
        private val save: Boolean = true,
        private val addressSuffix: String = "",
        private val wrongSavedParty: Boolean = false,
        private val wrongChainReview: Boolean = false,
        private val wrongRentReview: Boolean = false,
        private val saveRent: Boolean = true,
    ) : AutoCloseable {
        private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val baseUrl = "http://127.0.0.1:${server.address.port}"
        val posts = ConcurrentLinkedQueue<Map<String, String>>()
        val ownershipConfirmed = ConcurrentLinkedQueue<String>()
        private val values = mutableMapOf<String, Map<String, String>>()
        private val licenceTypes = mutableMapOf<String, String>()
        private val steps =
            linkedMapOf(
                "update-bedrooms" to listOf(mapOf("numberOfBedrooms" to "4")),
                "update-furnished-status" to listOf(mapOf("furnishedStatus" to "PART_FURNISHED")),
                "update-households-and-tenants" to listOf(mapOf("numberOfHouseholds" to "2"), mapOf("numberOfPeople" to "3")),
                "update-rent-frequency-and-amount" to listOf(mapOf("rentFrequency" to "WEEKLY"), mapOf("rentAmount" to "200")),
                "update-rent-includes-bills" to listOf(mapOf("rentIncludesBills" to "true"), mapOf("billsIncluded[2]" to "WATER")),
                "update-correspondence-email" to
                    listOf(mapOf("correspondenceEmailOption" to "DIFFERENT_EMAIL", "differentEmailAddress" to "property@example.com")),
            )
        private val summaries =
            mapOf(
                "update-bedrooms" to mapOf("Number of bedrooms" to "4"),
                "update-furnished-status" to mapOf("Furniture provided" to "Partly furnished"),
                "update-households-and-tenants" to mapOf("Number of households" to "2", "Number of tenants" to "3"),
                "update-rent-frequency-and-amount" to mapOf("When rent is paid" to "Weekly", "Rent amount" to "£200.00"),
                "update-rent-includes-bills" to mapOf("Rent includes bills" to "Yes", "Which bills are included" to "Water"),
                "update-correspondence-email" to mapOf("Contact email address" to "property@example.com"),
            )

        init {
            server.createContext("/") { exchange ->
                val path = exchange.requestURI.path
                val parts = path.split("/")
                val id = parts.getOrElse(3) { "" }
                val route = parts.getOrElse(4) { "" }
                val stage = parts.getOrElse(5) { "" }
                val licensed = route == "update-licensing"
                val ownership = route == "update-ownership"
                val existingParties = id == "12"

                fun licenceSummary(): Map<String, String> =
                    when (licenceTypes[id]) {
                        "NO_LICENSING" -> mapOf("Licensing type" to "This property does not need a licence")
                        else ->
                            mapOf(
                                "Licensing type" to
                                    when (licenceTypes[id]) {
                                        "SELECTIVE_LICENCE" -> "Selective licence"
                                        "HMO_MANDATORY_LICENCE" -> "HMO mandatory licence"
                                        else -> "HMO additional licence"
                                    },
                                "Licensing number" to "PERF-123",
                            )
                    }
                val details = "/landlord/property-details/$id"
                var code = 200
                var body = ""

                fun redirect(location: String) {
                    code = 302
                    exchange.responseHeaders.add("Location", location)
                }

                fun rows(entries: Map<String, String>) =
                    entries.entries.joinToString("") { (key, value) ->
                        """<div class="govuk-summary-list__row"><dt class="govuk-summary-list__key">$key</dt>
                        <dd class="govuk-summary-list__value">$value</dd></div>"""
                    }

                fun form(
                    fields: String,
                    action: String,
                ) = """<form method="post" action="$action">
                    ${if (includeCsrf) """<input type="hidden" name="_csrf" value="property-csrf">""" else ""}
                    <input type="hidden" name="version" value="property-version">$fields</form>"""

                if (exchange.requestMethod == "POST") {
                    val fields =
                        exchange.requestBody.readAllBytes().toString(StandardCharsets.UTF_8).split("&").associate {
                            val pair = it.split("=", limit = 2)
                            URLDecoder.decode(pair[0], StandardCharsets.UTF_8) to
                                URLDecoder.decode(pair.getOrElse(1) { "" }, StandardCharsets.UTF_8)
                        }
                    posts.add(fields)
                    if (licensed && "licensingType" in fields) licenceTypes[id] = fields.getValue("licensingType")
                    val index = stage.toIntOrNull()
                    if (fields["_csrf"] != "property-csrf" || fields["version"] != "property-version" ||
                        exchange.requestHeaders.getFirst("Cookie") != "SESSION=property-session" ||
                        exchange.requestURI.rawQuery != "journeyId=property-$id"
                    ) {
                        code = 403
                    } else if (ownership) {
                        val next =
                            when (stage) {
                                "owns-property" -> if (fields["ownsProperty"] == "true") "ownership-kind" else null
                                "ownership-kind" ->
                                    if (fields["ownershipKinds[1]"] == "LEASEHOLD" &&
                                        fields["_ownershipKinds[0]"] == "on" && fields["_ownershipKinds[1]"] == "on"
                                    ) {
                                        "freeholders"
                                    } else {
                                        null
                                    }
                                "freeholders" -> if (existingParties) "freeholders-list" else "freeholder-provide-details"
                                "freeholder-provide-details" -> if (fields["provideDetails"] == "false") "freeholders-list" else null
                                "freeholders-list" -> "anyone-in-ownership-chain"
                                "anyone-in-ownership-chain" ->
                                    if (fields["anyoneInOwnershipChain"] == existingParties.toString()) {
                                        if (existingParties) "superior-landlords-list" else "check-your-answers"
                                    } else {
                                        null
                                    }
                                "superior-landlords-list" -> "check-your-answers"
                                "check-your-answers" -> "done"
                                else -> null
                            }
                        if (next == null) {
                            code = 400
                        } else if (next == "done") {
                            ownershipConfirmed.add(id)
                            if (save) values["$id/$route"] = mapOf("Ownership type" to "Leasehold")
                            redirect(details)
                        } else {
                            redirect("$details/$route/$next?journeyId=property-$id")
                        }
                    } else if (licensed) {
                        when {
                            stage == "0" && licenceTypes[id] != "NO_LICENSING" ->
                                redirect("$details/$route/1?journeyId=property-$id")
                            stage == "1" && fields["licenceNumber"] != "PERF-123" -> code = 400
                            stage != "check-answers" -> redirect("$details/$route/check-answers?journeyId=property-$id")
                            else -> {
                                if (save) values["$id/$route"] = licenceSummary()
                                redirect(details)
                            }
                        }
                    } else if (index != null && steps.getValue(route)[index].any { fields[it.key] != it.value }) {
                        code = 400
                    } else if (index != null && index + 1 < steps.getValue(route).size) {
                        redirect("$details/$route/${index + 1}?journeyId=property-$id")
                    } else if (index != null && steps.getValue(route).size > 1 || index != null && route == "update-correspondence-email") {
                        redirect("$details/$route/check-answers?journeyId=property-$id")
                    } else {
                        if (save && (route != "update-rent-frequency-and-amount" || saveRent)) {
                            values["$id/$route"] = summaries.getValue(route)
                        }
                        redirect(details)
                    }
                } else if (route.isBlank()) {
                    exchange.responseHeaders.add("Set-Cookie", "SESSION=property-session; Path=/")
                    val routes = steps.keys + "update-ownership" + "update-licensing"
                    val parties =
                        if (existingParties) {
                            """<div id="freeholder-cards"><div class="govuk-summary-card"><h4 class="govuk-summary-card__title">Existing freeholder</h4>
                               <dd class="govuk-summary-list__value">${if (wrongSavedParty && values.containsKey("$id/update-ownership")) "wrong@example.com" else "freeholder@example.com"}</dd></div></div>
                               <div id="superior-landlord-cards"><div class="govuk-summary-card"><h4 class="govuk-summary-card__title">Existing superior landlord</h4></div></div>"""
                        } else if (values.containsKey("$id/update-ownership")) {
                            """<div id="freeholder-cards"><div class="govuk-summary-card">""" +
                                """<h4 class="govuk-summary-card__title">Unknown freeholder</h4></div></div>"""
                        } else {
                            ""
                        }
                    body = "<h1>1 Fixture Road$addressSuffix</h1>" + parties +
                        routes.joinToString("") {
                            """<a href="$details/$it${if (it == "update-ownership") "/start" else ""}">Change</a>"""
                        } +
                        rows(routes.flatMap { values["$id/$it"].orEmpty().entries }.associate { it.toPair() })
                } else if (stage.isBlank()) {
                    val target = if (wrongProperty) "/landlord/property-details/999/$route" else "$details/$route"
                    redirect("$target/0?journeyId=property-$id")
                } else if (ownership && stage == "start") {
                    val target = if (wrongProperty) "/landlord/property-details/999/$route" else "$details/$route"
                    if (exchange.requestURI.rawQuery == null) {
                        redirect("$target/start?journeyId=property-$id")
                    } else {
                        redirect("$target/owns-property?journeyId=property-$id")
                    }
                } else if (ownership) {
                    val fields =
                        when (stage) {
                            "owns-property" -> """<input name="ownsProperty" value="true">"""
                            "ownership-kind" ->
                                """<input type="hidden" name="_ownershipKinds[0]" value="on">
                                <input type="hidden" name="_ownershipKinds[1]" value="on">
                                <input name="ownershipKinds[1]" value="LEASEHOLD">"""
                            "freeholder-provide-details" -> """<input name="provideDetails" value="false">"""
                            "anyone-in-ownership-chain" ->
                                """<input name="anyoneInOwnershipChain" value="true"><input name="anyoneInOwnershipChain" value="false">"""
                            "check-your-answers" ->
                                rows(mapOf("Do you own this property?" to "Yes", "Ownership type" to "Leasehold")) +
                                    (
                                        if (existingParties) {
                                            """<div class="govuk-summary-card__title">Existing freeholder</div>
                                           <div class="govuk-summary-card__title">Existing superior landlord</div>"""
                                        } else {
                                            """<div class="govuk-summary-card__title">Unknown freeholder</div>""" +
                                                rows(
                                                    mapOf(
                                                        "Is there anyone else in the property’s ownership chain?" to
                                                            if (wrongChainReview) "Yes" else "No",
                                                    ),
                                                )
                                        }
                                    )
                            else -> ""
                        }
                    body = form(fields, "$details/$route/$stage?journeyId=property-$id")
                } else if (stage == "check-answers") {
                    val expected =
                        when (route) {
                            "update-correspondence-email" -> mapOf("Email address" to "property@example.com")
                            "update-licensing" -> mapOf("Licence type" to "Selective licence", "Licence number" to "PERF-123")
                            "update-households-and-tenants" -> mapOf("Number of households" to "2", "Number of people" to "3")
                            "update-rent-frequency-and-amount" ->
                                mapOf("Rent frequency" to "Weekly", "Rent amount" to if (wrongRentReview) "£999.00" else "£200.00")
                            "update-rent-includes-bills" -> mapOf("Does the rent include bills?" to "Yes", "Bills included" to "Water")
                            else -> summaries.getValue(route)
                        }
                    body = form(rows(expected), "$details/$route/check-answers?journeyId=property-$id")
                } else if (licensed) {
                    val fields =
                        if (stage == "0") {
                            """<input name="licensingType" value="SELECTIVE_LICENCE">"""
                        } else {
                            """<input name="licenceNumber">"""
                        }
                    body = form(fields, "$details/$route/$stage?journeyId=property-$id")
                } else {
                    body =
                        form(
                            steps.getValue(route)[stage.toInt()].entries.joinToString("") { (name, value) ->
                                """<input name="$name" value="$value">"""
                            },
                            "$details/$route/$stage?journeyId=property-$id",
                        )
                }
                exchange.responseHeaders.add("Content-Type", "text/html")
                val bytes = body.toByteArray(StandardCharsets.UTF_8)
                exchange.sendResponseHeaders(code, if (bytes.isEmpty()) -1 else bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            }
            server.start()
        }

        override fun close() = server.stop(0)
    }
}
