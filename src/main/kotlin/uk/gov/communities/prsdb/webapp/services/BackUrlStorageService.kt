package uk.gov.communities.prsdb.webapp.services

import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpSession
import org.springframework.web.context.request.RequestContextHolder
import org.springframework.web.context.request.ServletRequestAttributes
import uk.gov.communities.prsdb.webapp.annotations.webAnnotations.PrsdbWebService
import uk.gov.communities.prsdb.webapp.constants.BACK_URL_STORAGE_SESSION_ATTRIBUTE
import kotlin.math.abs

@PrsdbWebService
class BackUrlStorageService(
    val session: HttpSession,
) {
    fun storeCurrentUrlReturningKey(fragment: String? = null): Int {
        val currentUrl = getCurrentUrl() ?: throw IllegalStateException("Current URL is null")
        val urlToStore = if (fragment != null) "$currentUrl#$fragment" else currentUrl
        val urlHash = abs(urlToStore.hashCode())
        val backUrlMap = session.getAttribute(BACK_URL_STORAGE_SESSION_ATTRIBUTE).toBackUrlMap()

        val storedUrl = backUrlMap[urlHash]
        return when (storedUrl) {
            urlToStore -> {
                urlHash
            }

            null -> {
                storeUrlInSession(backUrlMap, urlHash, urlToStore)
                urlHash
            }

            else -> {
                storeUrlWithHashCollisionReturningKey(backUrlMap, urlToStore)
            }
        }
    }

    private fun storeUrlWithHashCollisionReturningKey(
        backUrlMap: Map<Int, String>,
        currentUrl: String,
    ): Int {
        val existingUrlKey = backUrlMap.entries.firstOrNull { it.value == currentUrl }?.key
        if (existingUrlKey != null) {
            return existingUrlKey
        } else {
            // Evicted keys can be reallocated here, so a stale back link key may resolve to a different page.
            // This needs a hash collision as well as an eviction, so it's an accepted risk.
            var newKey = 1
            while (backUrlMap.containsKey(newKey)) {
                newKey++
            }
            storeUrlInSession(backUrlMap, newKey, currentUrl)
            return newKey
        }
    }

    private fun storeUrlInSession(
        backUrlMap: Map<Int, String>,
        key: Int,
        url: String,
    ) {
        // Back URL maps preserve insertion order, so this evicts the oldest stored URLs first
        val boundedBackUrlMap =
            (backUrlMap + (key to url))
                .entries
                .toList()
                .takeLast(MAX_STORED_BACK_URLS)
                .associate { it.key to it.value }
        session.setAttribute(BACK_URL_STORAGE_SESSION_ATTRIBUTE, boundedBackUrlMap)
    }

    fun getBackUrl(urlKey: Int): String? {
        val backUrlMap = session.getAttribute(BACK_URL_STORAGE_SESSION_ATTRIBUTE).toBackUrlMap()
        return backUrlMap[urlKey]
    }

    private fun getCurrentUrl(): String? {
        val context = RequestContextHolder.getRequestAttributes() as ServletRequestAttributes?
        if (context?.request is HttpServletRequest) {
            val uriSection = context.request.requestURI
            val queryString = context.request.queryString
            return uriSection + queryString?.let { "?$it" }.orEmpty()
        }
        return null
    }

    private fun Any?.toBackUrlMap(): Map<Int, String> {
        if (this == null) return emptyMap()
        val initialMap: Map<*, *> = this as? Map<*, *> ?: return emptyMap()
        return initialMap
            .map { (key, value) -> (key as? Int ?: return emptyMap()) to (value as? String ?: return emptyMap()) }
            .associate { it }
    }

    companion object {
        const val MAX_STORED_BACK_URLS = 150
    }
}
