package uk.gov.communities.prsdb.webapp.controllers

import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import org.springframework.beans.factory.annotation.Value
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.ui.Model
import org.springframework.validation.BindingResult
import org.springframework.validation.Validator
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbController
import uk.gov.communities.prsdb.webapp.constants.CONFIRMATION_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.FEEDBACK_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.LANDLORD_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.LOCAL_COUNCIL_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.SYSTEM_OPERATOR_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.helpers.extensions.replaceBindingFailuresWithValidationErrors
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.BetaFeedbackModel
import uk.gov.communities.prsdb.webapp.models.viewModels.emailModels.BetaFeedbackEmail
import uk.gov.communities.prsdb.webapp.services.EmailNotificationService

@PrsdbController
@RequestMapping
class BetaFeedbackController(
    private val emailService: EmailNotificationService<BetaFeedbackEmail>,
    private val validator: Validator,
) {
    @Value("\${beta-feedback.team-email-address}")
    private lateinit var feedbackTeamEmailAddress: String

    @GetMapping(LANDLORD_FEEDBACK_URL, FEEDBACK_URL, "/$SYSTEM_OPERATOR_PATH_SEGMENT$LANDLORD_FEEDBACK_URL")
    fun landlordFeedback(
        model: Model,
        request: HttpServletRequest,
    ): String = renderFeedback(model, request)

    @GetMapping(LANDLORD_FEEDBACK_SUCCESS_URL, "/$SYSTEM_OPERATOR_PATH_SEGMENT$LANDLORD_FEEDBACK_SUCCESS_URL")
    fun landlordFeedbackSuccess(
        model: Model,
        request: HttpServletRequest,
    ): String = renderFeedbackSuccess(model, request)

    @PreAuthorize("hasAnyRole('LOCAL_COUNCIL_USER', 'LOCAL_COUNCIL_ADMIN')")
    @GetMapping(LOCAL_COUNCIL_FEEDBACK_URL)
    fun localCouncilFeedback(
        model: Model,
        request: HttpServletRequest,
    ): String = renderFeedback(model, request)

    @PreAuthorize("hasAnyRole('LOCAL_COUNCIL_USER', 'LOCAL_COUNCIL_ADMIN')")
    @GetMapping(LOCAL_COUNCIL_FEEDBACK_SUCCESS_URL)
    fun localCouncilFeedbackSuccess(
        model: Model,
        request: HttpServletRequest,
    ): String = renderFeedbackSuccess(model, request)

    @PostMapping(LANDLORD_FEEDBACK_URL, FEEDBACK_URL, "/$SYSTEM_OPERATOR_PATH_SEGMENT$LANDLORD_FEEDBACK_URL")
    fun submitLandlordFeedback(
        @Valid @ModelAttribute("formModel") betaFeedbackModel: BetaFeedbackModel,
        bindingResult: BindingResult,
        model: Model,
        request: HttpServletRequest,
    ): String =
        handleFeedbackSubmission(
            betaFeedbackModel,
            bindingResult,
            model,
            request,
            LANDLORD_FEEDBACK_SUCCESS_URL,
        )

    @PreAuthorize("hasAnyRole('LOCAL_COUNCIL_USER', 'LOCAL_COUNCIL_ADMIN')")
    @PostMapping(LOCAL_COUNCIL_FEEDBACK_URL)
    fun submitLocalCouncilFeedback(
        @Valid @ModelAttribute("formModel") betaFeedbackModel: BetaFeedbackModel,
        bindingResult: BindingResult,
        model: Model,
        request: HttpServletRequest,
    ): String =
        handleFeedbackSubmission(
            betaFeedbackModel,
            bindingResult,
            model,
            request,
            LOCAL_COUNCIL_FEEDBACK_SUCCESS_URL,
        )

    private fun renderFeedback(
        model: Model,
        request: HttpServletRequest,
    ): String {
        val formModel = BetaFeedbackModel()
        model.addAttribute("formModel", formModel)
        val referrer = request.getHeader("referer")
        model.addAttribute("referrerHeader", referrer)
        return "betaBannerFeedback"
    }

    private fun renderFeedbackSuccess(
        model: Model,
        request: HttpServletRequest,
    ): String {
        model.addAttribute("backUrl", request.getHeader("referer"))
        return "betaBannerFeedbackSuccess"
    }

    private fun handleFeedbackSubmission(
        betaFeedbackModel: BetaFeedbackModel,
        bindingResult: BindingResult,
        model: Model,
        request: HttpServletRequest,
        redirectPath: String,
    ): String {
        if (bindingResult.hasErrors()) {
            val referrer = request.getHeader("referer")
            model.addAttribute("referrerHeader", referrer)
            model.addAttribute("formModel", betaFeedbackModel)
            model.addAttribute(
                BindingResult.MODEL_KEY_PREFIX + "formModel",
                bindingResult.replaceBindingFailuresWithValidationErrors(validator),
            )
            return "betaBannerFeedback"
        }

        val escapeRegex = Regex("""([\[\]\(\)])""")
        val escapedFeedback = betaFeedbackModel.feedback.replace(escapeRegex, """\\$1""")

        val feedbackEmail =
            BetaFeedbackEmail(
                feedback = escapedFeedback,
                email = betaFeedbackModel.email,
                referrer = betaFeedbackModel.referrerHeader,
            )

        emailService.sendEmail(feedbackTeamEmailAddress, feedbackEmail)
        return "redirect:$redirectPath"
    }

    companion object {
        const val LANDLORD_FEEDBACK_URL = "/${LANDLORD_PATH_SEGMENT}/${FEEDBACK_PATH_SEGMENT}"
        const val LANDLORD_FEEDBACK_SUCCESS_URL = "/${LANDLORD_PATH_SEGMENT}/${FEEDBACK_PATH_SEGMENT}/${CONFIRMATION_PATH_SEGMENT}"
        const val LOCAL_COUNCIL_FEEDBACK_URL = "/${LOCAL_COUNCIL_PATH_SEGMENT}/${FEEDBACK_PATH_SEGMENT}"
        const val LOCAL_COUNCIL_FEEDBACK_SUCCESS_URL =
            "/${LOCAL_COUNCIL_PATH_SEGMENT}/${FEEDBACK_PATH_SEGMENT}/${CONFIRMATION_PATH_SEGMENT}"
        const val FEEDBACK_URL = "/${FEEDBACK_PATH_SEGMENT}"
    }
}
