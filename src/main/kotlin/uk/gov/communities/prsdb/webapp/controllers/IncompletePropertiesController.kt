package uk.gov.communities.prsdb.webapp.controllers

import jakarta.servlet.http.HttpServletRequest
import jakarta.validation.Valid
import jakarta.validation.constraints.Min
import org.springframework.http.HttpStatus
import org.springframework.ui.Model
import org.springframework.validation.BindingResult
import org.springframework.validation.Validator
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.ModelAttribute
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.util.UriTemplate
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.AllowIfLandlord
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbController
import uk.gov.communities.prsdb.webapp.config.interceptors.BackLinkInterceptor.Companion.overrideBackLinkForUrl
import uk.gov.communities.prsdb.webapp.config.managers.FeatureFlagManager
import uk.gov.communities.prsdb.webapp.constants.ACTIVE_INACTIVE
import uk.gov.communities.prsdb.webapp.constants.ACTIVE_PROPERTIES_FRAGMENT
import uk.gov.communities.prsdb.webapp.constants.BACK_URL_ATTR_NAME
import uk.gov.communities.prsdb.webapp.constants.CONFIRMATION_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.CONTEXT_ID_URL_PARAMETER
import uk.gov.communities.prsdb.webapp.constants.DELETE_INCOMPLETE_PROPERTY_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.INCOMPLETE_PROPERTIES_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.LANDLORD_PATH_SEGMENT
import uk.gov.communities.prsdb.webapp.constants.REGISTERED_PROPERTIES_FRAGMENT
import uk.gov.communities.prsdb.webapp.helpers.extensions.replaceBindingFailuresWithValidationErrors
import uk.gov.communities.prsdb.webapp.models.requestModels.formModels.DeleteIncompletePropertyRegistrationAreYouSureFormModel
import uk.gov.communities.prsdb.webapp.models.viewModels.PaginationViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.formModels.RadiosViewModel
import uk.gov.communities.prsdb.webapp.models.viewModels.summaryModels.IncompletePropertyViewModelBuilder
import uk.gov.communities.prsdb.webapp.services.BackUrlStorageService
import uk.gov.communities.prsdb.webapp.services.PropertyRegistrationConfirmationService
import uk.gov.communities.prsdb.webapp.services.UsersIncompletePropertyService
import java.security.Principal

@AllowIfLandlord
@PrsdbController
@RequestMapping(LandlordController.LANDLORD_BASE_URL, LandlordController.ACTING_AS_LANDLORD_BASE_URL, "/")
class IncompletePropertiesController(
    private val propertyRegistrationService: PropertyRegistrationConfirmationService,
    private val usersIncompletePropertyService: UsersIncompletePropertyService,
    private val backUrlStorageService: BackUrlStorageService,
    private val featureFlagManager: FeatureFlagManager,
    private val validator: Validator,
) {
    @GetMapping("/${INCOMPLETE_PROPERTIES_PATH_SEGMENT}")
    fun landlordIncompleteProperties(
        model: Model,
        @RequestParam(value = "page", required = false) @Min(1) page: Int = 1,
        request: HttpServletRequest,
    ): String {
        val pagedIncompleteProperties =
            usersIncompletePropertyService.getCurrentUsersIncompleteProperties(page - 1)

        if (pagedIncompleteProperties.totalPages != 0 && pagedIncompleteProperties.totalPages < page) {
            return "redirect:${LandlordController.INCOMPLETE_PROPERTIES_URL}"
        }

        val pageOffset = (page - 1) * pagedIncompleteProperties.size
        val incompletePropertyViewModels =
            pagedIncompleteProperties.content.mapIndexed { index, dataModel ->
                IncompletePropertyViewModelBuilder.fromDataModel(
                    pageOffset + index,
                    dataModel,
                    backUrlStorageService.storeCurrentUrlReturningKey(),
                )
            }

        val backUrlKey = backUrlStorageService.storeCurrentUrlReturningKey()

        model.addAttribute("incompleteProperties", incompletePropertyViewModels)
        model.addAttribute("paginationViewModel", PaginationViewModel(page, pagedIncompleteProperties.totalPages, request))
        model.addAttribute(
            "registerPropertyUrl",
            RegisterPropertyController.PROPERTY_REGISTRATION_ROUTE.overrideBackLinkForUrl(backUrlKey),
        )
        // TODO PDJB-2149: Always use ACTIVE_PROPERTIES_FRAGMENT when the ACTIVE_INACTIVE feature flag is removed
        val propertiesFragment =
            if (featureFlagManager.checkFeature(ACTIVE_INACTIVE)) ACTIVE_PROPERTIES_FRAGMENT else REGISTERED_PROPERTIES_FRAGMENT
        model.addAttribute(
            "viewRegisteredPropertiesUrl",
            "${LandlordDetailsController.LANDLORD_DETAILS_FOR_LANDLORD_ROUTE}#$propertiesFragment"
                .overrideBackLinkForUrl(backUrlKey),
        )

        model.addAttribute("backUrl", LandlordController.LANDLORD_DASHBOARD_URL)

        return "incompletePropertiesView"
    }

    @GetMapping("/${DELETE_INCOMPLETE_PROPERTY_PATH_SEGMENT}")
    fun deleteIncompletePropertyAreYouSure(
        model: Model,
        principal: Principal,
        @RequestParam(value = CONTEXT_ID_URL_PARAMETER, required = true) journeyId: String,
    ): String {
        populateDeleteIncompletePropertyRegistrationModel(model, journeyId, principal.name)
        model.addAttribute(
            "formModel",
            DeleteIncompletePropertyRegistrationAreYouSureFormModel(),
        )

        return "deleteIncompletePropertyRegistration"
    }

    @PostMapping("/${DELETE_INCOMPLETE_PROPERTY_PATH_SEGMENT}")
    fun deleteIncompletePropertyAreYouSure(
        model: Model,
        principal: Principal,
        @RequestParam(value = CONTEXT_ID_URL_PARAMETER, required = true) contextId: String,
        @Valid
        @ModelAttribute("formModel")
        formModel: DeleteIncompletePropertyRegistrationAreYouSureFormModel,
        bindingResult: BindingResult,
    ): String {
        if (bindingResult.hasErrors()) {
            model.addAttribute(
                BindingResult.MODEL_KEY_PREFIX + "formModel",
                bindingResult.replaceBindingFailuresWithValidationErrors(validator),
            )
            populateDeleteIncompletePropertyRegistrationModel(model, contextId, principal.name)
            return "deleteIncompletePropertyRegistration"
        }

        if (formModel.wantsToProceed == true) {
            usersIncompletePropertyService.deleteIncompleteProperty(contextId, principal.name)
            propertyRegistrationService.addIncompletePropertyFormContextsDeletedThisSession(contextId)
            return "redirect:${getDeleteIncompletePropertyConfirmationPath(contextId)}"
        }

        return "redirect:${LandlordController.INCOMPLETE_PROPERTIES_URL}"
    }

    @GetMapping("/${DELETE_INCOMPLETE_PROPERTY_PATH_SEGMENT}/${CONFIRMATION_PATH_SEGMENT}")
    fun deleteIncompletePropertyConfirmation(
        model: Model,
        @RequestParam(value = CONTEXT_ID_URL_PARAMETER, required = true) journeyId: String,
        principal: Principal,
    ): String {
        if (!propertyRegistrationService.wasIncompletePropertyDeletedThisSession(journeyId)) {
            throw ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Journey with id $journeyId was not found in the list of cancelled incomplete property registrations in the session",
            )
        }

        if (usersIncompletePropertyService.isIncompletePropertyAvailable(journeyId, principal.name)) {
            throw ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Incomplete property registration with id $journeyId is still in the database",
            )
        }

        model.addAttribute("incompletePropertiesUrl", LandlordController.INCOMPLETE_PROPERTIES_URL)

        return "deleteIncompletePropertyConfirmation"
    }

    fun populateDeleteIncompletePropertyRegistrationModel(
        model: Model,
        journeyId: String,
        principalName: String,
    ) {
        val singleLineAddress = usersIncompletePropertyService.getAddressData(journeyId, principalName)

        model.addAttribute("radioOptions", RadiosViewModel.yesOrNoRadios())
        model.addAttribute("singleLineAddress", singleLineAddress)
        model.addAttribute(BACK_URL_ATTR_NAME, LandlordController.INCOMPLETE_PROPERTIES_URL)
    }

    companion object {
        private const val DELETE_INCOMPLETE_PROPERTY_ROUTE =
            "/$LANDLORD_PATH_SEGMENT/$DELETE_INCOMPLETE_PROPERTY_PATH_SEGMENT?$CONTEXT_ID_URL_PARAMETER={contextId}"

        private const val DELETE_INCOMPLETE_PROPERTY_CONFIRMATION_ROUTE =
            "/$LANDLORD_PATH_SEGMENT/$DELETE_INCOMPLETE_PROPERTY_PATH_SEGMENT/" +
                "$CONFIRMATION_PATH_SEGMENT?$CONTEXT_ID_URL_PARAMETER={contextId}"

        fun getDeleteIncompletePropertyPath(journeyId: String): String =
            UriTemplate(DELETE_INCOMPLETE_PROPERTY_ROUTE).expand(journeyId).toASCIIString()

        fun getDeleteIncompletePropertyConfirmationPath(journeyId: String): String =
            UriTemplate(DELETE_INCOMPLETE_PROPERTY_CONFIRMATION_ROUTE).expand(journeyId).toASCIIString()
    }
}
