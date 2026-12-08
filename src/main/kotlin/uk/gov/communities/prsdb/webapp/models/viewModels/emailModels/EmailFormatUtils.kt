package uk.gov.communities.prsdb.webapp.models.viewModels.emailModels

fun formatAsBulletList(items: List<String>): String = items.joinToString("\n") { "* $it" }

fun formatEmailList(emails: List<String>): String = if (emails.size == 1) emails.first() else formatAsBulletList(emails)

fun Boolean.toNotifyYesNo(): String = if (this) "yes" else "no"

const val GET_HELP_EMAIL_FOOTER =
    "# Get help\n\n" +
        "You can reply to this email to speak to our team.\n\n" +
        "## Call us\n\n" +
        "Phone: 0303 444 7000\n" +
        "Monday to Friday, 9am to 6pm (except public holidays)"
