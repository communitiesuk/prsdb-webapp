package uk.gov.communities.prsdb.webapp.database.repository

import jakarta.transaction.Transactional
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import uk.gov.communities.prsdb.webapp.constants.enums.PaymentStatus
import uk.gov.communities.prsdb.webapp.database.entity.LandlordIncompleteProperty
import uk.gov.communities.prsdb.webapp.database.entity.Payment
import uk.gov.communities.prsdb.webapp.database.entity.PropertyOwnership
import java.time.Instant

// The underscore tells JPA to access fields relating to the referenced table
@Suppress("ktlint:standard:function-naming")
interface PaymentRepository : JpaRepository<Payment, String> {
    fun findByAssociatedIncompletePropertyAndStatus(
        associatedIncompleteProperty: LandlordIncompleteProperty,
        status: PaymentStatus,
    ): Payment?

    fun findByReferenceAndAssociatedIncompleteProperty(
        reference: String,
        associatedIncompleteProperty: LandlordIncompleteProperty,
    ): Payment?

    fun findFirstByAssociatedPropertyAndStatusOrderByPaymentCreatedAtDesc(
        associatedProperty: PropertyOwnership,
        status: PaymentStatus,
    ): Payment?

    fun findByAssociatedProperty_IdAndStatus(
        propertyOwnershipId: Long,
        status: PaymentStatus,
    ): Payment?

    fun findByReferenceAndAssociatedProperty_IdAndPayingUser_Id(
        reference: String,
        propertyOwnershipId: Long,
        payingUserId: String,
    ): Payment?

    fun findAllByStatus(status: PaymentStatus): List<Payment>

    fun findAllByStatusAndPaymentCreatedAtBefore(
        status: PaymentStatus,
        paymentCreatedAt: Instant,
    ): List<Payment>

    fun countByStatusAndPaymentCreatedAtBetween(
        status: PaymentStatus,
        start: Instant,
        end: Instant,
    ): Long

    @Query(
        "SELECT COALESCE(SUM(p.amountInPence), 0) FROM Payment p " +
            "WHERE p.status = :status AND p.paymentCreatedAt BETWEEN :start AND :end",
    )
    fun sumAmountInPenceByStatusAndPaymentCreatedAtBetween(
        status: PaymentStatus,
        start: Instant,
        end: Instant,
    ): Long

    @Query(
        "SELECT AVG(p.amountInPence) FROM Payment p " +
            "WHERE p.status = :status AND p.paymentCreatedAt BETWEEN :start AND :end",
    )
    fun findAverageAmountInPenceByStatusAndPaymentCreatedAtBetween(
        status: PaymentStatus,
        start: Instant,
        end: Instant,
    ): Double?

    @Modifying
    @Transactional
    @Query(
        "UPDATE Payment p SET p.status = :newStatus, p.lastModifiedDate = :now " +
            "WHERE p.paymentId = :paymentId AND p.status = :expectedStatus",
    )
    fun updateStatusIfCurrentStatusIs(
        paymentId: String,
        expectedStatus: PaymentStatus,
        newStatus: PaymentStatus,
        now: Instant,
    ): Int

    @Query("SELECT p.status FROM Payment p WHERE p.paymentId = :paymentId")
    fun findStatusByPaymentId(paymentId: String): PaymentStatus?

    @Query("SELECT p.isMoto FROM Payment p WHERE p.paymentId = :paymentId")
    fun findIsMotoByPaymentId(paymentId: String): Boolean?
}
