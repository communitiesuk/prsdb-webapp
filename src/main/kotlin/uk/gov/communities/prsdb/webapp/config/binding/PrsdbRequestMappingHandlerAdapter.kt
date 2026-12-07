package uk.gov.communities.prsdb.webapp.config.binding

import org.springframework.web.bind.ServletRequestDataBinder
import org.springframework.web.context.request.NativeWebRequest
import org.springframework.web.method.annotation.InitBinderDataBinderFactory
import org.springframework.web.method.support.InvocableHandlerMethod
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerAdapter
import org.springframework.web.servlet.mvc.method.annotation.ServletRequestDataBinderFactory

class PrsdbRequestMappingHandlerAdapter : RequestMappingHandlerAdapter() {
    override fun createDataBinderFactory(binderMethods: List<InvocableHandlerMethod>): InitBinderDataBinderFactory =
        object : ServletRequestDataBinderFactory(binderMethods, webBindingInitializer) {
            override fun createBinderInstance(
                target: Any?,
                objectName: String,
                request: NativeWebRequest,
            ): ServletRequestDataBinder = PrsdbServletRequestDataBinder(target, objectName)
        }
}
