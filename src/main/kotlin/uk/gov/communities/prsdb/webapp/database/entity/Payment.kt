package uk.gov.communities.prsdb.webapp.database.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.ManyToOne
import uk.gov.communities.prsdb.webapp.constants.enums.PaymentStatus
import uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay.GovUkPayAccount
import uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay.GovUkPayPayment
import java.time.Instant
import java.time.LocalDate

@Entity
class Payment() : ModifiableAuditableEntity() {
    @Id
    lateinit var paymentId: String

    @Column
    var amountInPence: Int = 0

    @Column(nullable = false)
    lateinit var reference: String

    @Column(nullable = false)
    lateinit var paymentCreatedAt: Instant

    @Column(nullable = false)
    lateinit var quoteDate: LocalDate

    @Column(nullable = false)
    lateinit var forPeriodEnding: LocalDate

    @Column(nullable = false)
    lateinit var status: PaymentStatus

    @Column(nullable = false)
    var isMoto: Boolean = false
        private set

    val govUkPayAccount: GovUkPayAccount
        get() = GovUkPayAccount.fromIsMoto(isMoto)

    @ManyToOne
    var payingUser: PrsdbUser? = null

    @ManyToOne
    var associatedIncompleteProperty: LandlordIncompleteProperty? = null
        private set

    @ManyToOne
    var associatedProperty: PropertyOwnership? = null
        private set

    public fun associateWithProperty(property: PropertyOwnership) {
        associatedProperty = property
        associatedIncompleteProperty = null
    }

    constructor(
        paymentId: String,
        amountInPence: Int,
        reference: String,
        paymentCreatedAt: Instant,
        quoteDate: LocalDate,
        forPeriodEnding: LocalDate,
        status: PaymentStatus,
        incompleteProperty: LandlordIncompleteProperty,
        isMoto: Boolean = false,
    ) : this() {
        this.paymentId = paymentId
        this.amountInPence = amountInPence
        this.reference = reference
        this.paymentCreatedAt = paymentCreatedAt
        this.quoteDate = quoteDate
        this.forPeriodEnding = forPeriodEnding
        this.status = status
        this.isMoto = isMoto
        associatedIncompleteProperty = incompleteProperty
        this.payingUser = incompleteProperty.user
    }

    constructor(
        paymentId: String,
        amountInPence: Int,
        reference: String,
        paymentCreatedAt: Instant,
        quoteDate: LocalDate,
        forPeriodEnding: LocalDate,
        status: PaymentStatus,
        propertyOwnership: PropertyOwnership,
        payingUser: PrsdbUser,
        isMoto: Boolean = false,
    ) : this() {
        this.paymentId = paymentId
        this.amountInPence = amountInPence
        this.reference = reference
        this.paymentCreatedAt = paymentCreatedAt
        this.quoteDate = quoteDate
        this.forPeriodEnding = forPeriodEnding
        this.status = status
        this.isMoto = isMoto
        associatedProperty = propertyOwnership
        this.payingUser = payingUser
    }

    companion object {
        fun fromGovUkPay(
            payment: GovUkPayPayment,
            quoteDate: LocalDate,
            periodEnding: LocalDate,
            incompleteProperty: LandlordIncompleteProperty,
            isMoto: Boolean = false,
        ): Payment =
            Payment(
                payment.paymentId,
                payment.amount,
                payment.reference,
                payment.createdDate,
                quoteDate,
                periodEnding,
                PaymentStatus.fromGovUKPayStatus(payment.state.status),
                incompleteProperty,
                isMoto = isMoto,
            )

        fun fromGovUkPayForReactivation(
            payment: GovUkPayPayment,
            quoteDate: LocalDate,
            periodEnding: LocalDate,
            propertyOwnership: PropertyOwnership,
            payingUser: PrsdbUser,
            isMoto: Boolean = false,
        ): Payment =
            Payment(
                payment.paymentId,
                payment.amount,
                payment.reference,
                payment.createdDate,
                quoteDate,
                periodEnding,
                PaymentStatus.fromGovUKPayStatus(payment.state.status),
                propertyOwnership,
                payingUser,
                isMoto = isMoto,
            )
    }
}
