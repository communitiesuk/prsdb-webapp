package uk.gov.communities.prsdb.webapp.database.repository

import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import uk.gov.communities.prsdb.webapp.database.entity.PropertyOwnership
import java.time.Instant
import java.time.LocalDate

// The underscore tells JPA to access fields relating to the referenced table
@Suppress("ktlint:standard:function-naming")
interface PropertyOwnershipRepository :
    JpaRepository<PropertyOwnership, Long>,
    PropertyOwnershipSearchRepository {
    fun existsByIsActiveTrueAndAddress_Uprn(uprn: Long): Boolean

    fun existsByIsActiveTrueAndAddress_UprnAndIdNot(
        uprn: Long,
        id: Long,
    ): Boolean

    fun findAllByOwnershipLinks_Landlord_Id(landlordId: Long): List<PropertyOwnership>

    fun findAllByOwnershipLinks_Landlord_IdAndIsActiveTrue(landlordId: Long): List<PropertyOwnership>

    fun findAllByOwnershipLinks_Landlord_IdAndIsActiveFalse(landlordId: Long): List<PropertyOwnership>

    fun findByRegistrationNumber_Number(registrationNumber: Long): PropertyOwnership?

    fun findByIdAndIsActiveTrue(id: Long): PropertyOwnership?

    fun findByIdAndIsActiveFalse(id: Long): PropertyOwnership?

    fun existsByIdAndIsActiveFalse(id: Long): Boolean

    @Modifying
    @Query("UPDATE PropertyOwnership po SET po.isActive = true WHERE po.id = :id AND po.isActive = false")
    fun claimForReactivation(
        @Param("id") id: Long,
    ): Int

    @Query(
        "SELECT po.id FROM PropertyOwnership po " +
            "LEFT JOIN po.propertyCompliance pc " +
            "WHERE po.isActive AND po.createdDate < :cutoff " +
            "AND po.isOccupied AND NOT po.hasOccupancyBeenUpdated " +
            "AND (po.licenseProvideLater OR po.tenancyProvideLater " +
            "OR pc.gasSafetyCertProvideLater OR pc.electricalSafetyCertProvideLater " +
            "OR pc.epcProvideLater)",
    )
    fun findActivePropertyIdsWithAnyProvideLaterTaskCreatedBefore(
        @Param("cutoff") cutoff: Instant,
    ): List<Long>

    fun existsByOwnershipLinks_Landlord_IdAndIsActiveTrue(landlordId: Long): Boolean

    fun existsByOwnershipLinks_Landlord_IdAndIsActiveFalse(landlordId: Long): Boolean

    fun existsByOwnershipLinks_Landlord_IdAndIsActiveTrueAndIdNot(
        landlordId: Long,
        id: Long,
    ): Boolean

    fun countByCreatedDateBetween(
        start: Instant,
        end: Instant,
    ): Long

    @Query(
        "SELECT COUNT(DISTINCT ol.landlord) FROM PropertyOwnership po " +
            "JOIN po.ownershipLinks ol " +
            "WHERE ol.createdDate BETWEEN :start AND :end",
    )
    fun countDistinctLandlordsWithOwnershipLinkCreatedBetween(
        @Param("start") start: Instant,
        @Param("end") end: Instant,
    ): Long

    @Query(
        value =
            "SELECT COUNT(*) FROM (" +
                "SELECT landlord_id FROM ownership_link WHERE created_date BETWEEN :start AND :end " +
                "GROUP BY landlord_id HAVING COUNT(*) BETWEEN :minimum AND :maximum" +
                ") landlords",
        nativeQuery = true,
    )
    fun countLandlordsWithNumberInRangeOfOwnershipLinksCreatedBetween(
        @Param("start") start: Instant,
        @Param("end") end: Instant,
        @Param("minimum") minimum: Int,
        @Param("maximum") maximum: Int,
    ): Long

    @Query(
        value =
            "SELECT COUNT(*) FROM (" +
                "SELECT landlord_id FROM ownership_link WHERE created_date BETWEEN :start AND :end " +
                "GROUP BY landlord_id HAVING COUNT(*) >= :minimum" +
                ") landlords",
        nativeQuery = true,
    )
    fun countLandlordsWithAtLeastNumberOfOwnershipLinksCreatedBetween(
        @Param("start") start: Instant,
        @Param("end") end: Instant,
        @Param("minimum") minimum: Int,
    ): Long

    @Query(
        value =
            "SELECT COUNT(*) FROM (" +
                "SELECT landlordship_id FROM ownership_link WHERE created_date BETWEEN :start AND :end " +
                "GROUP BY landlordship_id HAVING COUNT(*) > 1" +
                ") properties",
        nativeQuery = true,
    )
    fun countPropertiesWithMultipleOwnershipLinksCreatedBetween(
        @Param("start") start: Instant,
        @Param("end") end: Instant,
    ): Long

    @Query(
        "SELECT COUNT(DISTINCT ol.propertyOwnership) FROM OwnershipLink ol " +
            "WHERE ol.createdDate BETWEEN :start AND :end AND TYPE(ol.landlord) = OrganisationalLandlord",
    )
    fun countPropertiesWithOrganisationalLandlordOwnershipLinkCreatedBetween(
        @Param("start") start: Instant,
        @Param("end") end: Instant,
    ): Long

    @Query(
        "SELECT l.createdDate, MIN(ol.createdDate) FROM PropertyOwnership po " +
            "JOIN po.ownershipLinks ol " +
            "JOIN ol.landlord l " +
            "GROUP BY l.id, l.createdDate " +
            "HAVING MIN(ol.createdDate) BETWEEN :start AND :end",
    )
    fun findLandlordAndFirstOwnershipLinkCreatedDates(
        @Param("start") start: Instant,
        @Param("end") end: Instant,
    ): List<Array<Instant>>

    fun countByOwnershipLinks_Landlord_Id(landlordId: Long): Long

    // The outstanding actions queries share OUTSTANDING_ACTIONS_FROM_WHERE, defined below this interface
    @Query(value = "SELECT COUNT(*) $OUTSTANDING_ACTIONS_FROM_WHERE", nativeQuery = true)
    fun countActivePropertiesWithOutstandingActionsForLandlord(
        @Param("landlordId") landlordId: Long,
        @Param("today") today: LocalDate,
        @Param("gasValidityMonths") gasValidityMonths: Int,
        @Param("eicValidityYears") eicValidityYears: Int,
        @Param("eicCertType") eicCertType: Int,
        @Param("eicrCertType") eicrCertType: Int,
        @Param("epcRatingMin") epcRatingMin: String,
        @Param("epcRatingMax") epcRatingMax: String,
    ): Long

    @Query(
        value = "SELECT po.* $OUTSTANDING_ACTIONS_FROM_WHERE ORDER BY po.id",
        countQuery = "SELECT COUNT(*) $OUTSTANDING_ACTIONS_FROM_WHERE",
        nativeQuery = true,
    )
    fun findActivePropertiesWithOutstandingActionsForLandlord(
        @Param("landlordId") landlordId: Long,
        @Param("today") today: LocalDate,
        @Param("gasValidityMonths") gasValidityMonths: Int,
        @Param("eicValidityYears") eicValidityYears: Int,
        @Param("eicCertType") eicCertType: Int,
        @Param("eicrCertType") eicrCertType: Int,
        @Param("epcRatingMin") epcRatingMin: String,
        @Param("epcRatingMax") epcRatingMax: String,
        pageable: Pageable,
    ): Page<PropertyOwnership>
}

// The certificate checks below mirror the statuses in
// [uk.gov.communities.prsdb.webapp.models.dataModels.ComplianceStatusDataModel], which are derived on read rather
// than stored. As in CertificateExpiryHelper, a certificate has expired when its expiry date is before :today.
// Postgres date + interval arithmetic clamps month ends in the same way as java.time plusMonths and plusYears.

// Licensing or tenancy details to be provided later
private const val PROPERTY_DETAILS_OUTSTANDING =
    """
    (po.license_provide_later IS TRUE
     OR po.tenancy_provide_later IS TRUE)
    """

// Gas: provide later, has faults (supply unknown or certificate missing) or expired
private const val GAS_SAFETY_OUTSTANDING =
    """
    (pc.has_gas_supply IS DISTINCT FROM false
     AND (pc.gas_safety_cert_provide_later IS TRUE
          OR pc.has_gas_supply IS NULL
          OR COALESCE(
                 pc.gas_safety_cert_issue_date + make_interval(months => :gasValidityMonths) < :today,
                 TRUE)))
    """

// Electrical: provide later, has faults (no expiry date) or expired
private const val ELECTRICAL_SAFETY_OUTSTANDING =
    """
    (pc.electrical_safety_cert_provide_later IS TRUE
     OR COALESCE(
            CASE pc.electrical_cert_type
                WHEN :eicCertType
                    THEN pc.eic_issue_date + make_interval(years => :eicValidityYears)
                WHEN :eicrCertType
                    THEN pc.eicr_expiry_date
            END < :today,
            TRUE))
    """

// EPC: provide later, has faults (missing, or low rating while in date or tenancy started before expiry) or expired
private const val EPC_OUTSTANDING =
    """
    (pc.epc_provide_later IS TRUE
     OR (pc.epc_number IS NULL AND pc.epc_exemption_reason IS NULL)
     OR pc.epc_expiry_date < :today
     OR (pc.epc_energy_rating IS NOT NULL
         AND UPPER(pc.epc_energy_rating) COLLATE "C" NOT BETWEEN :epcRatingMin AND :epcRatingMax
         AND pc.epc_mees_exemption_reason IS NULL
         AND (pc.epc_expiry_date >= :today
              OR pc.tenancy_started_before_epc_expiry IS TRUE)))
    """

// A property with no compliance record has no certificate actions, matching the Kotlin rule
private const val COMPLIANCE_OUTSTANDING =
    """
    (pc.id IS NOT NULL
     AND ($GAS_SAFETY_OUTSTANDING
          OR $ELECTRICAL_SAFETY_OUTSTANDING
          OR $EPC_OUTSTANDING))
    """

/**
 * The rule for whether a landlord's property has an outstanding action.
 *
 * This must stay in step with
 * [uk.gov.communities.prsdb.webapp.models.dataModels.OutstandingActionsDataModel.shouldShowOnOutstandingActionsPage].
 * OutstandingActionsPersistenceTests checks that they agree.
 */
private const val OUTSTANDING_ACTIONS_FROM_WHERE =
    """
    FROM property_ownership po
    JOIN ownership_link ol ON ol.landlordship_id = po.id
    LEFT JOIN property_compliance pc ON pc.property_ownership_id = po.id
    WHERE ol.landlord_id = :landlordId
      AND po.is_active
      AND po.is_occupied
      AND ($PROPERTY_DETAILS_OUTSTANDING
           OR $COMPLIANCE_OUTSTANDING)
    """
