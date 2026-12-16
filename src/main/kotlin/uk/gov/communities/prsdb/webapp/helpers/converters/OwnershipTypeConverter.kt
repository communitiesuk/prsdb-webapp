package uk.gov.communities.prsdb.webapp.helpers.converters

import uk.gov.communities.prsdb.webapp.constants.enums.OwnershipType
import uk.gov.communities.prsdb.webapp.constants.enums.OwnershipTypeBeforePdjb955

// TODO PDJB-2019: Delete this once the legacy enum and column are gone.
object OwnershipTypeConverter {
    fun convertToBeforePdjb955(ownershipType: OwnershipType): OwnershipTypeBeforePdjb955 =
        when (ownershipType) {
            OwnershipType.NONE -> OwnershipTypeBeforePdjb955.LEASEHOLD
            OwnershipType.LEASEHOLD_ONLY -> OwnershipTypeBeforePdjb955.LEASEHOLD
            OwnershipType.SOLE_FREEHOLD -> OwnershipTypeBeforePdjb955.FREEHOLD
            OwnershipType.JOINT_TENANTS -> OwnershipTypeBeforePdjb955.SHARE_OF_FREEHOLD
            OwnershipType.TENANTS_IN_COMMON -> OwnershipTypeBeforePdjb955.SHARE_OF_FREEHOLD
            OwnershipType.COMMONHOLD -> OwnershipTypeBeforePdjb955.COMMONHOLD
            OwnershipType.SHARE_OF_SOLE_FREEHOLD -> OwnershipTypeBeforePdjb955.SHARE_OF_FREEHOLD
            OwnershipType.SHARE_OF_JOINT_TENANTS -> OwnershipTypeBeforePdjb955.SHARE_OF_FREEHOLD
            OwnershipType.SHARE_OF_TENANTS_IN_COMMON -> OwnershipTypeBeforePdjb955.SHARE_OF_FREEHOLD
            OwnershipType.SHARE_OF_COMMONHOLD -> OwnershipTypeBeforePdjb955.COMMONHOLD
        }
}
