package uk.gov.communities.prsdb.webapp.models.dataModels

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplate
import uk.gov.communities.prsdb.webapp.models.viewModels.letterModels.LetterTemplateModel

class QueuedLetterTests {
    private val letter = TestLetter()

    private val address = LetterAddressDataModel(listOf("Jane Smith", "2 Other Street", "OT1 1OT"))

    @Test
    fun `from captures the template, address lines and personalisation of a letter`() {
        val queuedLetter = QueuedLetter.from(address, letter)

        assertEquals(QueuedLetter(letter.template, address.addressLines, letter.toHashMap()), queuedLetter)
    }

    @Test
    fun `toLetterTemplateModel and toLetterAddressDataModel recreate the letter and its address`() {
        val queuedLetter = QueuedLetter.from(address, letter)

        val recreated = queuedLetter.toLetterTemplateModel()

        assertEquals(letter.template, recreated.template)
        assertEquals(letter.toHashMap(), recreated.toHashMap())
        assertEquals(address, queuedLetter.toLetterAddressDataModel())
    }

    private class TestLetter : LetterTemplateModel {
        override val template = LetterTemplate.entries.first()

        override fun toHashMap() = hashMapOf("letterKey" to "letterValue")
    }
}
