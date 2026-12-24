package uk.gov.communities.prsdb.webapp.exceptions

open class PersistentLetterSendException : PrsdbWebException {
    constructor(message: String, cause: Throwable) : super(message, cause)
    constructor(message: String) : super(message)
}
