package uk.gov.communities.prsdb.webapp.integration

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate
import uk.gov.communities.prsdb.webapp.database.repository.LandlordRepository
import uk.gov.communities.prsdb.webapp.database.repository.PropertyOwnershipRepository
import uk.gov.communities.prsdb.webapp.models.dataModels.OutstandingActionsDataModel
import uk.gov.communities.prsdb.webapp.services.PropertyOwnershipService

class OutstandingActionsPersistenceTests :
    IntegrationTestWithMutableData(
        listOf("data-mockuser-landlord-with-many-compliance-actions.sql", "data-overlay-outstanding-actions-edge-cases.sql"),
    ) {
    @Autowired
    private lateinit var propertyOwnershipService: PropertyOwnershipService

    @Autowired
    private lateinit var propertyOwnershipRepository: PropertyOwnershipRepository

    @Autowired
    private lateinit var landlordRepository: LandlordRepository

    @Autowired
    private lateinit var transactionManager: PlatformTransactionManager

    @Test
    fun `the Kotlin outstanding actions rule selects the expected edge case properties`() {
        assertEquals(EXPECTED_PROPERTY_IDS, inTransaction { kotlinFilteredPropertyIds(LANDLORD_ID) })
    }

    @Test
    fun `the outstanding actions count matches the Kotlin outstanding actions rule`() {
        inTransaction {
            val landlord = landlordRepository.findById(LANDLORD_ID).get()

            assertEquals(
                kotlinFilteredPropertyIds(LANDLORD_ID).size,
                propertyOwnershipService.getNumberOfOutstandingActionsForLandlord(landlord),
            )
        }
    }

    @Test
    fun `the outstanding actions pages contain the properties selected by the Kotlin outstanding actions rule in id order`() {
        inTransaction {
            val landlord = landlordRepository.findById(LANDLORD_ID).get()
            val pagedIds = mutableListOf<Long>()
            var pageIndex = 0
            do {
                val page = propertyOwnershipService.getOutstandingActionsForLandlord(landlord, pageIndex++)
                pagedIds += page.content.map { it.propertyOwnershipId }
            } while (page.hasNext())

            assertEquals(kotlinFilteredPropertyIds(LANDLORD_ID), pagedIds)
        }
    }

    @Test
    fun `the outstanding actions count only includes the given landlord's properties`() {
        inTransaction {
            val otherLandlord = landlordRepository.findById(OTHER_LANDLORD_ID).get()

            assertEquals(1, propertyOwnershipService.getNumberOfOutstandingActionsForLandlord(otherLandlord))
        }
    }

    private fun kotlinFilteredPropertyIds(landlordId: Long): List<Long> =
        propertyOwnershipRepository
            .findAllByOwnershipLinks_Landlord_IdAndIsActiveTrue(landlordId)
            .filter { OutstandingActionsDataModel.fromPropertyOwnership(it).shouldShowOnOutstandingActionsPage }
            .map { it.id }
            .sorted()

    private fun <T : Any> inTransaction(block: () -> T): T = TransactionTemplate(transactionManager).execute { block() }!!

    companion object {
        private const val LANDLORD_ID = 1L
        private const val OTHER_LANDLORD_ID = 2L
        private val EXPECTED_PROPERTY_IDS = listOf(2L, 3, 5, 7, 8, 9, 10, 11, 13, 14, 16, 17, 18, 20, 22, 23, 25)
    }
}
