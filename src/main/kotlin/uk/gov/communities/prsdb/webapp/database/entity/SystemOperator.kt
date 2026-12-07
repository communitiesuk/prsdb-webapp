package uk.gov.communities.prsdb.webapp.database.entity

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.OneToOne
import uk.gov.communities.prsdb.webapp.constants.enums.SystemOperatorRole

@Entity
class SystemOperator(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,
) : ModifiableAuditableEntity() {
    @OneToOne(optional = false)
    @JoinColumn(name = "subject_identifier", nullable = false, unique = true)
    lateinit var baseUser: PrsdbUser
        private set

    @Column(nullable = false)
    lateinit var role: SystemOperatorRole
        private set

    @Column(nullable = false)
    var name: String = ""

    @Column(nullable = false)
    var email: String = ""

    constructor(
        id: Long,
        baseUser: PrsdbUser,
        role: SystemOperatorRole = SystemOperatorRole.STANDARD,
        name: String = "",
        email: String = "",
    ) : this(id) {
        this.baseUser = baseUser
        this.role = role
        this.name = name
        this.email = email
    }
}
