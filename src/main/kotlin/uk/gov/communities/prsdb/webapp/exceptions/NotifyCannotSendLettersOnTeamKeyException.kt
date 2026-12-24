package uk.gov.communities.prsdb.webapp.exceptions

class NotifyCannotSendLettersOnTeamKeyException : PersistentLetterSendException {
    constructor(message: String, cause: Throwable) : super(message, cause)
    constructor(message: String) : super(message)
}
