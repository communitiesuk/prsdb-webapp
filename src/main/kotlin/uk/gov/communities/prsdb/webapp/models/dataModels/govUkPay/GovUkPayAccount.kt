package uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay

enum class GovUkPayAccount {
    ONLINE,
    MOTO,
    ;

    companion object {
        fun fromIsMoto(isMoto: Boolean) = if (isMoto) MOTO else ONLINE
    }
}
