package uk.gov.communities.prsdb.webapp.testHelpers

import org.mockito.kotlin.any
import org.mockito.kotlin.whenever
import uk.gov.communities.prsdb.webapp.clients.EncodedClient
import uk.gov.communities.prsdb.webapp.clients.GovUkPayClient
import uk.gov.communities.prsdb.webapp.models.dataModels.encoded.EncodedOrder
import uk.gov.communities.prsdb.webapp.models.dataModels.encoded.EncodedOrderLinks
import uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay.GovUkPayCreateMotoPaymentRequest
import uk.gov.communities.prsdb.webapp.testHelpers.mockObjects.MockGovUkPayData

class MotoPaymentTestHelper {
    companion object {
        const val MOTO_PAYMENT_ID = "test-moto-payment"

        const val MOTO_ONE_TIME_TOKEN = "test-one-time-token"

        const val PAY_NOW_URL = "https://merchants.encoded.services/pay-now/test-order"

        fun stubMotoPaymentAndEncodedOrder(
            govUkPayClient: GovUkPayClient,
            encodedClient: EncodedClient,
        ) {
            whenever(govUkPayClient.createMotoPayment(any())).thenAnswer { invocation ->
                val request = invocation.getArgument<GovUkPayCreateMotoPaymentRequest>(0)
                MockGovUkPayData.createGovUkPayCreatedMotoPayment(
                    paymentId = MOTO_PAYMENT_ID,
                    amount = request.amount,
                    reference = request.reference,
                    oneTimeToken = MOTO_ONE_TIME_TOKEN,
                )
            }
            whenever(encodedClient.createOrder(any())).thenReturn(EncodedOrder("test-order", EncodedOrderLinks(paynow = PAY_NOW_URL)))
        }
    }
}
