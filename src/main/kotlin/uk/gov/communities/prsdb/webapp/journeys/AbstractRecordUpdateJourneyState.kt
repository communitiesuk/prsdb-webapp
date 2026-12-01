package uk.gov.communities.prsdb.webapp.journeys

import java.security.Principal
import java.time.Instant
import java.util.UUID

abstract class AbstractRecordUpdateJourneyState(
    private val journeyStateService: JourneyStateService,
    private val updateJourneyName: String,
    private val recordType: String,
) : AbstractJourneyState(journeyStateService) {
    var isStateInitialized: Boolean by delegateProvider.requiredDelegate("isStateInitialized", false)

    fun discardIfLastModifiedDateChanged(
        seed: Any?,
        currentLastModifiedDate: Instant,
    ) {
        val journeyId = generateJourneyId(seed)
        val storedLastModifiedDate = getStoredLastModifiedDateOrNull(journeyId)
        if (storedLastModifiedDate != null && storedLastModifiedDate != currentLastModifiedDate.toString()) {
            journeyStateService.deleteState(journeyId)
        }
    }

    private fun getStoredLastModifiedDateOrNull(journeyId: String): String? =
        journeyStateService.getStoredStringValueOrNull(journeyId, LAST_MODIFIED_DATE_KEY)

    fun initialiseOrRestoreStateReinitialisingIfOutdated(
        seed: Any?,
        currentLastModifiedDate: Instant,
    ): String {
        discardIfLastModifiedDateChanged(seed, currentLastModifiedDate)
        return initializeOrRestoreState(seed)
    }

    override fun generateJourneyId(seed: Any?): String {
        val recordUserPair: Pair<Long, Principal>? = convertSeedToRecordUserPairOrNull(seed)
        val token: UUID? = convertSeedToTokenOrNull(seed)
        val seedString =
            when {
                recordUserPair != null ->
                    generateSeedForRecordAndUser(recordType, recordUserPair.first, recordUserPair.second, updateJourneyName)
                token != null -> generateSeedForToken(token, updateJourneyName)
                else -> null
            }
        return super.generateJourneyId(seedString)
    }

    private fun convertSeedToRecordUserPairOrNull(seed: Any?): Pair<Long, Principal>? =
        (seed as? Pair<*, *>)?.let {
            (it.first as? Long)?.let { recordId ->
                (it.second as? Principal)?.let { user ->
                    Pair(recordId, user)
                }
            }
        }

    private fun convertSeedToTokenOrNull(seed: Any?): UUID? = seed as? UUID

    companion object {
        const val LAST_MODIFIED_DATE_KEY = "lastModifiedDate"

        fun generateSeedForRecordAndUser(
            recordType: String,
            recordId: Long,
            user: Principal,
            updateJourneyName: String,
        ): String = "Update $updateJourneyName for $recordType $recordId by user ${user.name}"

        fun generateSeedForToken(
            token: UUID,
            updateJourneyName: String,
        ): String = "Update $updateJourneyName with token $token"
    }
}
