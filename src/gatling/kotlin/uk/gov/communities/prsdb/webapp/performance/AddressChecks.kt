package uk.gov.communities.prsdb.webapp.performance

internal fun matchesAddressWithOptionalEngland(
    actual: String,
    expected: String,
): Boolean {
    val expectedCharacters = expected.filter { it.isLetterOrDigit() }
    val actualCharacters = actual.filter { it.isLetterOrDigit() }
    return expectedCharacters.isNotEmpty() &&
        (actualCharacters == expectedCharacters || actualCharacters == "${expectedCharacters}England")
}
