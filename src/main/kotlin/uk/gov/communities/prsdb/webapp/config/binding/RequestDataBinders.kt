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

// Spring throws, rather than recording a binding error, when a submitted name is a property path that can't be
// applied to the target, e.g. "feedback[0]" when feedback is a String. Only crafted requests can do this.
// A list index that is negative or not a number (e.g. "billsIncluded[-1]" or "billsIncluded[abc]") is a special case:
// Spring's property accessor doesn't wrap the IndexOutOfBoundsException or NumberFormatException it gets when applying
// the index. Exceptions from our own setters can't reach here, because Spring wraps those as PropertyAccessExceptions and
// records them as binding errors.
private fun rejectingUnbindableRequestData(applyPropertyValues: () -> Unit) {
    try {
        applyPropertyValues()
    } catch (ex: InvalidPropertyException) {
        throw badRequest(ex)
    } catch (ex: IndexOutOfBoundsException) {
        throw badRequest(ex)
    } catch (ex: NumberFormatException) {
        throw badRequest(ex)
    }
}

private fun badRequest(cause: Exception) =
    ResponseStatusException(
        HttpStatus.BAD_REQUEST,
        "Request data could not be bound: ${cause.message}",
        cause,
    )
