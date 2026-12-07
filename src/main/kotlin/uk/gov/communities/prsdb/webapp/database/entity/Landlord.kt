package uk.gov.communities.prsdb.webapp.database.entity

import jakarta.persistence.Column
import jakarta.persistence.DiscriminatorColumn
import jakarta.persistence.DiscriminatorType
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.Inheritance
import jakarta.persistence.InheritanceType
import jakarta.persistence.JoinColumn
import jakarta.persistence.OneToMany
import jakarta.persistence.OneToOne
import jakarta.persistence.Transient
import org.hibernate.envers.Audited
import org.hibernate.envers.NotAudited
import org.hibernate.envers.RelationTargetAuditMode
import uk.gov.communities.prsdb.webapp.constants.SYSTEM_OPERATOR_NOTES_MAX_LENGTH
import uk.gov.communities.prsdb.webapp.constants.enums.LandlordType
import java.time.LocalDate
import java.time.MonthDay

@Entity
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "landlord_type", discriminatorType = DiscriminatorType.INTEGER)
@Audited
// Hibernate creates subclass proxies for this inheritance root, so it and its persistent getters must remain open.
abstract class Landlord : ModifiableAuditableEntity() {
    @get:Transient
    abstract val landlordType: LandlordType

    @get:Transient
    abstract val name: String

    @get:Transient
    abstract val address: Address

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    open val id: Long = 0

    @OneToOne(optional = false)
    @JoinColumn(name = "registration_number_id", nullable = false, unique = true)
    @Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
    open lateinit var registrationNumber: RegistrationNumber
        protected set

    // Link changes are audited in ownership_link_aud; auditing them here too would record landlord revisions where the
    // landlord's own details didn't change
    @OneToMany(mappedBy = "landlord", orphanRemoval = true)
    @NotAudited
    private var ownershipLinks: MutableSet<OwnershipLink> = mutableSetOf()

    val landlordships: Set<PropertyOwnership> get() = ownershipLinks.map { it.propertyOwnership }.toSet()

    @Column(name = "anniversary_day")
    open var anniversaryDay: Int? = null
        protected set

    @Column(name = "anniversary_month")
    open var anniversaryMonth: Int? = null
        protected set

    @Column(name = "is_active", nullable = false)
    open var isActive: Boolean = true
        protected set

    @Column(name = "has_registered_property", nullable = false)
    open var hasRegisteredProperty: Boolean = false
        protected set

    @Column(name = "last_deactivated_date")
    open var lastDeactivatedDate: LocalDate? = null
        protected set

    @Column(name = "system_operator_notes", length = SYSTEM_OPERATOR_NOTES_MAX_LENGTH)
    open var systemOperatorNotes: String? = null
        protected set

    val anniversary: MonthDay?
        get() {
            val day = anniversaryDay
            val month = anniversaryMonth
            return when {
                day == null && month == null -> null
                day != null && month != null -> MonthDay.of(month, day)
                else -> throw IllegalStateException(
                    "Landlord $id has an incomplete anniversary (day=$day, month=$month)",
                )
            }
        }

    fun setAnniversaryIfAbsent(monthDay: MonthDay) {
        if (anniversary == null) {
            anniversaryDay = monthDay.dayOfMonth
            anniversaryMonth = monthDay.monthValue
        }
    }

    fun markAsHavingRegisteredProperty() {
        hasRegisteredProperty = true
    }

    fun deactivate(deactivationDate: LocalDate) {
        isActive = false
        lastDeactivatedDate = deactivationDate
    }

    fun reactivate() {
        isActive = true
        lastDeactivatedDate = null
    }

    fun updateSystemOperatorNotes(notes: String?) {
        systemOperatorNotes = notes
    }
}
