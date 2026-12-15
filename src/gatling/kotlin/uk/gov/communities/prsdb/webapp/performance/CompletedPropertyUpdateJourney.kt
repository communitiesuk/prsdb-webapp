package uk.gov.communities.prsdb.webapp.performance

import io.gatling.javaapi.core.ChainBuilder
import io.gatling.javaapi.core.CoreDsl.css
import io.gatling.javaapi.core.CoreDsl.exec
import io.gatling.javaapi.core.Session
import io.gatling.javaapi.http.HttpDsl.header
import io.gatling.javaapi.http.HttpDsl.http
import io.gatling.javaapi.http.HttpDsl.status
import uk.gov.communities.prsdb.webapp.controllers.PropertyDetailsController
import java.net.URI

object CompletedPropertyUpdateJourney {
    internal data class Update(
        val route: String,
        val forms: List<Map<String, String>>,
        val expected: Map<String, String>,
        val checkAnswers: Boolean = forms.size > 1,
        val checkAnswersExpected: Map<String, String> = expected,
        val label: String = route,
        val captureAccountEmail: Boolean = false,
    ) {
        val names: List<String>
            get() =
                (
                    listOf("details", "start") + forms.indices.flatMap { listOf("form ${it + 1}", "submit ${it + 1}") } +
                        (if (checkAnswers) listOf("check answers", "confirm") else emptyList()) + "saved details"
                )
                    .map { "Property $label: $it" }
    }

    private val updates =
        listOf(
            Update("update-bedrooms", listOf(mapOf("numberOfBedrooms" to "4")), mapOf("Number of bedrooms" to "4")),
            Update(
                "update-furnished-status",
                listOf(mapOf("furnishedStatus" to "PART_FURNISHED")),
                mapOf("Furniture provided" to "Partly furnished"),
            ),
            Update(
                "update-households-and-tenants",
                listOf(mapOf("numberOfHouseholds" to "2"), mapOf("numberOfPeople" to "3")),
                mapOf("Number of households" to "2", "Number of tenants" to "3"),
                checkAnswersExpected = mapOf("Number of households" to "2", "Number of people" to "3"),
            ),
            Update(
                "update-rent-frequency-and-amount",
                listOf(mapOf("rentFrequency" to "WEEKLY"), mapOf("rentAmount" to "200")),
                mapOf("When rent is paid" to "Weekly", "Rent amount" to "£200.00"),
                checkAnswersExpected = mapOf("Rent frequency" to "Weekly", "Rent amount" to "£200.00"),
            ),
            Update(
                "update-rent-includes-bills",
                listOf(mapOf("rentIncludesBills" to "true"), mapOf("billsIncluded" to "WATER")),
                mapOf("Rent includes bills" to "Yes", "Which bills are included" to "Water"),
                checkAnswersExpected = mapOf("Does the rent include bills?" to "Yes", "Bills included" to "Water"),
            ),
            Update(
                "update-correspondence-email",
                listOf(mapOf("correspondenceEmailOption" to "DIFFERENT_EMAIL", "differentEmailAddress" to "property@example.com")),
                mapOf("Contact email address" to "property@example.com"),
                checkAnswers = true,
                checkAnswersExpected = mapOf("Email address" to "property@example.com"),
            ),
        ) +
            Update(
                "update-licensing",
                listOf(mapOf("licensingType" to "SELECTIVE_LICENCE"), mapOf("licenceNumber" to "PERF-123")),
                mapOf("Licensing type" to "Selective licence", "Licensing number" to "PERF-123"),
                checkAnswersExpected = mapOf("Licence type" to "Selective licence", "Licence number" to "PERF-123"),
                label = "licensing SELECTIVE_LICENCE",
            )

    private val ownershipNames =
        listOf(
            "details", "start", "initialise", "owns form", "owns submit", "kind form", "kind submit",
            "freeholders information", "freeholders information submit", "freeholders list", "freeholders list submit",
            "chain form", "chain submit", "check answers", "confirm", "saved details",
        ).map { "Property ownership: $it" }

    val requestNames: List<String> = ownershipNames + updates.flatMap { it.names }

    fun chain(
        config: BasicRunConfig,
        fixture: CompletedPropertyFixture,
        prefix: String,
    ): ChainBuilder = ownership(config, fixture, prefix).exec(updates.map { update(config, fixture, prefix, it) })

    private fun ownership(
        config: BasicRunConfig,
        fixture: CompletedPropertyFixture,
        prefix: String,
    ): ChainBuilder {
        val details =
            PropertyDetailsController.LANDLORD_PROPERTY_DETAILS_ROUTE.replace(
                "{propertyOwnershipId}",
                fixture.propertyOwnershipId.toString(),
            )
        val route = "$details/update-ownership"
        val names = ownershipNames.map { prefix + it }.iterator()
        val freeholderTitles = "#freeholder-cards .govuk-summary-card__title"
        val superiorTitles = "#superior-landlord-cards .govuk-summary-card__title"
        val freeholderCards = "#freeholder-cards .govuk-summary-card"
        val superiorCards = "#superior-landlord-cards .govuk-summary-card"

        fun step(
            step: String,
            name: String,
            fields: Map<String, String>,
            expected: Map<String, String> = emptyMap(),
            review: Boolean = false,
        ) = exec { session ->
            val path = URI.create(scoped(requireNotNull(session.getString("propertyNext")), config, route)).path
            require(path == "$route/$step") { "Expected ownership step $step, got $path" }
            session
        }.exec(form(config, route, name, fields, expected, captureOwnershipReview = review))
            .exec { session ->
                if (review) {
                    val freeholders = session.getList<String>("ownershipFreeholders").ifEmpty { listOf("Unknown freeholder") }
                    val superiors = session.getList<String>("ownershipSuperiors")
                    val cards = session.getList<String>("ownershipReviewCards")
                    require(cards.map { it.trim() }.sorted() == (freeholders + superiors).map { it.trim() }.sorted()) {
                        "Ownership review parties differ from the original property"
                    }
                    if (superiors.isEmpty()) {
                        require(session.getString("ownershipReviewChain")?.trim() == "No") {
                            "Ownership review did not confirm an empty ownership chain"
                        }
                    }
                }
                session
            }.exitHereIfFailed()

        return exec { session ->
            session.set("ownershipFreeholders", emptyList<String>())
                .set("ownershipSuperiors", emptyList<String>())
                .set("ownershipFreeholderCards", emptyList<String>())
                .set("ownershipSuperiorCards", emptyList<String>())
        }.exec(
            http(names.next())
                .get { HttpDestination.withCacheBuster(config.baseUrl + details) }
                .disableFollowRedirect()
                .check(status().`is`(200))
                .check(css("h1").transform { matchesAddressWithOptionalEngland(it, fixture.address) }.`is`(true))
                .check(css("a[href*='$route/start']", "href").saveAs("propertyNext"))
                .check(css(freeholderTitles).findAll().optional().saveAs("ownershipFreeholders"))
                .check(css(superiorTitles).findAll().optional().saveAs("ownershipSuperiors"))
                .check(css(freeholderCards).findAll().optional().saveAs("ownershipFreeholderCards"))
                .check(css(superiorCards).findAll().optional().saveAs("ownershipSuperiorCards")),
        ).exitHereIfFailed()
            .exec(
                http(names.next())
                    .get { session -> scoped(requireNotNull(session.getString("propertyNext")), config, route) }
                    .disableFollowRedirect()
                    .check(status().`is`(302))
                    .check(header("Location").transform { scoped(it, config, route) }.saveAs("propertyNext")),
            ).exitHereIfFailed()
            .exec(
                http(names.next())
                    .get { session ->
                        val next = scoped(requireNotNull(session.getString("propertyNext")), config, route)
                        require(URI.create(next).path == "$route/start") { "Ownership initialization left its start route" }
                        next
                    }.disableFollowRedirect()
                    .check(status().`is`(302))
                    .check(header("Location").transform { scoped(it, config, route) }.saveAs("propertyNext")),
            ).exitHereIfFailed()
            .exec(step("owns-property", names.next(), mapOf("ownsProperty" to "true")))
            .exec(submit(config, route, names.next(), mapOf("ownsProperty" to "true")))
            .exec(step("ownership-kind", names.next(), mapOf("ownershipKinds[1]" to "LEASEHOLD")))
            .exec(submit(config, route, names.next(), mapOf("ownershipKinds[1]" to "LEASEHOLD")))
            .exec(step("freeholders", names.next(), emptyMap()))
            .exec(submit(config, route, names.next(), emptyMap()))
            .doIf { session -> session.getList<String>("ownershipFreeholders").isEmpty() }
            .then(
                step(
                    "freeholder-provide-details",
                    "${prefix}Property ownership: provide freeholder details",
                    mapOf("provideDetails" to "false"),
                )
                    .exec(
                        submit(
                            config,
                            route,
                            "${prefix}Property ownership: provide freeholder details submit",
                            mapOf("provideDetails" to "false"),
                        ),
                    ),
            )
            .exec(step("freeholders-list", names.next(), emptyMap()))
            .exec(submit(config, route, names.next(), emptyMap()))
            .exec(step("anyone-in-ownership-chain", names.next(), mapOf("anyoneInOwnershipChain" to "false")))
            .exec(
                submit(config, route, names.next(), mapOf("anyoneInOwnershipChain" to "false")) { session ->
                    mapOf("anyoneInOwnershipChain" to session.getList<String>("ownershipSuperiors").isNotEmpty().toString())
                },
            )
            .doIf { session -> session.getList<String>("ownershipSuperiors").isNotEmpty() }
            .then(
                step("superior-landlords-list", "${prefix}Property ownership: superior landlords list", emptyMap())
                    .exec(submit(config, route, "${prefix}Property ownership: superior landlords list submit", emptyMap())),
            )
            .exec(
                step(
                    "check-your-answers",
                    names.next(),
                    emptyMap(),
                    mapOf("Do you own this property?" to "Yes", "Ownership type" to "Leasehold"),
                    review = true,
                ),
            )
            .exec(submit(config, route, names.next(), emptyMap()))
            .exec { session ->
                session.set("ownershipSavedSuperiors", emptyList<String>())
                    .set("ownershipSavedFreeholderCards", emptyList<String>())
                    .set("ownershipSavedSuperiorCards", emptyList<String>())
            }
            .exec(
                http(names.next())
                    .get { session ->
                        val result = scoped(requireNotNull(session.getString("propertyNext")), config, route)
                        require(URI.create(result).path == details) { "Ownership update did not return to the owned property" }
                        HttpDestination.withCacheBuster(result)
                    }.disableFollowRedirect()
                    .check(status().`is`(200))
                    .check(css("h1").transform { matchesAddressWithOptionalEngland(it, fixture.address) }.`is`(true))
                    .check(css(row("Ownership type")).transform { it.trim() }.`is`("Leasehold"))
                    .check(
                        css(freeholderTitles).findAll().transformWithSession { actual, session ->
                            val original = session.getList<String>("ownershipFreeholders")
                            val expected = original.ifEmpty { listOf("Unknown freeholder") }
                            actual.map { it.trim() }.sorted() == expected.map { it.trim() }.sorted()
                        }.`is`(true),
                    ).check(css(superiorTitles).findAll().optional().saveAs("ownershipSavedSuperiors"))
                    .check(css(freeholderCards).findAll().optional().saveAs("ownershipSavedFreeholderCards"))
                    .check(css(superiorCards).findAll().optional().saveAs("ownershipSavedSuperiorCards")),
            ).exitHereIfFailed().exec { session ->
                val original = session.getList<String>("ownershipSuperiors").map { it.trim() }.sorted()
                val saved = session.getList<String>("ownershipSavedSuperiors").map { it.trim() }.sorted()
                require(original == saved) { "Saved superior landlords differ from the original property" }

                fun normalisedCards(key: String) = session.getList<String>(key).map { it.trim().replace(Regex("\\s+"), " ") }.sorted()
                val oldFreeholders = normalisedCards("ownershipFreeholderCards")
                require(oldFreeholders.isEmpty() || oldFreeholders == normalisedCards("ownershipSavedFreeholderCards")) {
                    "Saved freeholder details differ from the original property"
                }
                require(normalisedCards("ownershipSuperiorCards") == normalisedCards("ownershipSavedSuperiorCards")) {
                    "Saved superior landlord details differ from the original property"
                }
                session
            }.exitHereIfFailed()
    }

    internal fun update(
        config: BasicRunConfig,
        fixture: CompletedPropertyFixture,
        prefix: String,
        update: Update,
    ): ChainBuilder {
        val details =
            PropertyDetailsController.LANDLORD_PROPERTY_DETAILS_ROUTE.replace(
                "{propertyOwnershipId}",
                fixture.propertyOwnershipId.toString(),
            )
        val route = "$details/${update.route}"
        val names = update.names.map { prefix + it }.iterator()
        var chain =
            exec(
                http(names.next())
                    .get { HttpDestination.withCacheBuster(config.baseUrl + details) }
                    .disableFollowRedirect()
                    .check(status().`is`(200))
                    .check(css("h1").transform { matchesAddressWithOptionalEngland(it, fixture.address) }.`is`(true))
                    .check(css("a[href*='$route']", "href").saveAs("propertyNext")),
            ).exitHereIfFailed()
                .exec(
                    http(names.next())
                        .get { session -> scoped(requireNotNull(session.getString("propertyNext")), config, route) }
                        .disableFollowRedirect()
                        .check(status().`is`(302))
                        .check(header("Location").transform { scoped(it, config, route) }.saveAs("propertyNext")),
                ).exitHereIfFailed()
        for (fields in update.forms) {
            chain =
                chain.exec(form(config, route, names.next(), fields, captureAccountEmail = update.captureAccountEmail))
                    .exec(submit(config, route, names.next(), fields))
        }
        if (update.checkAnswers) {
            chain =
                chain.exec(form(config, route, names.next(), emptyMap(), update.checkAnswersExpected))
                    .exec(submit(config, route, names.next(), emptyMap()))
        }
        var saved =
            http(names.next())
                .get { session ->
                    val result = scoped(requireNotNull(session.getString("propertyNext")), config, route)
                    require(URI.create(result).path == details) { "Property update did not return to the owned property" }
                    HttpDestination.withCacheBuster(result)
                }.disableFollowRedirect()
                .check(status().`is`(200))
                .check(css("h1").transform { matchesAddressWithOptionalEngland(it, fixture.address) }.`is`(true))
                .check(css(".govuk-error-summary").notExists())
        for ((label, value) in update.expected) {
            saved =
                saved.check(
                    css(row(label)).transformWithSession { actual, session ->
                        val expected = if (value == ACCOUNT_EMAIL) requireNotNull(session.getString("propertyAccountEmail")) else value
                        matchesValue(label, actual, expected)
                    }.`is`(true),
                )
        }
        return chain.exec(saved).exitHereIfFailed()
    }

    private fun row(label: String) = ".govuk-summary-list__key:contains('$label') + .govuk-summary-list__value"

    private fun matchesValue(
        label: String,
        actual: String,
        expected: String,
    ) = if (label.contains("address", ignoreCase = true) && !label.contains("email", ignoreCase = true)) {
        matchesAddressWithOptionalEngland(actual, expected)
    } else {
        actual.trim() == expected.trim()
    }

    internal const val ACCOUNT_EMAIL = "@account-email"

    private fun scoped(
        location: String,
        config: BasicRunConfig,
        route: String,
    ): String {
        val resolved = HttpDestination.resolve(location, config.baseUrl)
        val path = URI.create(resolved).path
        require(path == route || path.startsWith("$route/") || path == route.substringBeforeLast('/')) {
            "Property update left its allocated property/route: $path"
        }
        return resolved
    }

    private fun form(
        config: BasicRunConfig,
        route: String,
        name: String,
        fields: Map<String, String>,
        expected: Map<String, String> = emptyMap(),
        captureAccountEmail: Boolean = false,
        captureOwnershipReview: Boolean = false,
    ): ChainBuilder {
        var request =
            http(name).get("#{propertyPage}").disableFollowRedirect()
                .check(status().`is`(200))
                .check(css(".govuk-error-summary").notExists())
                .check(css("form[method=post]", "action").saveAs("propertyAction"))
                .check(css("form input[name=_csrf]", "value").exists())
                .check(css("form input[type=hidden]", "name").findAll().saveAs("propertyHiddenNames"))
                .check(css("form input[type=hidden]", "value").findAll().saveAs("propertyHiddenValues"))
        for ((field, value) in fields) {
            request =
                if (field == "billsIncluded") {
                    request.check(css("form input[name^='billsIncluded['][value=$value]", "name").saveAs("propertyBillsField"))
                } else if (field == "ownershipKinds[1]") {
                    request.check(css("form [name='$field'][value='$value']").exists())
                } else {
                    request.check(css("form [name='$field']").exists())
                }
        }
        if (captureAccountEmail) {
            request =
                request.check(
                    css(".govuk-hint").findAll().transform { hints ->
                        hints.map { it.trim() }.single { it.contains('@') }
                    }.saveAs("propertyAccountEmail"),
                )
        }
        if (captureOwnershipReview) {
            request =
                request
                    .check(css(".govuk-summary-card__title").findAll().saveAs("ownershipReviewCards"))
                    .check(css(row("Is there anyone else in the property’s ownership chain?")).optional().saveAs("ownershipReviewChain"))
        }
        for ((label, value) in expected) {
            request =
                request.check(
                    css(row(label)).transformWithSession { actual, session ->
                        val expectedValue =
                            when (value) {
                                ACCOUNT_EMAIL -> requireNotNull(session.getString("propertyAccountEmail"))
                                else -> value
                            }
                        matchesValue(label, actual, expectedValue)
                    }.`is`(true),
                )
        }
        return exec { session ->
            session.remove("ownershipReviewChain")
                .set("propertyPage", scoped(requireNotNull(session.getString("propertyNext")), config, route))
        }.exec(request).exitHereIfFailed().pause(config.thinkTime)
    }

    private fun submit(
        config: BasicRunConfig,
        route: String,
        name: String,
        fields: Map<String, String>,
        fieldsFromSession: ((Session) -> Map<String, String>)? = null,
    ): ChainBuilder =
        exec(
            http(name).post { session ->
                scoped(
                    HttpDestination.resolve(
                        requireNotNull(session.getString("propertyAction")),
                        config.baseUrl,
                        requireNotNull(session.getString("propertyPage")),
                    ),
                    config,
                    route,
                )
            }.disableFollowRedirect()
                .formParamMap { session ->
                    val names = session.getList<String>("propertyHiddenNames")
                    val values = session.getList<String>("propertyHiddenValues")
                    require(names.size == values.size) { "Incomplete property form hidden values" }
                    val submitted =
                        if ("billsIncluded" in fields) {
                            val name = requireNotNull(session.getString("propertyBillsField"))
                            fields - "billsIncluded" + (name to fields.getValue("billsIncluded"))
                        } else {
                            fields
                        }
                    names.zip(values).toMap() + submitted + (fieldsFromSession?.invoke(session) ?: emptyMap())
                }.check(status().`is`(302))
                .check(header("Location").transform { scoped(it, config, route) }.saveAs("propertyNext")),
        ).exitHereIfFailed()
}
