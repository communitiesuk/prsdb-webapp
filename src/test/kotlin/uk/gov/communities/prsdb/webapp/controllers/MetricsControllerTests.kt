package uk.gov.communities.prsdb.webapp.controllers

import org.hamcrest.Matchers.containsString
import org.hamcrest.Matchers.hasSize
import org.hamcrest.Matchers.not
import org.hamcrest.Matchers.stringContainsInOrder
import org.junit.jupiter.api.BeforeEach
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.kotlin.any
import org.mockito.kotlin.eq
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.security.test.context.support.WithMockUser
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.web.context.WebApplicationContext
import uk.gov.communities.prsdb.webapp.config.MessageSourceConfig
import uk.gov.communities.prsdb.webapp.controllers.MetricsController.Companion.METRICS_URL
import uk.gov.communities.prsdb.webapp.models.dataModels.CloudWatchMetricsDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.CostMetricsDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.JourneyCompletionRatesDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.MetricsDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.PaymentMetricsDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.ReportingPeriod
import uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay.GovUkPayCardBrand
import uk.gov.communities.prsdb.webapp.services.CloudWatchMetricsService
import uk.gov.communities.prsdb.webapp.services.CostExplorerMetricsService
import uk.gov.communities.prsdb.webapp.services.MetricsService
import uk.gov.communities.prsdb.webapp.services.PaymentMetricsService
import uk.gov.communities.prsdb.webapp.services.PlausibleMetricsService
import uk.gov.communities.prsdb.webapp.services.UptimeMetricsService
import java.math.BigDecimal
import java.time.Duration
import java.time.LocalDate
import kotlin.test.Test

@WebMvcTest(MetricsController::class)
@Import(MessageSourceConfig::class)
class MetricsControllerTests(
    @Autowired val webContext: WebApplicationContext,
) : ControllerTest(webContext) {
    @MockitoBean
    lateinit var metricsService: MetricsService

    @MockitoBean
    lateinit var plausibleMetricsService: PlausibleMetricsService

    @MockitoBean
    lateinit var cloudWatchMetricsService: CloudWatchMetricsService

    @MockitoBean
    lateinit var costExplorerMetricsService: CostExplorerMetricsService

    @MockitoBean
    lateinit var paymentMetricsService: PaymentMetricsService

    @MockitoBean
    lateinit var uptimeMetricsService: UptimeMetricsService

    @BeforeEach
    fun setUpDefaultStubs() {
        whenever(costExplorerMetricsService.getMetrics(any(), any())).thenReturn(CostMetricsDataModel())
        whenever(paymentMetricsService.getMetrics(any())).thenReturn(PaymentMetricsDataModel(0L, 0L, 0L, null))
        whenever(paymentMetricsService.getSuccessfulPaymentCountsByCardBrand(any())).thenReturn(null)
    }

    @Test
    fun `getMetrics returns a redirect for unauthenticated user`() {
        mvc
            .get(METRICS_URL)
            .andExpect {
                status { is3xxRedirection() }
            }
    }

    @Test
    @WithMockUser
    fun `getMetrics returns 403 for unauthorized user`() {
        mvc
            .get(METRICS_URL)
            .andExpect {
                status { isForbidden() }
            }
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `getMetrics returns 403 for LANDLORD role`() {
        mvc
            .get(METRICS_URL)
            .andExpect {
                status { isForbidden() }
            }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `getMetrics returns 200 and the metrics view for a system operator`() {
        mvc
            .get(METRICS_URL)
            .andExpect {
                status { isOk() }
                view { name("metrics") }
                model {
                    attributeExists("formModel")
                    attributeExists("metricRows")
                }
            }
    }

    @Test
    fun `submitMetrics returns a redirect for unauthenticated user`() {
        mvc
            .post(METRICS_URL) {
                contentType = MediaType.APPLICATION_FORM_URLENCODED
                with(csrf())
            }.andExpect {
                status { is3xxRedirection() }
            }
    }

    @Test
    @WithMockUser(roles = ["INDIVIDUAL_LANDLORD"])
    fun `submitMetrics returns 403 for LANDLORD role`() {
        mvc
            .post(METRICS_URL) {
                contentType = MediaType.APPLICATION_FORM_URLENCODED
                with(csrf())
            }.andExpect {
                status { isForbidden() }
            }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `submitMetrics re-renders the page with errors for an invalid date range`() {
        mvc
            .post(METRICS_URL) {
                contentType = MediaType.APPLICATION_FORM_URLENCODED
                param("fromDay", "20")
                param("fromMonth", "1")
                param("fromYear", "2025")
                param("toDay", "10")
                param("toMonth", "1")
                param("toYear", "2025")
                with(csrf())
            }.andExpect {
                status { isOk() }
                view { name("metrics") }
                model {
                    attributeHasFieldErrors("formModel", "toDay")
                }
            }

        verifyNoInteractions(
            metricsService,
            plausibleMetricsService,
            cloudWatchMetricsService,
            costExplorerMetricsService,
            paymentMetricsService,
            uptimeMetricsService,
        )
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `submitMetrics re-renders the page without errors for a valid date range`() {
        whenever(metricsService.getMetrics(any())).thenReturn(
            MetricsDataModel(
                numberOfLandlordRegistrations = 0L,
                numberOfVerifiedLandlords = 0L,
                numberOfProperties = 0L,
                numberOfPropertiesWithMultipleLandlords = 0L,
                numberOfPropertiesWithOrganisationalLandlord = 0L,
                numberOfLandlordsWithAProperty = 0L,
                numberOfLandlordsWithOneProperty = 0L,
                numberOfLandlordsWithTwoToNineProperties = 0L,
                numberOfLandlordsWithTenOrMoreProperties = 0L,
                medianTimeToFirstProperty = null,
                p90TimeToFirstProperty = null,
                p95TimeToFirstProperty = null,
            ),
        )
        whenever(plausibleMetricsService.getCompletionRates(any())).thenReturn(
            JourneyCompletionRatesDataModel(null, null, null),
        )
        whenever(cloudWatchMetricsService.getMetrics(any())).thenReturn(
            CloudWatchMetricsDataModel(null, null, null, null, null, null),
        )

        mvc
            .post(METRICS_URL) {
                contentType = MediaType.APPLICATION_FORM_URLENCODED
                param("fromDay", "10")
                param("fromMonth", "1")
                param("fromYear", "2025")
                param("toDay", "20")
                param("toMonth", "1")
                param("toYear", "2025")
                with(csrf())
            }.andExpect {
                status { isOk() }
                view { name("metrics") }
                model {
                    attributeHasNoErrors("formModel")
                }
            }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `submitMetrics populates thirty-seven metric rows for a valid date range`() {
        whenever(metricsService.getMetrics(any())).thenReturn(
            MetricsDataModel(
                numberOfLandlordRegistrations = 5L,
                numberOfVerifiedLandlords = 4L,
                numberOfProperties = 3L,
                numberOfPropertiesWithMultipleLandlords = 14L,
                numberOfPropertiesWithOrganisationalLandlord = 15L,
                numberOfLandlordsWithAProperty = 2L,
                numberOfLandlordsWithOneProperty = 11L,
                numberOfLandlordsWithTwoToNineProperties = 12L,
                numberOfLandlordsWithTenOrMoreProperties = 13L,
                medianTimeToFirstProperty = Duration.ofDays(4),
                p90TimeToFirstProperty = Duration.ofDays(10),
                p95TimeToFirstProperty = Duration.ofDays(20),
            ),
        )
        whenever(plausibleMetricsService.getCompletionRates(any())).thenReturn(
            JourneyCompletionRatesDataModel(73.24, 25.0, null),
        )
        whenever(plausibleMetricsService.getTransactionCounts(any())).thenReturn(725L)
        whenever(cloudWatchMetricsService.getMetrics(any())).thenReturn(
            CloudWatchMetricsDataModel(73.4, 41.2, 62.5, 18.9, 0.82, 0.05),
        )
        whenever(costExplorerMetricsService.getMetrics(any(), any())).thenReturn(
            CostMetricsDataModel(
                totalCost = BigDecimal("123.45"),
                costPerTransaction = BigDecimal("0.17"),
                currencyCode = "USD",
                isEstimated = false,
            ),
        )
        whenever(uptimeMetricsService.getUptimePercentage(any())).thenReturn(BigDecimal("99.930"))

        mvc
            .post(METRICS_URL) {
                contentType = MediaType.APPLICATION_FORM_URLENCODED
                param("fromDay", "10")
                param("fromMonth", "1")
                param("fromYear", "2025")
                param("toDay", "20")
                param("toMonth", "1")
                param("toYear", "2025")
                with(csrf())
            }.andExpect {
                status { isOk() }
                view { name("metrics") }
                model {
                    attribute("metricRows", hasSize<Any>(37))
                }
                content {
                    string(
                        stringContainsInOrder(
                            "Uptime",
                            "99.930%",
                            "Number of registrations (landlords)",
                            "Number of properties",
                            "3",
                            "Number of properties with more than one landlord",
                            "14",
                            "Number of properties with at least one organisational landlord",
                            "15",
                            "Number of landlords with at least 1 property",
                            "2",
                            "Number of landlords with exactly 1 property",
                            "11",
                            "Number of landlords with 2–9 properties",
                            "12",
                            "Number of landlords with 10+ properties",
                            "13",
                            "Peak memory utilisation",
                            "73.40%",
                            "Average memory utilisation",
                            "41.20%",
                            "Peak CPU utilisation",
                            "62.50%",
                            "ElastiCache ECPU consumption",
                            "18.90",
                            "Client error rate (HTTP 4xx)",
                            "0.82%",
                            "Server error rate (HTTP 5xx)",
                            "0.05%",
                            "Total number of transactions",
                            "725",
                            "Total AWS cost",
                            "123.45 USD",
                            "Cost per transaction",
                            "0.17 USD",
                        ),
                    )
                    string(not(containsString("18.90%")))
                }
            }

        verify(plausibleMetricsService).getTransactionCounts(any())
        verify(costExplorerMetricsService).getMetrics(any(), eq(725L))
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `submitMetrics renders estimated cost metrics`() {
        stubNonCostMetricsServices()
        whenever(costExplorerMetricsService.getMetrics(any(), any())).thenReturn(
            CostMetricsDataModel(
                totalCost = BigDecimal("123.45"),
                costPerTransaction = BigDecimal("0.17"),
                currencyCode = "USD",
                isEstimated = true,
            ),
        )

        mvc
            .post(METRICS_URL) {
                contentType = MediaType.APPLICATION_FORM_URLENCODED
                param("fromDay", "10")
                param("fromMonth", "1")
                param("fromYear", "2025")
                param("toDay", "20")
                param("toMonth", "1")
                param("toYear", "2025")
                with(csrf())
            }.andExpect {
                status { isOk() }
                content {
                    string(
                        stringContainsInOrder(
                            "Total AWS cost",
                            "123.45 USD (estimated)",
                            "Cost per transaction",
                            "0.17 USD (estimated)",
                        ),
                    )
                }
            }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `submitMetrics renders no data for a missing cost per transaction`() {
        stubNonCostMetricsServices()
        whenever(costExplorerMetricsService.getMetrics(any(), any())).thenReturn(
            CostMetricsDataModel(
                totalCost = BigDecimal("123.45"),
                currencyCode = "USD",
            ),
        )

        mvc
            .post(METRICS_URL) {
                contentType = MediaType.APPLICATION_FORM_URLENCODED
                param("fromDay", "10")
                param("fromMonth", "1")
                param("fromYear", "2025")
                param("toDay", "20")
                param("toMonth", "1")
                param("toYear", "2025")
                with(csrf())
            }.andExpect {
                status { isOk() }
                content {
                    string(
                        stringContainsInOrder(
                            "Total AWS cost",
                            "123.45 USD",
                            "Cost per transaction",
                            "No data",
                        ),
                    )
                }
            }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `submitMetrics renders no data for absent cost metrics`() {
        stubNonCostMetricsServices()

        mvc
            .post(METRICS_URL) {
                contentType = MediaType.APPLICATION_FORM_URLENCODED
                param("fromDay", "10")
                param("fromMonth", "1")
                param("fromYear", "2025")
                param("toDay", "20")
                param("toMonth", "1")
                param("toYear", "2025")
                with(csrf())
            }.andExpect {
                status { isOk() }
                content {
                    string(
                        stringContainsInOrder(
                            "Total AWS cost",
                            "No data",
                            "Cost per transaction",
                            "No data",
                        ),
                    )
                }
            }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `submitMetrics renders the successful and failed payment counts and the total and average successful payment amounts`() {
        stubNonCostMetricsServices()
        whenever(paymentMetricsService.getMetrics(any())).thenReturn(PaymentMetricsDataModel(1234L, 5L, 6683915L, 5416.67))

        mvc
            .post(METRICS_URL) {
                contentType = MediaType.APPLICATION_FORM_URLENCODED
                param("fromDay", "10")
                param("fromMonth", "1")
                param("fromYear", "2025")
                param("toDay", "20")
                param("toMonth", "1")
                param("toYear", "2025")
                with(csrf())
            }.andExpect {
                status { isOk() }
                content {
                    string(
                        stringContainsInOrder(
                            "Number of successful payments",
                            "1,234",
                            "Number of failed payments",
                            "5",
                            "Total value of successful payments",
                            "£66,839.15",
                            "Average value of successful payments",
                            "£54.17",
                        ),
                    )
                }
            }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `submitMetrics renders no data for the average payment amount when there are no successful payments`() {
        stubNonCostMetricsServices()

        mvc
            .post(METRICS_URL) {
                contentType = MediaType.APPLICATION_FORM_URLENCODED
                param("fromDay", "10")
                param("fromMonth", "1")
                param("fromYear", "2025")
                param("toDay", "20")
                param("toMonth", "1")
                param("toYear", "2025")
                with(csrf())
            }.andExpect {
                status { isOk() }
                content {
                    string(stringContainsInOrder("Average value of successful payments", "No data"))
                }
            }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `submitMetrics renders the successful payment count for every card type`() {
        stubNonCostMetricsServices()
        whenever(paymentMetricsService.getSuccessfulPaymentCountsByCardBrand(any())).thenReturn(
            GovUkPayCardBrand.entries.associateWith { 0L } +
                mapOf(GovUkPayCardBrand.VISA to 1200L, GovUkPayCardBrand.MASTER_CARD to 34L),
        )

        mvc
            .post(METRICS_URL) {
                contentType = MediaType.APPLICATION_FORM_URLENCODED
                param("fromDay", "10")
                param("fromMonth", "1")
                param("fromYear", "2025")
                param("toDay", "20")
                param("toMonth", "1")
                param("toYear", "2025")
                with(csrf())
            }.andExpect {
                status { isOk() }
                content {
                    string(
                        stringContainsInOrder(
                            "Number of successful payments by card type: Visa",
                            "1,200",
                            "Number of successful payments by card type: Mastercard",
                            "34",
                            "Number of successful payments by card type: American Express",
                            "0",
                            "Number of successful payments by card type: Maestro",
                            "0",
                            "Number of successful payments by card type: Diners Club",
                            "0",
                            "Number of successful payments by card type: Discover",
                            "0",
                            "Number of successful payments by card type: JCB",
                            "0",
                            "Number of successful payments by card type: UnionPay",
                            "0",
                        ),
                    )
                }
            }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `submitMetrics renders no data for every card type when the card type counts are unavailable`() {
        stubNonCostMetricsServices()

        mvc
            .post(METRICS_URL) {
                contentType = MediaType.APPLICATION_FORM_URLENCODED
                param("fromDay", "10")
                param("fromMonth", "1")
                param("fromYear", "2025")
                param("toDay", "20")
                param("toMonth", "1")
                param("toYear", "2025")
                with(csrf())
            }.andExpect {
                status { isOk() }
                content {
                    string(
                        stringContainsInOrder(
                            "Number of successful payments by card type: Visa",
                            "No data",
                            "Number of successful payments by card type: UnionPay",
                            "No data",
                        ),
                    )
                }
            }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `getMetrics does not render the payments explanation when there are no metric rows`() {
        mvc
            .get(METRICS_URL)
            .andExpect {
                status { isOk() }
                content { string(not(containsString("Payment metrics count payments started in the reporting period"))) }
            }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `submitMetrics renders the payments explanation when metric rows are populated`() {
        stubNonCostMetricsServices()

        mvc
            .post(METRICS_URL) {
                contentType = MediaType.APPLICATION_FORM_URLENCODED
                param("fromDay", "10")
                param("fromMonth", "1")
                param("fromYear", "2025")
                param("toDay", "20")
                param("toMonth", "1")
                param("toYear", "2025")
                with(csrf())
            }.andExpect {
                status { isOk() }
                content {
                    string(
                        containsString(
                            "Payment metrics count payments started in the reporting period, including payments taken over the phone. " +
                                "Failed payments include payments the user abandoned or cancelled, as well as declined payments. " +
                                "They do not include payments cancelled by the service. " +
                                "Successful payments by card type come from GOV.UK Pay, " +
                                "so may not exactly match the number of successful payments.",
                        ),
                    )
                }
            }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `submitMetrics renders no data for uptime when it is unavailable`() {
        stubNonCostMetricsServices()
        whenever(uptimeMetricsService.getUptimePercentage(any())).thenReturn(null)

        mvc
            .post(METRICS_URL) {
                contentType = MediaType.APPLICATION_FORM_URLENCODED
                param("fromDay", "10")
                param("fromMonth", "1")
                param("fromYear", "2025")
                param("toDay", "20")
                param("toMonth", "1")
                param("toYear", "2025")
                with(csrf())
            }.andExpect {
                status { isOk() }
                content {
                    string(stringContainsInOrder("Uptime", "No data", "Number of registrations (landlords)"))
                }
            }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `submitMetrics requests uptime for the reporting period`() {
        stubNonCostMetricsServices()

        mvc
            .post(METRICS_URL) {
                contentType = MediaType.APPLICATION_FORM_URLENCODED
                param("fromDay", "10")
                param("fromMonth", "1")
                param("fromYear", "2025")
                param("toDay", "20")
                param("toMonth", "1")
                param("toYear", "2025")
                with(csrf())
            }.andExpect {
                status { isOk() }
            }

        verify(uptimeMetricsService).getUptimePercentage(
            ReportingPeriod.fromDateRange(LocalDate.of(2025, 1, 10), LocalDate.of(2025, 1, 20)),
        )
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `getMetrics does not render the uptime explanation when there are no metric rows`() {
        mvc
            .get(METRICS_URL)
            .andExpect {
                status { isOk() }
                content { string(not(containsString("Uptime is measured by Sentry"))) }
            }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `submitMetrics renders the uptime explanation when metric rows are populated`() {
        stubNonCostMetricsServices()

        mvc
            .post(METRICS_URL) {
                contentType = MediaType.APPLICATION_FORM_URLENCODED
                param("fromDay", "10")
                param("fromMonth", "1")
                param("fromYear", "2025")
                param("toDay", "20")
                param("toMonth", "1")
                param("toYear", "2025")
                with(csrf())
            }.andExpect {
                status { isOk() }
                content {
                    string(
                        containsString(
                            "Uptime is measured by Sentry and does not count missed checks or failures outside an outage.",
                        ),
                    )
                }
            }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `getMetrics does not render the completion rate explanation when there are no metric rows`() {
        mvc
            .get(METRICS_URL)
            .andExpect {
                status { isOk() }
                content { string(not(containsString("Completion rates for landlord and local council user registration"))) }
            }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `submitMetrics renders the completion rate explanation when metric rows are populated`() {
        whenever(metricsService.getMetrics(any())).thenReturn(
            MetricsDataModel(
                numberOfLandlordRegistrations = 5L,
                numberOfVerifiedLandlords = 4L,
                numberOfProperties = 3L,
                numberOfPropertiesWithMultipleLandlords = 0L,
                numberOfPropertiesWithOrganisationalLandlord = 0L,
                numberOfLandlordsWithAProperty = 2L,
                numberOfLandlordsWithOneProperty = 0L,
                numberOfLandlordsWithTwoToNineProperties = 0L,
                numberOfLandlordsWithTenOrMoreProperties = 0L,
                medianTimeToFirstProperty = Duration.ofDays(4),
                p90TimeToFirstProperty = Duration.ofDays(10),
                p95TimeToFirstProperty = Duration.ofDays(20),
            ),
        )
        whenever(plausibleMetricsService.getCompletionRates(any())).thenReturn(
            JourneyCompletionRatesDataModel(73.24, 25.0, null),
        )
        whenever(cloudWatchMetricsService.getMetrics(any())).thenReturn(
            CloudWatchMetricsDataModel(73.4, 41.2, 62.5, 18.9, 0.82, 0.05),
        )

        mvc
            .post(METRICS_URL) {
                contentType = MediaType.APPLICATION_FORM_URLENCODED
                param("fromDay", "10")
                param("fromMonth", "1")
                param("fromYear", "2025")
                param("toDay", "20")
                param("toMonth", "1")
                param("toYear", "2025")
                with(csrf())
            }.andExpect {
                status { isOk() }
                content { string(containsString("Completion rates for landlord and local council user registration")) }
            }
    }

    @Test
    @WithMockUser(roles = ["SYSTEM_OPERATOR"])
    fun `submitMetrics leaves metric rows empty for an invalid date range`() {
        mvc
            .post(METRICS_URL) {
                contentType = MediaType.APPLICATION_FORM_URLENCODED
                param("fromDay", "20")
                param("fromMonth", "1")
                param("fromYear", "2025")
                param("toDay", "10")
                param("toMonth", "1")
                param("toYear", "2025")
                with(csrf())
            }.andExpect {
                status { isOk() }
                model {
                    attribute("metricRows", hasSize<Any>(0))
                }
            }
    }

    private fun stubNonCostMetricsServices() {
        whenever(metricsService.getMetrics(any())).thenReturn(
            MetricsDataModel(
                numberOfLandlordRegistrations = 0L,
                numberOfVerifiedLandlords = 0L,
                numberOfProperties = 0L,
                numberOfPropertiesWithMultipleLandlords = 0L,
                numberOfPropertiesWithOrganisationalLandlord = 0L,
                numberOfLandlordsWithAProperty = 0L,
                numberOfLandlordsWithOneProperty = 0L,
                numberOfLandlordsWithTwoToNineProperties = 0L,
                numberOfLandlordsWithTenOrMoreProperties = 0L,
                medianTimeToFirstProperty = null,
                p90TimeToFirstProperty = null,
                p95TimeToFirstProperty = null,
            ),
        )
        whenever(plausibleMetricsService.getCompletionRates(any())).thenReturn(
            JourneyCompletionRatesDataModel(null, null, null),
        )
        whenever(plausibleMetricsService.getTransactionCounts(any())).thenReturn(0L)
        whenever(cloudWatchMetricsService.getMetrics(any())).thenReturn(
            CloudWatchMetricsDataModel(null, null, null, null, null, null),
        )
    }
}
