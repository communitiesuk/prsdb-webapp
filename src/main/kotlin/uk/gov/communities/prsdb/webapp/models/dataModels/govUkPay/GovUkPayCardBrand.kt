package uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay

// Card brand values: https://docs.payments.service.gov.uk/api_reference/search_payments_reference/
enum class GovUkPayCardBrand(
    val apiValue: String,
) {
    VISA("visa"),
    MASTER_CARD("master-card"),
    AMERICAN_EXPRESS("american-express"),
    MAESTRO("maestro"),
    DINERS_CLUB("diners-club"),
    DISCOVER("discover"),
    JCB("jcb"),
    UNIONPAY("unionpay"),
}
