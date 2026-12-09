package uk.gov.communities.prsdb.webapp.controllers

import jakarta.validation.Valid
import org.springframework.context.MessageSource
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.ui.Model
import org.springframework.validation.BindingResult
import org.springframework.validation.Validator
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbController
import uk.gov.communities.prsdb.webapp.constants.METRICS_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.SYSTEM_OPERATOR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.helpers.MetricsDurationHelper
import uk.gov.communities.prsdb.webapp.helpers.converters.MessageKeyConverter
import uk.gov.communities.prsdb.webapp.helpers.extensions.MessageSourceExtensions.Companion.getMessageForKey
import uk.gov.communities.prsdb.webapp.helpers.extensions.replaceBindingFailuresWithValidationErrors
import uk.gov.communities.prsdb.webapp.models.dataModels.CloudWatchMetricsDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.CostMetricsDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.JourneyCompletionRatesDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.MetricsDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.PaymentMetricsDataModel
import uk.gov.communities.prsdb.webapp.models.dataModels.ReportingPeriod
import uk.gov.communities.prsdb.webapp.models.dataModels.govUkPay.GovUkPayCardBrand
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.MetricsDateRangeFormModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.SummaryListRowViewModel
import uk.gov.communities.prsdb.webapp.services.CloudWatchMetricsService
import uk.gov.communities.prsdb.webapp.services.CostExplorerMetricsService
import uk.gov.communities.prsdb.webapp.services.MetricsService
import uk.gov.communities.prsdb.webapp.services.PaymentMetricsService
import uk.gov.communities.prsdb.webapp.services.PlausibleMetricsService
import uk.gov.communities.prsdb.webapp.services.UptimeMetricsService
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.time.Duration
import java.util.Locale

@PreAuthorize("hasRole('SYSTEM_OPERATOR')")
@PrsdbController
@RequestMapping(MetricsController.METRICS_URL)
class MetricsController(
    private val metricsService: MetricsService,
    private val plausibleMetricsService: PlausibleMetricsService,
    private val cloudWatchMetricsService: CloudWatchMetricsService,
    private val costExplorerMetricsService: CostExplorerMetricsService,
    private val paymentMetricsService: PaymentMetricsService,
    private val uptimeMetricsService: UptimeMetricsService,
    private val messageSource: MessageSource,
    private val validator: Validator,
) {
    @GetMapping
    fun getMetrics(model: Model): String {
        model.addAttribute("formModel", MetricsDateRangeFormModel())
        model.addAttribute("metricRows", emptyList<SummaryListRowViewModel>())
        return "metrics"
    }

    @PostMapping
    fun submitMetrics(
        @Valid @ModelAttribute("formModel") formModel: MetricsDateRangeFormModel,
        bindingResult: BindingResult,
        model: Model,
    ): String {
        if (bindingResult.hasErrors()) {
            model.addAttribute(
                BindingResult.MODEL_KEY_PREFIX + "formModel",
                bindingResult.replaceBindingFailuresWithValidationErrors(validator),
            )
        }
        val metricRows =
            getReportingPeriodOrNull(bindingResult, formModel)
                ?.let { period ->
                    val totalTransactions = plausibleMetricsService.getTransactionCounts(period)
                    getMetricRows(
                        metricsService.getMetrics(period),
                        plausibleMetricsService.getCompletionRates(period),
                        cloudWatchMetricsService.getMetrics(period),
                        uptimeMetricsService.getUptimePercentageForLast30Days(),
                        totalTransactions,
                        costExplorerMetricsService.getMetrics(period, totalTransactions),
                        paymentMetricsService.getMetrics(period),
                        paymentMetricsService.getSuccessfulPaymentCountsByCardBrand(period),
                    )
                }
                ?: emptyList()
        model.addAttribute("metricRows", metricRows)
        return "metrics"
    }

    private fun getReportingPeriodOrNull(
        bindingResult: BindingResult,
        formModel: MetricsDateRangeFormModel,
    ): ReportingPeriod? {
        if (bindingResult.hasErrors()) return null
        val from = formModel.fromLocalDateOrNull() ?: return null
        val to = formModel.toLocalDateOrNull() ?: return null
        return ReportingPeriod.fromDateRange(from, to)
    }

    private fun getMetricRows(
        metrics: MetricsDataModel,
        completionRates: JourneyCompletionRatesDataModel,
        cloudWatch: CloudWatchMetricsDataModel,
        uptimePercentage: BigDecimal?,
        totalTransactions: Long,
        costMetrics: CostMetricsDataModel,
        paymentMetrics: PaymentMetricsDataModel,
        successfulPaymentCountsByCardBrand: Map<GovUkPayCardBrand, Long>?,
    ): List<SummaryListRowViewModel> =
        listOf(
            uptimeRow("metrics.rows.uptime", uptimePercentage),
            countRow("metrics.rows.landlordRegistrations", metrics.numberOfLandlordRegistrations),
            countRow("metrics.rows.verifiedLandlords", metrics.numberOfVerifiedLandlords),
            countRow("metrics.rows.properties", metrics.numberOfProperties),
            countRow("metrics.rows.propertiesWithMultipleLandlords", metrics.numberOfPropertiesWithMultipleLandlords),
            countRow("metrics.rows.propertiesWithOrganisationalLandlord", metrics.numberOfPropertiesWithOrganisationalLandlord),
            countRow("metrics.rows.landlordsWithProperty", metrics.numberOfLandlordsWithAProperty),
            countRow("metrics.rows.landlordsWithOneProperty", metrics.numberOfLandlordsWithOneProperty),
            countRow("metrics.rows.landlordsWithTwoToNineProperties", metrics.numberOfLandlordsWithTwoToNineProperties),
            countRow("metrics.rows.landlordsWithTenOrMoreProperties", metrics.numberOfLandlordsWithTenOrMoreProperties),
            durationRow("metrics.rows.medianTimeToFirstProperty", metrics.medianTimeToFirstProperty),
            durationRow("metrics.rows.p90TimeToFirstProperty", metrics.p90TimeToFirstProperty),
            durationRow("metrics.rows.p95TimeToFirstProperty", metrics.p95TimeToFirstProperty),
            completionRateRow("metrics.rows.landlordRegistrationCompletionRate", completionRates.landlordRegistration),
            completionRateRow("metrics.rows.propertyRegistrationCompletionRate", completionRates.propertyRegistration),
            completionRateRow(
                "metrics.rows.localCouncilUserRegistrationCompletionRate",
                completionRates.localCouncilUserRegistration,
            ),
            percentRow("metrics.rows.peakMemoryUtilisation", cloudWatch.peakMemoryUtilisation),
            percentRow("metrics.rows.averageMemoryUtilisation", cloudWatch.averageMemoryUtilisation),
            percentRow("metrics.rows.peakCpuUtilisation", cloudWatch.peakCpuUtilisation),
            numberRow("metrics.rows.elastiCacheEcpuConsumption", cloudWatch.elastiCacheEcpuConsumption),
            percentRow("metrics.rows.cloudFrontClientErrorRate", cloudWatch.cloudFrontClientErrorRate),
            percentRow("metrics.rows.cloudFrontServerErrorRate", cloudWatch.cloudFrontServerErrorRate),
            countRow("metrics.rows.totalTransactions", totalTransactions),
            costRow("metrics.rows.totalAwsCost", costMetrics.totalCost, costMetrics),
            costRow("metrics.rows.costPerTransaction", costMetrics.costPerTransaction, costMetrics),
            countRow("metrics.rows.successfulPayments", paymentMetrics.numberOfSuccessfulPayments),
            countRow("metrics.rows.failedPayments", paymentMetrics.numberOfFailedPayments),
            amountInPenceRow("metrics.rows.totalSuccessfulPaymentValue", paymentMetrics.totalSuccessfulPaymentAmountInPence),
            amountInPenceRow("metrics.rows.averageSuccessfulPaymentValue", paymentMetrics.averageSuccessfulPaymentAmountInPence),
        ) +
            GovUkPayCardBrand.entries.map { cardBrand ->
                countRow(
                    "metrics.rows.successfulPaymentsByCardType",
                    successfulPaymentCountsByCardBrand?.get(cardBrand),
                    headingParam = messageSource.getMessageForKey(MessageKeyConverter.convert(cardBrand)),
                )
            }

    private fun percentRow(
        headingKey: String,
        value: Double?,
    ): SummaryListRowViewModel =
        SummaryListRowViewModel(
            fieldHeading = headingKey,
            fieldValue = value?.let { String.format(Locale.UK, "%.2f%%", it) } ?: "metrics.saveAndReturn.noData",
        )

    private fun uptimeRow(
        headingKey: String,
        percentage: BigDecimal?,
    ): SummaryListRowViewModel =
        SummaryListRowViewModel(
            fieldHeading = headingKey,
            fieldValue = percentage?.let { "${it.toPlainString()}%" } ?: "metrics.saveAndReturn.noData",
        )

    private fun numberRow(
        headingKey: String,
        value: Double?,
    ): SummaryListRowViewModel =
        SummaryListRowViewModel(
            fieldHeading = headingKey,
            fieldValue =
                value?.let {
                    NumberFormat
                        .getNumberInstance(Locale.UK)
                        .apply {
                            isGroupingUsed = true
                            minimumFractionDigits = 2
                            maximumFractionDigits = 2
                        }.format(it)
                } ?: "metrics.saveAndReturn.noData",
        )

    private fun completionRateRow(
        headingKey: String,
        rate: Double?,
    ): SummaryListRowViewModel =
        SummaryListRowViewModel(
            fieldHeading = headingKey,
            fieldValue = rate?.let { String.format(Locale.UK, "%.2f%%", it) } ?: "metrics.saveAndReturn.noData",
        )

    private fun countRow(
        headingKey: String,
        count: Long?,
        headingParam: Any? = null,
    ): SummaryListRowViewModel =
        SummaryListRowViewModel(
            fieldHeading = headingKey,
            fieldValue = count?.let { NumberFormat.getIntegerInstance(Locale.UK).format(it) } ?: "metrics.saveAndReturn.noData",
            optionalFieldHeadingParam = headingParam,
        )

    private fun costRow(
        headingKey: String,
        amount: BigDecimal?,
        costMetrics: CostMetricsDataModel,
    ): SummaryListRowViewModel {
        val currencyCode = costMetrics.currencyCode
        if (amount == null || currencyCode == null) {
            return SummaryListRowViewModel(
                fieldHeading = headingKey,
                fieldValue = "metrics.saveAndReturn.noData",
            )
        }

        val formattedCost =
            "${
                NumberFormat.getNumberInstance(Locale.UK).apply {
                    isGroupingUsed = true
                    minimumFractionDigits = 2
                    maximumFractionDigits = 2
                    roundingMode = RoundingMode.HALF_UP
                }.format(amount)
            } $currencyCode"

        return SummaryListRowViewModel(
            fieldHeading = headingKey,
            fieldValue = if (costMetrics.isEstimated) "metrics.cost.estimated" else formattedCost,
            optionalFieldValueParam = if (costMetrics.isEstimated) formattedCost else null,
        )
    }

    private fun amountInPenceRow(
        headingKey: String,
        amountInPence: Number?,
    ): SummaryListRowViewModel =
        SummaryListRowViewModel(
            fieldHeading = headingKey,
            fieldValue =
                amountInPence?.let {
                    NumberFormat
                        .getCurrencyInstance(Locale.UK)
                        .format(BigDecimal(it.toString()).movePointLeft(2).setScale(2, RoundingMode.HALF_UP))
                } ?: "metrics.saveAndReturn.noData",
        )

    private fun durationRow(
        headingKey: String,
        duration: Duration?,
    ): SummaryListRowViewModel =
        SummaryListRowViewModel(
            fieldHeading = headingKey,
            fieldValue =
                duration?.let { MetricsDurationHelper.formatDuration(it, messageSource) }
                    ?: "metrics.saveAndReturn.noData",
        )

    companion object {
        const val METRICS_URL = "/$SYSTEM_OPERATOR_PATH_SEGMENT/$METRICS_PATH_SEGMENT"
    }
}
