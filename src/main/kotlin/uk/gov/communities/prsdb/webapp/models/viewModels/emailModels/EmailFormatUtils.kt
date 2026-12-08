package uk.gov.communities.prsdb.webapp.models.viewModels.emailModels

import org.springframework.context.MessageSource
import uk.gov.communities.prsdb.webapp.helpers.extensions.MessageSourceExtensions.Companion.getMessageForKey

fun formatAsBulletList(items: List<String>): String = items.joinToString("\n") { "* $it" }

fun formatEmailList(emails: List<String>): String = if (emails.size == 1) emails.first() else formatAsBulletList(emails)

fun Boolean.toNotifyYesNo(): String = if (this) "yes" else "no"

fun getHelpEmailFooter(messageSource: MessageSource): String =
    "# Get help\n\n" +
        "You can reply to this email to speak to our team.\n\n" +
        "## Call us\n\n" +
        "${messageSource.getMessageForKey("common.contactDetails.phone")}\n" +
        messageSource.getMessageForKey("common.contactDetails.phoneHours")
