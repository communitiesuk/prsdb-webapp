package uk.gov.communities.prsdb.webapp.models.dataModels

data class PaymentMetricsDataModel(
    val numberOfSuccessfulPayments: Long,
    val numberOfFailedPayments: Long,
    val averageSuccessfulPaymentAmountInPence: Double?,
)
