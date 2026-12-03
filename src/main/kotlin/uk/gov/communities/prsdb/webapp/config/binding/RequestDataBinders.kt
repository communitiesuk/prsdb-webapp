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
private fun rejectingUnbindableRequestData(applyPropertyValues: () -> Unit) {
    try {
        applyPropertyValues()
    } catch (ex: InvalidPropertyException) {
        throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Request data could not be bound: ${ex.message}", ex)
    }
}
