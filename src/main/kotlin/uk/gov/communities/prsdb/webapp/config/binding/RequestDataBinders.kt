package uk.gov.communities.prsdb.webapp.config.binding

import org.springframework.beans.InvalidPropertyException
import org.springframework.beans.MutablePropertyValues
import org.springframework.http.HttpStatus
import org.springframework.web.bind.WebDataBinder
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.servlet.support.ExtendedServletRequestDataBinder

// Binds request data for @ModelAttribute controller parameters (registered via PrsdbRequestMappingHandlerAdapter)
class PrsdbServletRequestDataBinder(
    target: Any?,
    objectName: String,
) : ExtendedServletRequestDataBinder(target, objectName) {
    override fun applyPropertyValues(mpvs: MutablePropertyValues) = rejectingUnbindableRequestData { super.applyPropertyValues(mpvs) }
}

// Binds form data submitted to a journey step
class SubmittedFormDataBinder(
    target: Any,
) : WebDataBinder(target) {
    override fun applyPropertyValues(mpvs: MutablePropertyValues) = rejectingUnbindableRequestData { super.applyPropertyValues(mpvs) }
}

// Catch a variety of errors when turning the form data into variables in the program (binding)
// In most cases this will be an issue with malicious input data where there's a mismatch between the submitted form data and what our models try to bind.
// Although errors here could also indicate that our page is configured incorrectly and is submitting values that can't be bound to the model.
private fun rejectingUnbindableRequestData(applyPropertyValues: () -> Unit) {
    try {
        applyPropertyValues()
    } catch (ex: InvalidPropertyException) {
        // e.g. "email[0]=x" when email is a String
        throw badRequest(ex)
    } catch (ex: IndexOutOfBoundsException) {
        // e.g. "billsIncluded[-1]=x"
        throw badRequest(ex)
    } catch (ex: NumberFormatException) {
        // e.g. "billsIncluded[abc]=x"
        throw badRequest(ex)
    } catch (ex: UnsupportedOperationException) {
        // e.g. "existingFreeholderEmails[0]=x" when existingFreeholderEmails is a read-only List (it's set up by the validator, not POST)
        throw badRequest(ex)
    }
}

private fun badRequest(cause: Exception): ResponseStatusException {
    println("Request data could not be bound: ${cause.message}")
    return ResponseStatusException(
        HttpStatus.BAD_REQUEST,
        "Request data could not be bound: ${cause.message}",
        cause,
    )
}
