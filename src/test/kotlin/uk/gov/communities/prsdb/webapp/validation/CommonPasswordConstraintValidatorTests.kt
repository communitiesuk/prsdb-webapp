package uk.gov.communities.prsdb.webapp.validation

import org.junit.jupiter.api.Named
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.MethodSource
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CommonPasswordConstraintValidatorTests {
    companion object {
        @JvmStatic
        fun provideCommonPasswords() =
            arrayOf(
                Named.of("password1", "password1"),
                Named.of("qwerty123", "qwerty123"),
            )

        @JvmStatic
        fun provideAllowedValues() =
            arrayOf(
                Named.of("an uncommon password", "Rx7vLq2mWpZ4"),
                Named.of("a different-case variant of a common password", "PaSsWoRd1"),
                Named.of("null", null),
            )
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("provideCommonPasswords")
    fun `isValid returns false for common password`(input: String) {
        assertFalse(CommonPasswordConstraintValidator().isValid(input))
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("provideAllowedValues")
    fun `isValid returns true for`(input: String?) {
        assertTrue(CommonPasswordConstraintValidator().isValid(input))
    }

    // The hash contains the full 10,000 list of common passwords, though most passwords will fail our normal password requirements validator.
    // We include all in the hash anyway so it doesn't break if we change our password constraints
    @Test
    fun `isValid returns false for a password that would fail the password constraint validator`() {
        assertFalse(CommonPasswordConstraintValidator().isValid("password"))
    }
}
