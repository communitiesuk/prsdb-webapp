package uk.gov.communities.prsdb.webapp.performance

import uk.gov.communities.prsdb.webapp.config.YamlMessageSource
import java.util.Locale

object OrganisationMessages {
    val landlordNumber: String = YamlMessageSource("classpath:messages").getMessage("landlordDetails.org.lrn", null, Locale.UK)
}
