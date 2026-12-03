package uk.gov.communities.prsdb.webapp.database.entity

import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.OneToMany
import jakarta.persistence.OneToOne
import org.hibernate.envers.Audited
import org.hibernate.envers.NotAudited
import org.hibernate.envers.RelationTargetAuditMode
import uk.gov.communities.prsdb.webapp.constants.PROVIDE_LATER_DEADLINE_DAYS
import uk.gov.communities.prsdb.webapp.constants.SYSTEM_OPERATOR_NOTES_MAX_LENGTH
import uk.gov.communities.prsdb.webapp.constants.enums.FurnishedStatus
import uk.gov.communities.prsdb.webapp.constants.enums.LicensingType
import uk.gov.communities.prsdb.webapp.constants.enums.OwnershipType
import uk.gov.communities.prsdb.webapp.constants.enums.OwnershipTypeBeforePdjb955
import uk.gov.communities.prsdb.webapp.constants.enums.PropertyType
import uk.gov.communities.prsdb.webapp.constants.enums.RentFrequency
import uk.gov.communities.prsdb.webapp.database.entity.Address.Companion.SINGLE_LINE_ADDRESS_LENGTH
import uk.gov.communities.prsdb.webapp.helpers.DateTimeHelper
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

@Entity
@Audited
class PropertyOwnership() : ModifiableAuditableEntity() {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    @Column(nullable = false)
    var isActive: Boolean = false
        private set

    @Column(nullable = false)
    lateinit var ownershipType: OwnershipType

    // TODO PDJB-2019: Delete this property and its column once PDJB-2016 has removed the flag.
    @Column(name = "ownership_type_before_pdjb955", nullable = false)
    lateinit var ownershipTypeBeforePdjb955: OwnershipTypeBeforePdjb955

    @Column(nullable = false)
    var currentNumHouseholds: Int = 0

    @Column(nullable = false)
    var currentNumTenants: Int = 0

    @Column(nullable = false)
    var isOccupied: Boolean = false

    @OneToOne(optional = false)
    @JoinColumn(name = "registration_number_id", nullable = false, unique = true)
    @Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
    lateinit var registrationNumber: RegistrationNumber
        private set

    // Link changes are audited in ownership_link_aud; auditing them here too would record property ownership revisions
    // where the property ownership's own details didn't change
    @OneToMany(mappedBy = "propertyOwnership", orphanRemoval = true, cascade = [CascadeType.ALL])
    @NotAudited
    private lateinit var ownershipLinks: MutableSet<OwnershipLink>

    val landlords: Set<Landlord> get() = ownershipLinks.map { it.landlord }.toSet()

    fun otherLandlordsTo(landlord: Landlord): Set<Landlord> = landlords.filter { it.id != landlord.id }.toSet()

    @Column(nullable = false)
    lateinit var propertyBuildType: PropertyType

    @ManyToOne(optional = false)
    @JoinColumn(name = "address_id", nullable = false)
    @Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
    lateinit var address: Address
        private set

    @Column(name = "correspondence_email", nullable = false)
    lateinit var correspondenceEmail: String

    @ManyToOne(optional = false)
    @JoinColumn(name = "correspondence_address_id", nullable = false)
    @Audited(targetAuditMode = RelationTargetAuditMode.NOT_AUDITED)
    lateinit var correspondenceAddress: Address

    @OneToOne(optional = true, orphanRemoval = true)
    @JoinColumn(name = "license_id", nullable = true, unique = true)
    var license: License? = null

    @OneToMany(mappedBy = "propertyOwnership", orphanRemoval = true)
    val freeholders: MutableSet<Freeholder> = mutableSetOf()

    @OneToMany(mappedBy = "propertyOwnership", orphanRemoval = true)
    val superiorLandlords: MutableSet<SuperiorLandlord> = mutableSetOf()

    // Ownership structure updates also edit freeholder and superior landlord rows, which have their own timestamps.
    fun getOwnershipStructureMostRecentlyUpdated(): Instant =
        (
            listOf(getMostRecentlyUpdated()) +
                freeholders.map { it.getMostRecentlyUpdated() } +
                superiorLandlords.map { it.getMostRecentlyUpdated() }
        ).max()

    @OneToOne(optional = true, orphanRemoval = true)
    @JoinColumn(name = "property_manager_id", nullable = true, unique = true)
    var propertyManager: PropertyManager? = null

    // Property manager updates edit the property manager row in place, which has its own timestamp.
    fun getPropertyManagerMostRecentlyUpdated(): Instant =
        listOfNotNull(getMostRecentlyUpdated(), propertyManager?.getMostRecentlyUpdated()).max()

    @Column(nullable = false, insertable = false, updatable = false, length = SINGLE_LINE_ADDRESS_LENGTH)
    @NotAudited
    private lateinit var singleLineAddress: String

    @Column(insertable = false, updatable = false)
    @NotAudited
    private val localCouncilId: Int? = null

    // We use this generated duplicate of isActive to influence the query planner into using the GIST index (as opposed to the GIN index)
    // for searches where it's likely to be more efficient
    @Column(nullable = false, insertable = false, updatable = false)
    @NotAudited
    private val isActiveDuplicateForGistIndex: Boolean = false

    @OneToOne(mappedBy = "propertyOwnership", orphanRemoval = true)
    val propertyCompliance: PropertyCompliance? = null

    @OneToMany(mappedBy = "registeredOwnership", orphanRemoval = true)
    private val jointLandlordInvitations: MutableSet<JointLandlordInvitation> = mutableSetOf()

    @OneToMany(mappedBy = "propertyOwnership", orphanRemoval = true)
    private val lettingAgentAccesses: MutableSet<LettingAgentAccess> = mutableSetOf()

    @OneToMany(mappedBy = "associatedProperty", orphanRemoval = true)
    @NotAudited
    val payments: MutableSet<Payment> = mutableSetOf()

    var numBedrooms: Int? = null

    var billsIncludedList: String? = null

    var customBillsIncluded: String? = null

    var furnishedStatus: FurnishedStatus? = null

    var rentFrequency: RentFrequency? = null

    var customRentFrequency: String? = null

    var customPropertyType: String? = null

    @Column(precision = 9, scale = 2)
    var rentAmount: BigDecimal? = null

    // this is a separate property to whether the property currently has any joint landlords.
    // this tracks whether the user indicated that there were joint landlords.
    // there may be pending invitations that haven't yet been accepted.
    // this is then surfaced to local councils that the user indicated that the property should have joint landlords.
    @Column(nullable = false)
    var markedJointLandlord: Boolean = false

    var lastOccupiedDate: LocalDate? = null

    var licenseProvideLater: Boolean? = null

    var tenancyProvideLater: Boolean? = null

    @Column(name = "renewal_date", nullable = false)
    lateinit var renewalDate: LocalDate
        private set

    @Column(name = "last_deactivated_date")
    var lastDeactivatedDate: LocalDate? = null
        private set

    // Only changes when a payment is taken, whereas renewalDate can also change at other times (e.g. reactivation).
    @Column(name = "paid_for_until", nullable = false)
    lateinit var paidForUntil: LocalDate
        private set

    @Column(name = "system_operator_notes", length = SYSTEM_OPERATOR_NOTES_MAX_LENGTH)
    var systemOperatorNotes: String? = null
        private set

    constructor(
        ownershipType: OwnershipType,
        ownershipTypeBeforePdjb955: OwnershipTypeBeforePdjb955,
        currentNumHouseholds: Int,
        currentNumTenants: Int,
        isOccupied: Boolean,
        registrationNumber: RegistrationNumber,
        landlords: MutableSet<Landlord>,
        propertyBuildType: PropertyType,
        address: Address,
        license: License?,
        correspondenceEmail: String,
        correspondenceAddress: Address,
        renewalDate: LocalDate,
        isActive: Boolean = true,
        numBedrooms: Int? = null,
        billsIncludedList: String? = null,
        customBillsIncluded: String? = null,
        furnishedStatus: FurnishedStatus? = null,
        rentFrequency: RentFrequency? = null,
        customRentFrequency: String? = null,
        rentAmount: BigDecimal? = null,
        customPropertyType: String? = null,
        lastOccupiedDate: LocalDate? = null,
        markedJointLandlord: Boolean = false,
        licenseProvideLater: Boolean? = null,
        tenancyProvideLater: Boolean? = null,
        paidForUntil: LocalDate = renewalDate,
    ) : this() {
        this.ownershipType = ownershipType
        this.ownershipTypeBeforePdjb955 = ownershipTypeBeforePdjb955
        this.currentNumHouseholds = currentNumHouseholds
        this.currentNumTenants = currentNumTenants
        this.isOccupied = isOccupied
        this.registrationNumber = registrationNumber
        this.ownershipLinks = landlords.mapTo(mutableSetOf()) { landlord -> OwnershipLink(landlord, this) }
        this.propertyBuildType = propertyBuildType
        this.address = address
        this.license = license
        this.correspondenceEmail = correspondenceEmail
        this.correspondenceAddress = correspondenceAddress
        this.renewalDate = renewalDate
        this.paidForUntil = paidForUntil
        this.isActive = isActive
        this.numBedrooms = numBedrooms
        this.billsIncludedList = billsIncludedList
        this.customBillsIncluded = customBillsIncluded
        this.furnishedStatus = furnishedStatus
        this.rentFrequency = rentFrequency
        this.customRentFrequency = customRentFrequency
        this.rentAmount = rentAmount
        this.customPropertyType = customPropertyType
        this.lastOccupiedDate = lastOccupiedDate
        this.markedJointLandlord = markedJointLandlord
        this.licenseProvideLater = licenseProvideLater
        this.tenancyProvideLater = tenancyProvideLater
    }

    val licenseType: LicensingType
        get() {
            val storedLicense = license
            return when {
                licenseProvideLater == true -> LicensingType.PROVIDE_LATER
                storedLicense != null -> storedLicense.licenseType
                else -> LicensingType.NO_LICENSING
            }
        }

    val registrationDate: LocalDate
        get() = createdDate.atZone(DateTimeHelper.UK_ZONE).toLocalDate()

    val hasBeenOccupiedSinceRegistration: Boolean
        get() = isOccupied && lastOccupiedDate?.isEqual(registrationDate) == true

    val provideLaterDeadline: LocalDate?
        get() =
            if (hasBeenOccupiedSinceRegistration) {
                registrationDate.plusDays(PROVIDE_LATER_DEADLINE_DAYS.toLong())
            } else {
                null
            }

    val rentIncludesBills: Boolean
        get() = billsIncludedList != null

    fun isOwnedBy(landlord: Landlord): Boolean = ownershipLinks.any { it.landlord.id == landlord.id }

    // TODO PDJB-2149: Remove this function when the ACTIVE_INACTIVE flag is removed
    fun isSolelyOwnedBy(landlord: Landlord): Boolean = ownershipLinks.singleOrNull()?.landlord?.id == landlord.id

    fun removeLandlord(landlord: Landlord) {
        ownershipLinks.removeIf { it.landlord.id == landlord.id }
    }

    fun addLandlord(landlord: Landlord) {
        ownershipLinks.add(OwnershipLink(landlord, this))
    }

    fun deactivate(deactivationDate: LocalDate) {
        isActive = false
        lastDeactivatedDate = deactivationDate
    }

    fun reactivate() {
        isActive = true
        lastDeactivatedDate = null
    }

    fun updatePaidForUntil(newPaidForUntil: LocalDate) {
        paidForUntil = newPaidForUntil
    }

    fun updateRenewalDate(newRenewalDate: LocalDate) {
        renewalDate = newRenewalDate
    }

    fun updateSystemOperatorNotes(notes: String?) {
        systemOperatorNotes = notes
    }
}
