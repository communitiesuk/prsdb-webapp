package uk.gov.communities.prsdb.webapp.database.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.JoinTable
import jakarta.persistence.OneToMany
import jakarta.persistence.OneToOne
import org.hibernate.envers.Audited
import uk.gov.communities.prsdb.webapp.constants.EPC_ACCEPTABLE_RATING_RANGE
import uk.gov.communities.prsdb.webapp.constants.enums.CertificateType
import uk.gov.communities.prsdb.webapp.constants.enums.EpcExemptionReason
import uk.gov.communities.prsdb.webapp.constants.enums.MeesExemptionReason
import uk.gov.communities.prsdb.webapp.exceptions.PrsdbWebException
import uk.gov.communities.prsdb.webapp.helpers.CertificateExpiryHelper
import java.time.LocalDate

@Entity
@Audited
class PropertyCompliance() : ModifiableAuditableEntity() {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0

    @OneToOne(optional = false)
    @JoinColumn(name = "property_ownership_id", nullable = false, unique = true)
    lateinit var propertyOwnership: PropertyOwnership
        private set

    @OneToMany()
    @JoinTable(name = "gas_safety_uploads")
    var gasSafetyFileUploads: MutableList<FileUpload> = mutableListOf()

    var gasSafetyCertIssueDate: LocalDate? = null

    @OneToMany()
    @JoinTable(name = "electrical_safety_uploads")
    var electricalSafetyFileUploads: MutableList<FileUpload> = mutableListOf()

    // Only used for EICRs (and legacy records with no cert type). Set through PropertyComplianceService,
    // which keeps eicrExpiryDate/eicIssueDate mutually exclusive.
    var eicrExpiryDate: LocalDate? = null

    // Only used for EICs. The expiry date is derived from the stored issue date via CertificateExpiryHelper.
    var eicIssueDate: LocalDate? = null

    var electricalCertType: CertificateType? = null

    var epcNumber: String? = null

    var epcExpiryDate: LocalDate? = null

    var tenancyStartedBeforeEpcExpiry: Boolean? = null

    var epcEnergyRating: String? = null

    var epcExemptionReason: EpcExemptionReason? = null

    var epcMeesExemptionReason: MeesExemptionReason? = null

    @Column(nullable = false)
    val hasFireSafetyDeclaration: Boolean = true

    @Column(nullable = false)
    val hasKeepPropertySafeDeclaration: Boolean = true

    @Column(nullable = false)
    val hasResponsibilityToTenantsDeclaration: Boolean = true

    val hasEpcExemption: Boolean
        get() = epcExemptionReason != null

    val gasSafetyCertExpiryDate: LocalDate?
        get() = gasSafetyCertIssueDate?.let { CertificateExpiryHelper.getGasExpiryDate(it) }

    val isGasSafetyCertExpired: Boolean?
        get() = gasSafetyCertIssueDate?.let { CertificateExpiryHelper.isGasIssueDateExpired(it) }

    val isGasSafetyCertMissing: Boolean?
        get() = hasGasSupply?.let { it && gasSafetyCertIssueDate == null }

    val electricalSafetyExpiryDate: LocalDate?
        get() =
            when (electricalCertType) {
                CertificateType.Eic -> eicIssueDate?.let { CertificateExpiryHelper.getEicExpiryDate(it) }

                // Any other cert type, including none, reads the stored column so that records predating the cert
                // type column keep working.
                else -> eicrExpiryDate
            }

    val isElectricalSafetyExpired: Boolean?
        get() =
            when (electricalCertType) {
                CertificateType.Eic -> {
                    eicIssueDate?.let { CertificateExpiryHelper.isEicIssueDateExpired(it) }
                }

                CertificateType.Eicr -> {
                    eicrExpiryDate?.let { CertificateExpiryHelper.isEicrExpiryDateExpired(it) }
                }

                // A record holding an electrical date without a usable cert type is inconsistent, so it is rejected
                // rather than reported as having no certificate.
                else -> {
                    if (eicrExpiryDate == null && eicIssueDate == null) {
                        null
                    } else {
                        throw PrsdbWebException("Electrical cert type must be EIC or EICR but was $electricalCertType")
                    }
                }
            }

    val isElectricalSafetyMissing: Boolean
        get() = electricalSafetyExpiryDate == null

    val isEpcExpired: Boolean?
        get() = epcExpiryDate?.let { CertificateExpiryHelper.isEpcExpiryDateExpired(it) }

    val isEpcRatingLow: Boolean?
        get() {
            val rating = epcEnergyRating?.uppercase() ?: return null
            return if (rating in EPC_ACCEPTABLE_RATING_RANGE) {
                false
            } else {
                epcMeesExemptionReason == null
            }
        }

    val epcHasFaults: Boolean
        get() =
            (!hasEpcNumber && !hasEpcExemption) ||
                (isEpcRatingLow == true && (isEpcExpired == false || tenancyStartedBeforeEpcExpiry == true))

    val hasEpcNumber: Boolean
        get() = epcNumber != null

    val isEpcExpiredAfterTenancyStart: Boolean
        get() = isEpcExpired == true && tenancyStartedBeforeEpcExpiry == false

    val didEpcBecomeExpired: Boolean
        get() = isEpcExpired == true && tenancyStartedBeforeEpcExpiry == null

    val isEpcValidDespiteExpiry: Boolean
        get() = tenancyStartedBeforeEpcExpiry == true && isEpcRatingLow != true

    var hasGasSupply: Boolean? = null

    var gasSafetyCertProvideLater: Boolean? = null

    var electricalSafetyCertProvideLater: Boolean? = null

    var epcProvideLater: Boolean? = null

    constructor(
        propertyOwnership: PropertyOwnership,
        gasSafetyCertIssueDate: LocalDate? = null,
        hasGasSupply: Boolean? = null,
        gasSafetyFileUploads: MutableList<FileUpload> = mutableListOf(),
        eicrExpiryDate: LocalDate? = null,
        eicIssueDate: LocalDate? = null,
        electricalCertType: CertificateType? = null,
        epcNumber: String? = null,
        epcExpiryDate: LocalDate? = null,
        tenancyStartedBeforeEpcExpiry: Boolean? = null,
        epcEnergyRating: String? = null,
        epcExemptionReason: EpcExemptionReason? = null,
        epcMeesExemptionReason: MeesExemptionReason? = null,
        gasSafetyCertProvideLater: Boolean? = null,
        electricalSafetyCertProvideLater: Boolean? = null,
        epcProvideLater: Boolean? = null,
    ) : this() {
        this.propertyOwnership = propertyOwnership
        this.gasSafetyCertIssueDate = gasSafetyCertIssueDate
        this.hasGasSupply = hasGasSupply
        this.gasSafetyFileUploads = gasSafetyFileUploads
        this.eicrExpiryDate = eicrExpiryDate
        this.eicIssueDate = eicIssueDate
        this.electricalCertType = electricalCertType
        this.epcNumber = epcNumber
        this.epcExpiryDate = epcExpiryDate
        this.tenancyStartedBeforeEpcExpiry = tenancyStartedBeforeEpcExpiry
        this.epcEnergyRating = epcEnergyRating
        this.epcExemptionReason = epcExemptionReason
        this.epcMeesExemptionReason = epcMeesExemptionReason
        this.gasSafetyCertProvideLater = gasSafetyCertProvideLater
        this.electricalSafetyCertProvideLater = electricalSafetyCertProvideLater
        this.epcProvideLater = epcProvideLater
    }
}
