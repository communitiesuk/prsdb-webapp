package uk.gov.communities.prsdb.webapp.integration

import com.microsoft.playwright.Page
import com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.whenever
import org.springframework.test.context.bean.override.mockito.MockitoBean
import uk.gov.communities.prsdb.webapp.clients.GovUkPayClient
import uk.gov.communities.prsdb.webapp.clients.PlausibleClient
import uk.gov.communities.prsdb.webapp.clients.SentryClient
import uk.gov.communities.prsdb.webapp.controllers.RegisterLandlordController.Companion.LANDLORD_REGISTRATION_CONFIRMATION_ROUTE
import uk.gov.communities.prsdb.webapp.integration.pageObjects.components.BaseComponent
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.MetricsPage
import uk.gov.communities.prsdb.webapp.integration.pageObjects.pages.basePages.BasePage.Companion.assertPageIs
import uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay.GovUkPayAccount
import uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay.GovUkPayCardBrand
import uk.gov.communities.prsdb.webapp.models.dataModels.plausible.PlausibleQuery
import uk.gov.communities.prsdb.webapp.models.dataModels.plausible.PlausibleQueryResponse
import uk.gov.communities.prsdb.webapp.models.dataModels.plausible.PlausibleResultRow
import uk.gov.communities.prsdb.webapp.models.dataModels.sentry.SentryUptimeCheckCounts
import uk.gov.communities.prsdb.webapp.services.PlausibleMetricsService.Companion.LANDLORD_REGISTRATION_PRIVACY_NOTICE_ROUTE
import uk.gov.communities.prsdb.webapp.services.PlausibleMetricsService.Companion.LOCAL_COUNCIL_USER_REGISTRATION_CONFIRMATION_ROUTE
import uk.gov.communities.prsdb.webapp.services.PlausibleMetricsService.Companion.LOCAL_COUNCIL_USER_REGISTRATION_PRIVACY_NOTICE_ROUTE
import uk.gov.communities.prsdb.webapp.services.PlausibleMetricsService.Companion.PROPERTY_REGISTRATION_CONFIRMATION_ROUTE
import uk.gov.communities.prsdb.webapp.services.PlausibleMetricsService.Companion.PROPERTY_REGISTRATION_LOOKUP_ADDRESS_ROUTE

class MetricsSinglePageTests : IntegrationTestWithImmutableData("data-metrics-local.sql") {
    @MockitoBean
    private lateinit var plausibleClient: PlausibleClient

    @MockitoBean
    private lateinit var govUkPayClient: GovUkPayClient

    @MockitoBean
    private lateinit var sentryClient: SentryClient

    @BeforeEach
    fun setUp() {
        whenever(sentryClient.getUptimeCheckCounts(any(), any())).thenReturn(
            SentryUptimeCheckCounts(success = 43_165, failure = 3, failureIncident = 30, missedWindow = 2),
        )
        whenever(govUkPayClient.countPayments(any(), any(), any(), any(), any())).thenAnswer { invocation ->
            val cardBrand = invocation.arguments[1] as GovUkPayCardBrand
            val account = invocation.arguments[4] as GovUkPayAccount
            when {
                cardBrand == GovUkPayCardBrand.VISA && account == GovUkPayAccount.ONLINE -> 2
                cardBrand == GovUkPayCardBrand.VISA && account == GovUkPayAccount.MOTO -> 1
                cardBrand == GovUkPayCardBrand.MASTER_CARD && account == GovUkPayAccount.ONLINE -> 1
                else -> 0
            }
        }
        whenever(plausibleClient.query(any())).thenAnswer { invocation ->
            val query = invocation.arguments[0] as PlausibleQuery
            if (query.dimensions.isEmpty()) {
                PlausibleQueryResponse(listOf(PlausibleResultRow(metrics = listOf(753.0), dimensions = emptyList())))
            } else {
                PlausibleQueryResponse(
                    listOf(
                        completionRow(LANDLORD_REGISTRATION_PRIVACY_NOTICE_ROUTE, 1000.0, 1200.0),
                        completionRow(LANDLORD_REGISTRATION_CONFIRMATION_ROUTE, 732.0, 800.0),
                        completionRow(PROPERTY_REGISTRATION_LOOKUP_ADDRESS_ROUTE, 60.0, 80.0),
                        completionRow(PROPERTY_REGISTRATION_CONFIRMATION_ROUTE, 18.0, 20.0),
                        completionRow(LOCAL_COUNCIL_USER_REGISTRATION_PRIVACY_NOTICE_ROUTE, 3.0, 4.0),
                        completionRow(LOCAL_COUNCIL_USER_REGISTRATION_CONFIRMATION_ROUTE, 1.0, 2.0),
                    ),
                )
            }
        }
    }

    private fun completionRow(
        page: String,
        visitors: Double,
        pageViews: Double,
    ) = PlausibleResultRow(metrics = listOf(visitors, pageViews), dimensions = listOf(page))

    @Test
    fun `the metrics page loads with both reporting-period date inputs and a refresh button`(page: Page) {
        val metricsPage = navigator.goToMetricsPage()

        BaseComponent.assertThat(metricsPage.form.fromDay).isVisible()
        BaseComponent.assertThat(metricsPage.form.fromMonth).isVisible()
        BaseComponent.assertThat(metricsPage.form.fromYear).isVisible()
        BaseComponent.assertThat(metricsPage.form.toDay).isVisible()
        BaseComponent.assertThat(metricsPage.form.toMonth).isVisible()
        BaseComponent.assertThat(metricsPage.form.toYear).isVisible()
        BaseComponent.assertThat(metricsPage.refreshButton).isVisible()
    }

    @Test
    fun `submitting a reversed date range shows the range error against the to-date only`(page: Page) {
        val metricsPage = navigator.goToMetricsPage()

        metricsPage.submitDateRange("20", "1", "2025", "10", "1", "2025")

        val reloadedPage = assertPageIs(page, MetricsPage::class)
        assertThat(reloadedPage.form.getErrorMessage("toDate"))
            .containsText("The ‘to’ date must be the same as or after the ‘from’ date")
        assertThat(reloadedPage.form.getErrorMessage("fromDate")).hasCount(0)
    }

    @Test
    fun `submitting an impossible to-date shows the date error against the to-date`(page: Page) {
        val metricsPage = navigator.goToMetricsPage()

        metricsPage.submitDateRange("10", "1", "2025", "31", "2", "2025")

        val reloadedPage = assertPageIs(page, MetricsPage::class)
        assertThat(reloadedPage.form.getErrorMessage("toDate")).containsText("You must enter a real date")
    }

    // This tests the shared date input template fragment used on this page, rather than anything specific to this page.
    // If it fails, check that fragment's error message markup.
    // If this test is removed, add an equivalent to another page that uses the same fragment.
    @Test
    fun `date error messages include a visually hidden error prefix`(page: Page) {
        val metricsPage = navigator.goToMetricsPage()

        metricsPage.submitDateRange("10", "1", "2025", "40", "2", "2025")

        val reloadedPage = assertPageIs(page, MetricsPage::class)
        assertThat(reloadedPage.form.getErrorMessage("toDate").locator(".govuk-visually-hidden")).containsText("Error:")
    }

    @Test
    fun `submitting a valid date range re-renders the page without errors`(page: Page) {
        val metricsPage = navigator.goToMetricsPage()

        metricsPage.submitDateRange("10", "1", "2025", "20", "1", "2025")

        val reloadedPage = assertPageIs(page, MetricsPage::class)
        BaseComponent.assertThat(reloadedPage.errorSummary).not().isVisible()
    }

    @Test
    fun `the 2030 cohort renders the seven metrics with exact median, p90 and p95 in days`(page: Page) {
        val metricsPage = navigator.goToMetricsPage()

        metricsPage.submitDateRange("1", "1", "2030", "31", "12", "2030")

        val reloadedPage = assertPageIs(page, MetricsPage::class)
        assertThat(reloadedPage.metricsList.rowValue(0)).containsText("121")
        assertThat(reloadedPage.metricsList.rowValue(1)).containsText("97")
        assertThat(reloadedPage.metricsList.rowValue(2)).containsText("101")
        assertThat(reloadedPage.metricsList.rowValue(5)).containsText("101")
        assertThat(reloadedPage.metricsList.rowValue(9)).containsText("50 days")
        assertThat(reloadedPage.metricsList.rowValue(10)).containsText("90 days")
        assertThat(reloadedPage.metricsList.rowValue(11)).containsText("95 days")
    }

    @Test
    fun `the 2028 cohort renders multi-unit median, p90 and p95 durations down to minutes`(page: Page) {
        val metricsPage = navigator.goToMetricsPage()

        metricsPage.submitDateRange("1", "1", "2028", "31", "12", "2028")

        val reloadedPage = assertPageIs(page, MetricsPage::class)
        assertThat(reloadedPage.metricsList.rowValue(0)).containsText("120")
        assertThat(reloadedPage.metricsList.rowValue(1)).containsText("72")
        assertThat(reloadedPage.metricsList.rowValue(2)).containsText("100")
        assertThat(reloadedPage.metricsList.rowValue(5)).containsText("100")
        assertThat(reloadedPage.metricsList.rowValue(9)).hasText("22 minutes")
        assertThat(reloadedPage.metricsList.rowValue(10)).hasText("1 day, 6 hours, 21 minutes")
        assertThat(reloadedPage.metricsList.rowValue(11)).hasText("2 days, 43 minutes")
    }

    @Test
    fun `the 2031 cohort counts joint landlord joins and reports positive durations`(page: Page) {
        val metricsPage = navigator.goToMetricsPage()

        metricsPage.submitDateRange("1", "1", "2031", "31", "12", "2031")

        val reloadedPage = assertPageIs(page, MetricsPage::class)
        assertThat(reloadedPage.metricsList.rowValue(0)).containsText("4")
        assertThat(reloadedPage.metricsList.rowValue(1)).containsText("4")
        assertThat(reloadedPage.metricsList.rowValue(2)).containsText("1")
        assertThat(reloadedPage.metricsList.rowValue(3)).hasText("1")
        assertThat(reloadedPage.metricsList.rowValue(4)).hasText("0")
        assertThat(reloadedPage.metricsList.rowValue(5)).containsText("4")
        assertThat(reloadedPage.metricsList.rowValue(6)).hasText("4")
        assertThat(reloadedPage.metricsList.rowValue(7)).hasText("0")
        assertThat(reloadedPage.metricsList.rowValue(8)).hasText("0")
        assertThat(reloadedPage.metricsList.rowValue(9)).containsText("2 days")
        assertThat(reloadedPage.metricsList.rowValue(10)).containsText("2 days")
        assertThat(reloadedPage.metricsList.rowValue(11)).containsText("2 days")
        assertThat(reloadedPage.metricsList.rowKey(9))
            .containsText("Median time between registration and first property registration or joining an existing property")
        assertThat(reloadedPage.metricsList.rowKey(10))
            .containsText("90th percentile time between registration and first property registration or joining an existing property")
        assertThat(reloadedPage.metricsList.rowKey(11))
            .containsText("95th percentile time between registration and first property registration or joining an existing property")
    }

    @Test
    fun `the 2032 payments cohort renders the successful and failed payment counts and the total and average successful amounts`(
        page: Page,
    ) {
        val metricsPage = navigator.goToMetricsPage()

        metricsPage.submitDateRange("1", "1", "2032", "31", "12", "2032")

        val reloadedPage = assertPageIs(page, MetricsPage::class)
        assertThat(reloadedPage.metricsList.rowValue(25)).hasText("3")
        assertThat(reloadedPage.metricsList.rowValue(26)).hasText("2")
        assertThat(reloadedPage.metricsList.rowValue(27)).hasText("£162.50")
        assertThat(reloadedPage.metricsList.rowValue(28)).hasText("£54.17")
    }

    @Test
    fun `the 2032 payments cohort renders the successful payments by card type rows from the GOV UK Pay stub`(page: Page) {
        val metricsPage = navigator.goToMetricsPage()

        metricsPage.submitDateRange("1", "1", "2032", "31", "12", "2032")

        val reloadedPage = assertPageIs(page, MetricsPage::class)
        assertThat(reloadedPage.metricsList.rowKey(29)).containsText("Number of successful payments by card type: Visa")
        assertThat(reloadedPage.metricsList.rowValue(29)).hasText("3")
        assertThat(reloadedPage.metricsList.rowKey(30)).containsText("Number of successful payments by card type: Mastercard")
        assertThat(reloadedPage.metricsList.rowValue(30)).hasText("1")
        assertThat(reloadedPage.metricsList.rowKey(36)).containsText("Number of successful payments by card type: UnionPay")
        assertThat(reloadedPage.metricsList.rowValue(36)).hasText("0")
    }

    @Test
    fun `the 2033 cohort counts landlords by portfolio size and properties with an organisational landlord`(page: Page) {
        val metricsPage = navigator.goToMetricsPage()

        metricsPage.submitDateRange("1", "1", "2033", "31", "12", "2033")

        val reloadedPage = assertPageIs(page, MetricsPage::class)
        assertThat(reloadedPage.metricsList.rowValue(0)).hasText("2")
        assertThat(reloadedPage.metricsList.rowValue(1)).hasText("2")
        assertThat(reloadedPage.metricsList.rowValue(2)).hasText("14")
        assertThat(reloadedPage.metricsList.rowValue(3)).hasText("0")
        assertThat(reloadedPage.metricsList.rowValue(4)).hasText("1")
        assertThat(reloadedPage.metricsList.rowValue(5)).hasText("3")
        assertThat(reloadedPage.metricsList.rowValue(6)).hasText("1")
        assertThat(reloadedPage.metricsList.rowValue(7)).hasText("1")
        assertThat(reloadedPage.metricsList.rowValue(8)).hasText("1")
    }

    @Test
    fun `submitting a valid date range renders the CloudWatch utilisation and error rate rows from the local stub`(page: Page) {
        val metricsPage = navigator.goToMetricsPage()

        metricsPage.submitDateRange("1", "9", "2024", "30", "6", "2025")

        val reloadedPage = assertPageIs(page, MetricsPage::class)
        assertThat(reloadedPage.metricsList.rowValue(16)).containsText("73.40%")
        assertThat(reloadedPage.metricsList.rowValue(17)).containsText("41.20%")
        assertThat(reloadedPage.metricsList.rowValue(18)).containsText("62.50%")
        assertThat(reloadedPage.metricsList.rowValue(19)).hasText("18.90")
        assertThat(reloadedPage.metricsList.rowValue(20)).containsText("0.82%")
        assertThat(reloadedPage.metricsList.rowValue(21)).containsText("0.05%")
    }

    @Test
    fun `submitting a valid date range renders the uptime row from Sentry before the CloudWatch rows`(page: Page) {
        val metricsPage = navigator.goToMetricsPage()

        metricsPage.submitDateRange("1", "9", "2024", "30", "6", "2025")

        val reloadedPage = assertPageIs(page, MetricsPage::class)
        assertThat(reloadedPage.metricsList.rowKey(15)).containsText("Uptime")
        assertThat(reloadedPage.metricsList.rowValue(15)).hasText("99.930%")
        assertThat(reloadedPage.metricsList.rowKey(16)).containsText("Peak memory utilisation")
    }

    @Test
    fun `submitting a valid date range renders the completion-rate and transaction-count rows from the Plausible stub`(page: Page) {
        val metricsPage = navigator.goToMetricsPage()

        metricsPage.submitDateRange("1", "9", "2024", "30", "6", "2025")

        val reloadedPage = assertPageIs(page, MetricsPage::class)
        assertThat(reloadedPage.metricsList.rowValue(12)).containsText("73.20%")
        assertThat(reloadedPage.metricsList.rowValue(13)).containsText("25.00%")
        assertThat(reloadedPage.metricsList.rowValue(14)).containsText("33.33%")
        assertThat(reloadedPage.metricsList.rowValue(22)).containsText("753")
    }

    @Test
    fun `submitting a valid date range renders estimated cost metrics from the local stub`(page: Page) {
        val metricsPage = navigator.goToMetricsPage()

        metricsPage.submitDateRange("1", "9", "2024", "30", "6", "2025")

        val reloadedPage = assertPageIs(page, MetricsPage::class)
        assertThat(reloadedPage.metricsList.rowValue(23)).containsText("123.45 USD (estimated)")
        assertThat(reloadedPage.metricsList.rowValue(24)).containsText("0.16 USD (estimated)")
    }
}
